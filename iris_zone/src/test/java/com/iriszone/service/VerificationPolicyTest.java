package com.iriszone.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iriszone.dto.AIResult;
import com.iriszone.exception.AppException;
import org.junit.jupiter.api.Test;

import static com.iriszone.service.VerificationFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VerificationPolicyTest {
    private final VerificationPolicy policy = VerificationPolicy.defaults();
    private final ObjectMapper mapper = new ObjectMapper();

    private AIResult eval(String json) { return policy.evaluate(json, mapper); }

    @Test
    void genuineCivicIssues_areAccepted_withCanonicalCategoryAndSeverity() {
        for (String json : new String[]{POTHOLE, GARBAGE, SEWAGE, STREETLIGHT}) {
            AIResult r = eval(json);
            assertThat(r.isValid()).as(json).isTrue();
            assertThat(r.getOutcome()).isEqualTo(VerificationPolicy.ACCEPTED);
            assertThat(r.getCategory()).isIn(policy.getCategories());
            assertThat(r.getSeverity()).isIn("LOW", "MEDIUM", "HIGH");
        }
        assertThat(eval(POTHOLE).getCategory()).isEqualTo("Pothole");
    }

    @Test
    void unrelatedImages_areRejectedAsNotCivic() {
        for (String json : new String[]{SELFIE, FOOD, PET, CLEAN_ROAD, NORMAL_BUILDING, RANDOM_OBJECT}) {
            AIResult r = eval(json);
            assertThat(r.isValid()).as(json).isFalse();
            assertThat(r.getOutcome()).isEqualTo(VerificationPolicy.REJECTED_NOT_CIVIC);
            assertThat(r.getCategory()).isNull();
            assertThat(r.getReason()).isNotBlank();
        }
    }

    @Test
    void ambiguousOrPoorEvidence_isRejectedAsUnverified_evenWhenModelSaysCivic() {
        for (String json : new String[]{BLURRY_LOW_CONF, BLURRY_POOR_QUALITY, NOT_CLEARLY_VISIBLE}) {
            AIResult r = eval(json);
            assertThat(r.isValid()).as(json).isFalse();
            assertThat(r.getOutcome()).isEqualTo(VerificationPolicy.REJECTED_UNVERIFIED);
        }
    }

    @Test
    void highConfidenceAlone_neverAccepts_anImageTheModelCallsNotCivic() {
        assertThat(eval(invalid("Selfie.", 1.0)).isValid()).isFalse();
    }

    @Test
    void confidenceThreshold_isConfigurable() {
        String json = valid("Pothole", "LOW", 0.85);
        assertThat(new VerificationPolicy(0.80, true, "").evaluate(json, mapper).isValid()).isTrue();
        assertThat(new VerificationPolicy(0.90, true, "").evaluate(json, mapper).isValid()).isFalse();
    }

    @Test
    void unsupportedCategoryOrInvalidSeverity_isSafelyRejected() {
        assertThat(eval(valid("Spaceship", "HIGH", 0.99)).isValid()).isFalse();
        assertThat(eval(valid("Pothole", "CATASTROPHIC", 0.99)).isValid()).isFalse();
        assertThat(eval(valid("Pothole", "CATASTROPHIC", 0.99)).getOutcome()).isEqualTo(VerificationPolicy.REJECTED_UNVERIFIED);
    }

    @Test
    void categoryMatching_isTolerantOfCaseAndSeparators_butOnlyForListedCategories() {
        assertThat(eval(valid("broken_streetlight", "LOW", 0.9)).getCategory()).isEqualTo("Broken Streetlight");
        assertThat(new VerificationPolicy(0.8, true, "Pothole").evaluate(valid("Broken Streetlight", "LOW", 0.9), mapper).isValid()).isFalse();
    }

    @Test
    void malformedOrIncompleteResponses_failClosedWithAnException() {
        String[] bad = {
                "not json at all", "[]", "{}", "{\"isCivicIssue\":\"yes\",\"confidence\":0.9,\"reason\":\"x\"}",
                "{\"isCivicIssue\":true,\"confidence\":0.99,\"reason\":\"x\"}",                       // civic verdict missing fields
                "{\"isCivicIssue\":false,\"reason\":\"x\"}",                                              // no confidence
                "{\"isCivicIssue\":false,\"confidence\":1.7,\"reason\":\"x\"}",                           // out of range
                "{\"isCivicIssue\":false,\"confidence\":-0.1,\"reason\":\"x\"}",
                "{\"isCivicIssue\":false,\"confidence\":\"0.9\",\"reason\":\"x\"}",                       // string, not number
                "{\"isCivicIssue\":false,\"confidence\":0.9}"                                             // no reason
        };
        for (String json : bad) {
            assertThatThrownBy(() -> eval(json)).as(json).isInstanceOf(AppException.class)
                    .satisfies(e -> assertThat(((AppException) e).getMessageKey()).isEqualTo("ai.verification.unavailable"));
        }
    }

    @Test
    void overlongReasonAndDescription_areTruncated() {
        String longText = "x".repeat(5000);
        String json = "{\"isCivicIssue\":true,\"issueClearlyVisible\":true,\"imageQuality\":\"CLEAR\",\"category\":\"Pothole\",\"description\":\""
                + longText + "\",\"severity\":\"LOW\",\"confidence\":0.9,\"reason\":\"" + longText + "\"}";
        AIResult r = eval(json);
        assertThat(r.getDescription().length()).isLessThanOrEqualTo(3000);
        assertThat(r.getReason().length()).isLessThanOrEqualTo(400);
    }
}
