package com.iriszone.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FeedbackRequest {
    @Size(max = 100)
    private String citizenName;

    @Size(max = 150)
    private String contactInfo;

    @Pattern(regexp = "PORTAL_SUGGESTION|RESOLUTION_QUALITY|COUNCILLOR_PERFORMANCE|OTHER", message = "{feedback.validation.topic}")
    private String category;

    @Size(max = 40)
    private String complaintId;

    @Min(value = 1, message = "{feedback.validation.rating}")
    @Max(value = 5, message = "{feedback.validation.rating}")
    private int rating;

    @NotBlank(message = "{feedback.validation.commentsRequired}")
    @Size(max = 3000, message = "{feedback.validation.commentsMax}")
    private String comments;
}
