package com.iriszone.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.iriszone.dto.AIResult;
import com.iriszone.exception.AppException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Decides whether an AI verification response is good enough to accept evidence.
 *
 * Acceptance is deliberately conservative and does NOT rely on confidence alone. ALL of the
 * following must hold: the response parses and has every required field; the model says a civic
 * issue is present AND clearly visible; the image quality is not POOR; the category is one of the
 * supported categories; severity is LOW/MEDIUM/HIGH; a non-empty description and reason are present;
 * and the model-reported confidence is within [0,1] and at least the configured threshold.
 * Anything else is rejected. The confidence value is the model's self-report, not a calibrated
 * probability, so the threshold must be tuned against labelled images (see README).
 */
@Component
public class VerificationPolicy {
    public static final String ACCEPTED = "ACCEPTED";
    public static final String REJECTED_NOT_CIVIC = "REJECTED_NOT_CIVIC";
    public static final String REJECTED_UNVERIFIED = "REJECTED_UNVERIFIED";

    public static final List<String> DEFAULT_CATEGORIES = List.of(
            "Pothole", "Damaged Road", "Broken Pavement", "Garbage Accumulation", "Illegal Dumping",
            "Blocked Drain", "Sewage Overflow", "Waterlogging", "Water Leakage", "Broken Streetlight",
            "Open Manhole", "Damaged Footpath", "Fallen Tree", "Exposed Wiring", "Damaged Public Infrastructure");
    private static final Set<String> SEVERITIES = Set.of("LOW", "MEDIUM", "HIGH");

    private final double minConfidence;
    private final boolean failClosed;
    private final Map<String, String> categories = new LinkedHashMap<>(); // normalised -> canonical

    public VerificationPolicy(@Value("${ai.verification.min-confidence:0.80}") double minConfidence,
                              @Value("${ai.verification.fail-closed:true}") boolean failClosed,
                              @Value("${ai.verification.allowed-categories:}") String allowedCategories) {
        this.minConfidence = minConfidence;
        this.failClosed = failClosed;
        List<String> list = allowedCategories == null || allowedCategories.isBlank()
                ? DEFAULT_CATEGORIES
                : java.util.Arrays.stream(allowedCategories.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        for (String c : list) categories.put(normalise(c), c);
    }

    public static VerificationPolicy defaults() {
        return new VerificationPolicy(0.80, true, "");
    }

    /** Legacy behaviour: AI outage/unconfigured routes the complaint for manual councillor review. */
    public static VerificationPolicy manualReviewFallback() {
        return new VerificationPolicy(0.80, false, "");
    }

    public double getMinConfidence() { return minConfidence; }
    public boolean isFailClosed() { return failClosed; }
    public List<String> getCategories() { return List.copyOf(categories.values()); }

    static String normalise(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
    }

    /**
     * Parses the model's JSON text and applies the acceptance policy.
     * @throws AppException (key ai.verification.unavailable) when the response is malformed or
     *         incomplete: a response that cannot be interpreted is never treated as a pass.
     */
    public AIResult evaluate(String modelJson, ObjectMapper mapper) {
        JsonNode n;
        try {
            n = mapper.readTree(modelJson);
        } catch (Exception e) {
            throw malformed("not valid JSON");
        }
        if (n == null || !n.isObject()) throw malformed("not a JSON object");

        JsonNode civic = n.get("isCivicIssue");
        if (civic == null || !civic.isBoolean()) throw malformed("isCivicIssue missing or not boolean");
        boolean isCivic = civic.asBoolean();

        String reason = text(n, "reason");
        Double confidence = number(n, "confidence");
        if (confidence == null || confidence < 0.0 || confidence > 1.0) throw malformed("confidence missing or out of range");
        if (reason == null) throw malformed("reason missing");
        if (reason.length() > 400) reason = reason.substring(0, 400);

        if (!isCivic) {
            return new AIResult(false, null, reason, null, confidence, reason, REJECTED_NOT_CIVIC);
        }

        // The model claims a civic issue: every further check must pass, otherwise it is "unverified".
        String category = text(n, "category");
        String severity = text(n, "severity");
        String description = text(n, "description");
        JsonNode visible = n.get("issueClearlyVisible");
        String quality = text(n, "imageQuality");
        if (category == null || severity == null || description == null || visible == null || !visible.isBoolean() || quality == null) {
            throw malformed("required field missing for a civic-issue verdict");
        }
        String canonical = categories.get(normalise(category));
        String sev = severity.toUpperCase(Locale.ROOT);
        if (canonical == null || !SEVERITIES.contains(sev)) {
            return new AIResult(false, null, reason, null, confidence, reason, REJECTED_UNVERIFIED);
        }
        boolean poor = "POOR".equalsIgnoreCase(quality);
        if (!visible.asBoolean() || poor || confidence < minConfidence) {
            return new AIResult(false, null, reason, null, confidence, reason, REJECTED_UNVERIFIED);
        }
        if (description.length() > 3000) description = description.substring(0, 3000);
        return new AIResult(true, canonical, description, sev, confidence, reason, ACCEPTED);
    }

    private static AppException malformed(String why) {
        return new AppException("ai.verification.unavailable",
                "Image verification could not be completed (unreadable AI response: " + why + "). Please try again.");
    }

    private static String text(JsonNode n, String field) {
        JsonNode v = n.get(field);
        if (v == null || v.isNull() || !v.isTextual()) return null;
        String s = v.asText().trim();
        return s.isEmpty() ? null : s;
    }

    private static Double number(JsonNode n, String field) {
        JsonNode v = n.get(field);
        return v != null && v.isNumber() ? v.asDouble() : null;
    }
}
