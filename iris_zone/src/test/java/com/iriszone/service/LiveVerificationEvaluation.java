package com.iriszone.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iriszone.dto.AIResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.client.RestClient;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * OPT-IN real-Gemini evaluation on YOUR labelled photos. Skipped unless both variables are set:
 *   GEMINI_API_KEY=...   IRIS_EVAL_DIR=/path/to/folder
 * The folder must contain the images and a labels.csv with lines "filename,VALID" or "filename,INVALID".
 * Prints TP/FP/TN/FN, precision, recall and FPR/FNR. Use it to choose ai.verification.min-confidence.
 * Run: mvn -Dtest=LiveVerificationEvaluation test
 */
@EnabledIfEnvironmentVariable(named = "IRIS_EVAL_DIR", matches = ".+")
@EnabledIfEnvironmentVariable(named = "GEMINI_API_KEY", matches = ".+")
class LiveVerificationEvaluation {
    @Test
    void evaluate() throws Exception {
        Path dir = Path.of(System.getenv("IRIS_EVAL_DIR"));
        AIService ai = new AIService(System.getenv("GEMINI_API_KEY"),
                System.getenv().getOrDefault("GEMINI_API_URL", "https://generativelanguage.googleapis.com/v1beta"),
                System.getenv().getOrDefault("GEMINI_MODEL", "gemini-2.5-flash"), "http://localhost", "IRIS ZONE", RestClient.builder(), new ObjectMapper());
        VerificationEvaluationTest.Metrics m = new VerificationEvaluationTest.Metrics();
        List<String> lines = Files.readAllLines(dir.resolve("labels.csv"));
        for (String line : lines) {
            String[] p = line.split(",");
            if (p.length < 2 || p[0].equalsIgnoreCase("filename")) continue;
            boolean expectedValid = p[1].trim().equalsIgnoreCase("VALID");
            Path img = dir.resolve(p[0].trim());
            boolean accepted;
            try {
                AIResult r = ai.verify(new MockMultipartFile("e", img.getFileName().toString(), "image/jpeg", Files.readAllBytes(img)));
                accepted = r.isValid();
                System.out.printf("%-30s expected=%-7s accepted=%-5s outcome=%s conf=%s%n", p[0], p[1], accepted, r.getOutcome(), r.getConfidence());
            } catch (Exception e) {
                accepted = false; // failures count as not accepted
                System.out.printf("%-30s expected=%-7s ERROR %s%n", p[0], p[1], e.getMessage());
            }
            m.add(expectedValid, accepted);
        }
        System.out.println("LIVE EVALUATION: " + m);
    }
}
