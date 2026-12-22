package com.iriszone.service;

/** Canned model answers (JSON text) shaped like what the strict prompt asks Gemini to return. */
final class VerificationFixtures {
    private VerificationFixtures() {}

    static String valid(String category, String severity, double confidence) {
        return "{\"isCivicIssue\":true,\"issueClearlyVisible\":true,\"imageQuality\":\"CLEAR\",\"category\":\"" + category
                + "\",\"description\":\"A visible " + category.toLowerCase() + " is present in the public area.\",\"severity\":\"" + severity
                + "\",\"confidence\":" + confidence + ",\"reason\":\"The problem is clearly visible.\"}";
    }

    static String invalid(String reason, double confidence) {
        return "{\"isCivicIssue\":false,\"issueClearlyVisible\":false,\"imageQuality\":\"CLEAR\",\"category\":null,\"description\":null,"
                + "\"severity\":null,\"confidence\":" + confidence + ",\"reason\":\"" + reason + "\"}";
    }

    static final String POTHOLE = valid("Pothole", "MEDIUM", 0.94);
    static final String GARBAGE = valid("Garbage Accumulation", "HIGH", 0.91);
    static final String SEWAGE = valid("Sewage Overflow", "HIGH", 0.9);
    static final String STREETLIGHT = valid("Broken Streetlight", "LOW", 0.85);
    static final String SELFIE = invalid("The image is a personal selfie without a visible civic issue.", 0.97);
    static final String FOOD = invalid("The image shows food.", 0.98);
    static final String PET = invalid("The image shows a pet.", 0.98);
    static final String CLEAN_ROAD = invalid("The road is intact with no visible damage.", 0.93);
    static final String NORMAL_BUILDING = invalid("The building shows no visible damage.", 0.9);
    static final String RANDOM_OBJECT = invalid("A random object with no civic relevance.", 0.95);
    /** Model says civic issue but is unsure / image poor / issue not clearly visible. */
    static final String BLURRY_LOW_CONF = valid("Pothole", "LOW", 0.45);
    static final String BLURRY_POOR_QUALITY = "{\"isCivicIssue\":true,\"issueClearlyVisible\":true,\"imageQuality\":\"POOR\",\"category\":\"Pothole\","
            + "\"description\":\"Possibly a pothole.\",\"severity\":\"LOW\",\"confidence\":0.95,\"reason\":\"Blurry.\"}";
    static final String NOT_CLEARLY_VISIBLE = "{\"isCivicIssue\":true,\"issueClearlyVisible\":false,\"imageQuality\":\"ACCEPTABLE\",\"category\":\"Garbage Accumulation\","
            + "\"description\":\"Maybe waste.\",\"severity\":\"LOW\",\"confidence\":0.95,\"reason\":\"Not clear.\"}";
}
