package com.iriszone.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

class AIServiceTest {

    @Test
    void buildFormalComplaintLetter_formatsComplaintForCouncillor() {
        AIService aiService = new AIService(
                "",
                "",
                "gemini-2.5-flash",
                "http://localhost:8080",
                "IRIS ZONE",
                RestClient.builder(),
                new ObjectMapper()
        );

        String letter = aiService.buildFormalComplaintLetter(
                "Road Damage",
                "A large pothole near the bus stop is causing traffic hazards and risk to pedestrians.",
                "HIGH",
                "Ravi Kumar",
                "Ward 12",
                "9876543210"
        );

        assertThat(letter)
                .contains("To the Councillor")
                .contains("Subject: Formal Complaint Regarding Road Damage")
                .contains("Dear Sir/Madam")
                .contains("HIGH")
                .contains("Ravi Kumar")
                .contains("Ward 12")
                .contains("9876543210");
    }

    @Test
    void normalizeToFormalComplaintLetter_addsOfficialLetterStructureWhenMissing() {
        AIService aiService = new AIService(
                "",
                "",
                "gemini-2.5-flash",
                "http://localhost:8080",
                "IRIS ZONE",
                RestClient.builder(),
                new ObjectMapper()
        );

        String letter = aiService.normalizeToFormalComplaintLetter(
                "The road is damaged and needs repair. Please inspect the pothole near the bus stop.",
                "Road Damage",
                "HIGH",
                "Ravi Kumar",
                "Ward 12",
                "9876543210"
        );

        assertThat(letter)
                .contains("To the Councillor")
                .contains("Subject: Formal Complaint Regarding Road Damage")
                .contains("Dear Sir/Madam")
                .contains("Yours faithfully")
                .contains("Ravi Kumar")
                .contains("Ward 12")
                .contains("9876543210");
    }

    @Test
    void generateProfessionalComplaint_appendsCitizenPhoneAtTheEnd() {
        AIService aiService = new AIService(
                "",
                "",
                "gemini-2.5-flash",
                "http://localhost:8080",
                "IRIS ZONE",
                RestClient.builder(),
                new ObjectMapper()
        );

        String letter = aiService.normalizeToFormalComplaintLetter(
                "The road near the market is damaged.",
                "Road Damage",
                "HIGH",
                "Ravi Kumar",
                "Ward 12",
                "9876543210"
        );

        assertThat(letter)
                .contains("Contact: 9876543210")
                .endsWith("Contact: 9876543210");
    }
}
