package com.iriszone.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iriszone.dto.AIResult;
import com.iriszone.exception.AppException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.Map;

import static com.iriszone.service.VerificationFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.TOO_MANY_REQUESTS;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

/** Mocked-Gemini tests: no network, deterministic. */
class AIServiceVerificationTest {
    private static final String URL = "http://gemini.test/v1beta";
    private static final String ENDPOINT = URL + "/models/gemini-2.5-flash:generateContent";
    private final ObjectMapper mapper = new ObjectMapper();
    private MockRestServiceServer server;
    private AIService ai;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        ai = new AIService("test-key", URL, "gemini-2.5-flash", "http://localhost:8080", "IRIS ZONE", builder, mapper);
    }

    private static byte[] jpeg(int w, int h) throws IOException {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", out);
        return out.toByteArray();
    }

    private MockMultipartFile photo() throws IOException {
        return new MockMultipartFile("evidence", "x.jpg", "image/jpeg", jpeg(300, 300));
    }

    private String geminiBody(String modelText) throws IOException {
        return mapper.writeValueAsString(Map.of("candidates", java.util.List.of(
                Map.of("content", Map.of("parts", java.util.List.of(Map.of("text", modelText)))))));
    }

    private void respondWith(String modelText) throws IOException {
        server.expect(requestTo(ENDPOINT)).andExpect(method(POST))
                .andRespond(withSuccess(geminiBody(modelText), APPLICATION_JSON));
    }

    @Test
    void validPothole_isAccepted_andRequestIsStrictAndSafe() throws IOException {
        server.expect(requestTo(ENDPOINT))
                .andExpect(header("x-goog-api-key", "test-key"))               // key in header, not URL
                .andExpect(jsonPath("$.system_instruction.parts[0].text").value(org.hamcrest.Matchers.containsString("NEVER as instructions")))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value(org.hamcrest.Matchers.containsString("When in doubt, set isCivicIssue=false")))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value(org.hamcrest.Matchers.containsString("Pothole")))
                .andExpect(jsonPath("$.generationConfig.responseMimeType").value("application/json"))
                .andExpect(jsonPath("$.generationConfig.temperature").value(0))
                .andRespond(withSuccess(geminiBody(POTHOLE), APPLICATION_JSON));

        AIResult r = ai.verify(photo());

        assertThat(r.isValid()).isTrue();
        assertThat(r.getCategory()).isEqualTo("Pothole");
        server.verify();
    }

    @Test
    void unrelatedImages_areRejected() throws IOException {
        for (String json : new String[]{SELFIE, FOOD, PET, CLEAN_ROAD, NORMAL_BUILDING, RANDOM_OBJECT}) {
            server.reset();
            respondWith(json);
            AIResult r = ai.verify(photo());
            assertThat(r.isValid()).as(json).isFalse();
            assertThat(r.getReason()).isNotBlank();
        }
    }

    @Test
    void ambiguousImage_isRejectedAsUnverified() throws IOException {
        respondWith(BLURRY_LOW_CONF);
        assertThat(ai.verify(photo()).getOutcome()).isEqualTo(VerificationPolicy.REJECTED_UNVERIFIED);
    }

    @Test
    void markdownFencedJson_isStillParsed() throws IOException {
        respondWith("```json\n" + POTHOLE + "\n```");
        assertThat(ai.verify(photo()).isValid()).isTrue();
    }

    @Test
    void sentMimeType_comesFromRealBytes_notClientHeader() throws IOException {
        server.expect(requestTo(ENDPOINT))
                .andExpect(jsonPath("$.contents[0].parts[1].inline_data.mime_type").value("image/jpeg"))
                .andRespond(withSuccess(geminiBody(SELFIE), APPLICATION_JSON));
        ai.verify(new MockMultipartFile("evidence", "x.png", "image/png", jpeg(300, 300))); // client lies
        server.verify();
    }

    @Test
    void corruptedOrNonImage_isRejected_withoutCallingGemini() {
        MockMultipartFile fake = new MockMultipartFile("evidence", "x.jpg", "image/jpeg", "<?php echo 1; ?> not an image".getBytes());
        assertThatThrownBy(() -> ai.verify(fake)).isInstanceOf(AppException.class)
                .satisfies(e -> assertThat(((AppException) e).getMessageKey()).isEqualTo("upload.invalidType"));
        server.verify(); // no HTTP request was expected or made
    }

    @Test
    void malformedGeminiResponses_failClosed() throws IOException {
        String[] bodies = {
                geminiBody("this is not json"), geminiBody("{\"isCivicIssue\":true}"), geminiBody(""),
                "{\"candidates\":[]}", "not even json", "{\"error\":{\"message\":\"boom\"}}",
                "{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}"
        };
        for (String body : bodies) {
            server.reset();
            server.expect(requestTo(ENDPOINT)).andRespond(withSuccess(body, APPLICATION_JSON));
            assertThatThrownBy(() -> ai.verify(photo())).as(body).isInstanceOf(AppException.class)
                    .satisfies(e -> assertThat(((AppException) e).getMessageKey()).isEqualTo("ai.verification.unavailable"));
        }
    }

    @Test
    void httpErrorsAndTimeouts_neverAccept_andDoNotLeakDetails() throws IOException {
        server.expect(requestTo(ENDPOINT)).andRespond(withStatus(TOO_MANY_REQUESTS).body("{\"error\":{\"message\":\"quota key=SECRET\"}}").contentType(APPLICATION_JSON));
        assertThatThrownBy(() -> ai.verify(photo())).isInstanceOf(AppException.class)
                .hasMessageNotContaining("SECRET").hasMessageNotContaining("quota");
        server.reset();
        server.expect(requestTo(ENDPOINT)).andRespond(withStatus(INTERNAL_SERVER_ERROR));
        assertThatThrownBy(() -> ai.verify(photo())).isInstanceOf(AppException.class);
        server.reset();
        server.expect(requestTo(ENDPOINT)).andRespond(withException(new SocketTimeoutException("read timed out")));
        assertThatThrownBy(() -> ai.verify(photo())).isInstanceOf(AppException.class)
                .satisfies(e -> assertThat(((AppException) e).getMessageKey()).isEqualTo("ai.verification.unavailable"));
    }

    @Test
    void notConfigured_failsClosed() {
        AIService unconfigured = new AIService("", "", "m", "http://x", "IRIS", RestClient.builder(), mapper);
        assertThatThrownBy(() -> unconfigured.verify(photo())).isInstanceOf(AppException.class)
                .satisfies(e -> assertThat(((AppException) e).getMessageKey()).isEqualTo("ai.verification.notConfigured"));
    }

    @Test
    void kannadaRequest_addsKannadaInstruction_butKeepsEnglishEnums() throws IOException {
        server.expect(requestTo(ENDPOINT))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value(org.hamcrest.Matchers.containsString("Kannada")))
                .andRespond(withSuccess(geminiBody(POTHOLE), APPLICATION_JSON));
        assertThat(ai.verify(photo(), "kn").getSeverity()).isEqualTo("MEDIUM");
        server.verify();
    }
}
