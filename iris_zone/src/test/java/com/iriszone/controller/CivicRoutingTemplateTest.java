package com.iriszone.controller;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

class CivicRoutingTemplateTest {

    @Test
    void complaintForm_supports_manualUploadWardSelection_and_captureRoutingLabels() throws IOException {
        Path htmlPath = Paths.get("src/main/resources/templates/complaint.html");
        String html = Files.readString(htmlPath);

        assertThat(html)
                .contains("Capture Image")
                .contains("Upload File/Image")
                .contains("Ward Selection")
                .contains("complaintSource");
    }

    @Test
    void councillorDetail_showsRoutingMethodBadge() throws IOException {
        Path htmlPath = Paths.get("src/main/resources/templates/councillor/detail.html");
        String html = Files.readString(htmlPath);

        assertThat(html)
                .contains("Routing Method")
                .contains("MANUALLY SELECTED WARD")
                .contains("ON-SITE / GPS ROUTED");
    }

    @Test
    void trackingResults_allowOpeningEachComplaint() throws IOException {
        String html = Files.readString(Paths.get("src/main/resources/templates/track-result.html"));

        assertThat(html)
                .contains("class=\"btn btn-sm btn-outline\"")
                .contains("@{/track/result(complaintId=${c.complaintId})}")
                .contains(">Open</a>");
    }

    @Test
    void trackingResults_showAssignmentSeparatelyFromProgress() throws IOException {
        String html = Files.readString(Paths.get("src/main/resources/templates/track-result.html"));

        assertThat(html)
                .contains(">Assignment</th>")
                .contains("${c.councillor != null ? @i18n.msg('common.assigned','Assigned') : @i18n.msg('common.notAssigned','Not assigned')}")
                .contains("th:classappend=\"'badge-' + ${c.status}\"");
    }

    @Test
    void loginForms_submitToSharedSecurityEndpoint() throws IOException {
        String councillorLogin = Files.readString(Paths.get("src/main/resources/templates/councillor/login.html"));
        String adminLogin = Files.readString(Paths.get("src/main/resources/templates/admin/login.html"));

        assertThat(councillorLogin).contains("action=\"/login\" method=\"post\"");
        assertThat(adminLogin).contains("action=\"/login\" method=\"post\"");
    }

    @Test
    void councillorLogin_clearsExistingSessionBeforeRendering() throws IOException {
        String authController = Files.readString(Paths.get("src/main/java/com/iriszone/controller/AuthController.java"));

        assertThat(authController)
                .contains("request.getSession(false)")
                .contains("session.invalidate()")
                .contains("SecurityContextHolder.clearContext()");
    }
}
