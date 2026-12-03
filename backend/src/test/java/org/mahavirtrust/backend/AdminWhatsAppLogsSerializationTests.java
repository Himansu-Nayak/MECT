package org.mahavirtrust.backend;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mahavirtrust.backend.controller.AdminWhatsAppController;
import org.mahavirtrust.backend.dto.WhatsAppMessageLogResponse;
import org.mahavirtrust.backend.dto.donation.SubmitManualSbiUtrRequest;
import org.mahavirtrust.backend.entity.Donation;
import org.mahavirtrust.backend.entity.DonationProgramme;
import org.mahavirtrust.backend.entity.WhatsAppMessageLog;
import org.mahavirtrust.backend.repository.DonationProgrammeRepository;
import org.mahavirtrust.backend.repository.DonationRepository;
import org.mahavirtrust.backend.repository.WhatsAppMessageLogRepository;
import org.mahavirtrust.backend.service.donation.DonationLifecycleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regression test verifying that /api/v1/admin/whatsapp/logs serializes cleanly
 * outside an open Hibernate session without triggering LazyInitializationException on Donation.
 */
@SpringBootTest
@ActiveProfiles("test")
public class AdminWhatsAppLogsSerializationTests {

    @Autowired private AdminWhatsAppController adminWhatsAppController;
    @Autowired private DonationLifecycleService donationService;
    @Autowired private DonationProgrammeRepository programmeRepository;
    @Autowired private DonationRepository donationRepository;
    @Autowired private WhatsAppMessageLogRepository messageLogRepository;
    @Autowired private ObjectMapper objectMapper;

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /api/v1/admin/whatsapp/logs serializes outside Hibernate session without LazyInitializationException")
    void testGetLogsSerializesSafelyWithoutOpenSession() throws Exception {
        DonationProgramme programme = programmeRepository.findByCode("EDUCATION_LEARNING").orElseGet(() -> {
            DonationProgramme p = new DonationProgramme();
            p.setCode("EDUCATION_LEARNING");
            p.setName("Education & Learning (Shiksha Setu)");
            p.setTagline("Education Support");
            p.setDescription("Test programme");
            p.setActive(true);
            return programmeRepository.save(p);
        });

        String utr = "SBINLOGTEST" + System.currentTimeMillis();
        SubmitManualSbiUtrRequest req = new SubmitManualSbiUtrRequest(
                programme.getCode(),
                new BigDecimal("1500.00"),
                "Test Donor",
                "testdonor@example.com",
                "9876543219",
                "Balangir, Odisha",
                "ABCDE1234F",
                null,
                false,
                true,
                true,
                utr,
                LocalDate.now(),
                "Direct Transfer",
                "Ref",
                null
        );

        Map<String, Object> result = donationService.submitManualSbiUtrClaim(null, req, "127.0.0.1");
        assertThat(result).containsKey("donationReference");
        String donationRef = (String) result.get("donationReference");
        Donation donation = donationRepository.findByDonationReference(donationRef).orElseThrow();
        Long donationId = donation.getId();

        List<WhatsAppMessageLog> donationLogs = messageLogRepository.findByDonationId(donationId);
        assertThat(donationLogs).isNotEmpty();

        // Call controller outside any @Transactional boundary (Hibernate session closed before serialization)
        ResponseEntity<List<WhatsAppMessageLogResponse>> response = adminWhatsAppController.getLogs();
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isNotNull();

        String json = objectMapper.writeValueAsString(response.getBody());
        assertThat(json).contains("\"donationId\":" + donationId);
        assertThat(json).doesNotContain("testdonor@example.com");
        assertThat(json).doesNotContain("ABCDE1234F");
    }
}
