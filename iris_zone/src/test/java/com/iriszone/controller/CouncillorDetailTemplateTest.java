package com.iriszone.controller;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

class CouncillorDetailTemplateTest {

    @Test
    void councillorDetailTemplate_hidesOriginalComplaint_andShowsAiAssistedComplaint() throws IOException {
        Path templatePath = Paths.get("src/main/resources/templates/councillor/detail.html");
        String html = Files.readString(templatePath);

        assertThat(html)
                .contains("AI-Assisted Complaint")
                .contains("AI-assisted complaint is currently unavailable.")
                .doesNotContain("Public's Original Complaint")
                .doesNotContain("Original Complaint")
                .doesNotContain("complaint.originalDescription");
    }
}
