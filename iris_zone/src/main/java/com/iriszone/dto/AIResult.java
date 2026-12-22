package com.iriszone.dto;

import lombok.*;

/**
 * Outcome of AI image verification. {@code valid} is true ONLY when the verification policy accepted
 * the image. The extra fields (confidence, reason, outcome) are informational; the original
 * four-argument constructor is kept for existing callers.
 */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class AIResult {
    private boolean valid;
    private String category;
    private String description;
    private String severity;
    /** Model-reported confidence in [0,1]; NOT a calibrated probability. May be null. */
    private Double confidence;
    /** Short model explanation (shown to the citizen when the image is rejected). */
    private String reason;
    /** ACCEPTED, REJECTED_NOT_CIVIC or REJECTED_UNVERIFIED (null for legacy/manual-review results). */
    private String outcome;

    public AIResult(boolean valid, String category, String description, String severity) {
        this(valid, category, description, severity, null, null, null);
    }
}
