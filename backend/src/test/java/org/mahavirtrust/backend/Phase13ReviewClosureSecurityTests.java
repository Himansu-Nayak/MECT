package org.mahavirtrust.backend;

import org.junit.jupiter.api.Test;
import org.mahavirtrust.backend.dto.donation.InitiateDonationRequest;
import org.mahavirtrust.backend.dto.donation.SubmitManualSbiUtrRequest;
import org.mahavirtrust.backend.entity.Donation;
import org.mahavirtrust.backend.entity.DonationProgramme;
import org.mahavirtrust.backend.entity.DonorMessagingPreference;
import org.mahavirtrust.backend.entity.PortalUser;
import org.mahavirtrust.backend.repository.DonationProgrammeRepository;
import org.mahavirtrust.backend.repository.DonationRepository;
import org.mahavirtrust.backend.repository.DonorMessagingPreferenceRepository;
import org.mahavirtrust.backend.repository.PortalUserRepository;
import org.mahavirtrust.backend.service.donation.DonationLifecycleService;
import org.mahavirtrust.backend.service.notification.whatsapp.DonorMessagingPreferenceService;
import org.mahavirtrust.backend.service.portal.DefaultGoogleTokenVerifier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class Phase13ReviewClosureSecurityTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private DonationLifecycleService donationService;
    @Autowired private DonationRepository donationRepository;
    @Autowired private DonationProgrammeRepository programmeRepository;
    @Autowired private PortalUserRepository portalUserRepository;
    @Autowired private DonorMessagingPreferenceService messagingPreferenceService;
    @Autowired private DonorMessagingPreferenceRepository messagingPreferenceRepository;

    @Test
    void googleTokenVerifier_blankClientId_failsClosed() {
        DefaultGoogleTokenVerifier verifier = new DefaultGoogleTokenVerifier("", objectMapper);
        assertThatThrownBy(() -> verifier.verifyToken("header.payload.signature"))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void globalExceptionHandler_malformedJson_doesNotLeakParserInternals() throws Exception {
        mockMvc.perform(post("/portal/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid or malformed JSON request payload."));
    }

    @Test
    void whatsappConsentUpdate_preservesSmsConsent() {
        String phone = "+919876500111";
        messagingPreferenceService.saveOrUpdateConsent(phone, null, null, false, false, "127.0.0.1", "TEST_INIT");
        messagingPreferenceService.saveOrUpdateWhatsAppConsent(phone, true, "WHATSAPP_INBOUND_START", "INBOUND_WEBHOOK_START");

        DonorMessagingPreference pref = messagingPreferenceRepository.findByDonorPhone("919876500111").orElseThrow();
        assertThat(pref.isWhatsappConsent()).isTrue();
        assertThat(pref.isSmsConsent()).isFalse();
    }

    @Test
    void guestManualClaim_withStrangerEmailOrPhone_doesNotLinkToStrangerPortalUser() {
        PortalUser stranger = new PortalUser();
        stranger.setUserUuid(UUID.randomUUID().toString());
        stranger.setPrimaryEmail("stranger-" + UUID.randomUUID().toString().substring(0, 6) + "@mect.org.in");
        stranger.setPrimaryPhone("+9198111" + String.format("%05d", (int) (Math.random() * 99999)));
        stranger.setStatus("ACTIVE");
        stranger.setProfileCompleted(true);
        stranger = portalUserRepository.save(stranger);

        DonationProgramme prog = programmeRepository.findAll().stream().findFirst().orElseThrow();

        SubmitManualSbiUtrRequest req = new SubmitManualSbiUtrRequest(
                prog.getCode(),
                new BigDecimal("500.00"),
                "Guest Donor",
                stranger.getPrimaryEmail(),
                stranger.getPrimaryPhone(),
                "Bhubaneswar",
                null,
                null,
                false,
                true,
                false,
                "UTR" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(),
                LocalDate.now(),
                "UPI",
                "Guest test",
                null
        );

        var res = donationService.submitManualSbiUtrClaim(null, req, "127.0.0.1");
        String ref = (String) res.get("donationReference");
        Donation saved = donationRepository.findByDonationReference(ref).orElseThrow();
        assertThat(saved.getPortalUser()).isNull();
    }

    @Test
    void submitManualSbiUtrClaim_existingPortalDonation_rejectsUnauthorizedCaller() {
        PortalUser owner = new PortalUser();
        owner.setUserUuid(UUID.randomUUID().toString());
        owner.setPrimaryEmail("owner-" + UUID.randomUUID().toString().substring(0, 6) + "@mect.org.in");
        owner.setStatus("ACTIVE");
        owner.setProfileCompleted(true);
        owner = portalUserRepository.save(owner);

        DonationProgramme prog = programmeRepository.findAll().stream().findFirst().orElseThrow();
        Donation d = new Donation();
        d.setDonationReference("MECT-DON-TEST-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        d.setPortalUser(owner);
        d.setProgramme(prog);
        d.setAmount(new BigDecimal("1000.00"));
        d.setCurrency("INR");
        d.setFrequency("ONE_TIME");
        d.setDonorName("Owner Donor");
        d.setDonorEmail(owner.getPrimaryEmail());
        d.setPaymentMethod("UPI_QR");
        d.setStatus("PENDING_TRANSFER");
        d = donationRepository.save(d);

        SubmitManualSbiUtrRequest hijackReq = new SubmitManualSbiUtrRequest(
                prog.getCode(),
                new BigDecimal("1000.00"),
                "Attacker",
                "attacker@example.com",
                "+919999900001",
                null,
                null,
                null,
                false,
                true,
                false,
                "UTR" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(),
                LocalDate.now(),
                "UPI",
                null,
                d.getDonationReference()
        );

        assertThatThrownBy(() -> donationService.submitManualSbiUtrClaim(null, hijackReq, "127.0.0.1"))
                .isInstanceOf(AccessDeniedException.class);
    }
}
