package org.mahavirtrust.backend.service.donation;

import org.mahavirtrust.backend.dto.donation.InitiateDonationRequest;
import org.mahavirtrust.backend.dto.donation.ReviewManualSbiClaimRequest;
import org.mahavirtrust.backend.dto.donation.SubmitManualSbiUtrRequest;
import org.mahavirtrust.backend.dto.donation.VerifyGatewayPaymentRequest;
import org.mahavirtrust.backend.entity.*;
import org.mahavirtrust.backend.exception.DuplicateResourceException;
import org.mahavirtrust.backend.exception.ResourceNotFoundException;
import org.mahavirtrust.backend.repository.*;
import org.mahavirtrust.backend.service.AuditLogService;
import org.mahavirtrust.backend.service.notification.EmailTemplateRenderer;
import org.mahavirtrust.backend.service.notification.NotificationOutboxService;
import org.mahavirtrust.backend.service.notification.whatsapp.DonorMessagingPreferenceService;
import org.mahavirtrust.backend.service.notification.whatsapp.WhatsAppNotificationService;
import org.mahavirtrust.backend.service.payment.CashfreePaymentGatewayService;
import org.mahavirtrust.backend.service.payment.PaymentGatewayProvider;
import org.mahavirtrust.backend.service.payment.RazorpayPaymentGatewayService;
import org.mahavirtrust.backend.service.receipt.ReceiptPdfService;
import org.mahavirtrust.backend.util.HmacCryptoUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.mahavirtrust.backend.service.collection.CollectionFinancialService;
import org.mahavirtrust.backend.service.collection.StaffAndProjectService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class DonationLifecycleService {

    private static final Logger log = LoggerFactory.getLogger(DonationLifecycleService.class);

    private static final String FACTUAL_STATUTORY_NOTE = "Acknowledges voluntary contribution received into Mahaveer Educational & Charitable Trust's verified ledger (Registered Trust Deed Balangir Doc No. 40311302194; Trust PAN: AADTM5474F; MCA CSR-1: CSR00081063). "
            +
            "This receipt is an Institutional Payment Acknowledgement and does NOT itself constitute a Section 80G tax-exemption certificate for FY 2026-27 unless issued alongside an active verified 80G approval order.";

    private final DonationProgrammeRepository programmeRepository;
    private final DonationRepository donationRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentEventRepository paymentEventRepository;
    private final PaymentReconciliationLogRepository reconciliationLogRepository;
    private final DonationReceiptRepository receiptRepository;
    private final PortalUserRepository portalUserRepository;
    private final PortalUserRoleRepository portalUserRoleRepository;
    private final CashfreePaymentGatewayService cashfreeGatewayService;
    private final RazorpayPaymentGatewayService razorpayGatewayService;
    private final ReceiptPdfService receiptPdfService;
    private final NotificationOutboxService outboxService;
    private final EmailTemplateRenderer emailRenderer;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;
    private final PaymentConfigurationService paymentConfigurationService;
    private final ManualBankTransferClaimRepository manualClaimRepository;
    private final WhatsAppNotificationService whatsAppNotificationService;
    private final DonorMessagingPreferenceService donorMessagingPreferenceService;

    private final String activeProviderName;
    private final int qrExpiryMinutes;
    private final boolean schedulingEnabled;

    @Autowired(required = false)
    private StaffAndProjectService staffAndProjectService;

    @Autowired(required = false)
    private CollectionProjectRepository collectionProjectRepository;

    @Autowired(required = false)
    private CollectionFinancialService collectionFinancialService;

    public DonationLifecycleService(
            DonationProgrammeRepository programmeRepository,
            DonationRepository donationRepository,
            PaymentRepository paymentRepository,
            PaymentEventRepository paymentEventRepository,
            PaymentReconciliationLogRepository reconciliationLogRepository,
            DonationReceiptRepository receiptRepository,
            PortalUserRepository portalUserRepository,
            PortalUserRoleRepository portalUserRoleRepository,
            CashfreePaymentGatewayService cashfreeGatewayService,
            RazorpayPaymentGatewayService razorpayGatewayService,
            ReceiptPdfService receiptPdfService,
            NotificationOutboxService outboxService,
            EmailTemplateRenderer emailRenderer,
            AuditLogService auditLogService,
            ObjectMapper objectMapper,
            PaymentConfigurationService paymentConfigurationService,
            ManualBankTransferClaimRepository manualClaimRepository,
            WhatsAppNotificationService whatsAppNotificationService,
            DonorMessagingPreferenceService donorMessagingPreferenceService,
            @Value("${app.payment.provider:CASHFREE}") String activeProviderName,
            @Value("${app.payment.qr-expiry-minutes:15}") int qrExpiryMinutes,
            @Value("${app.scheduling.enabled:true}") boolean schedulingEnabled) {
        this.programmeRepository = programmeRepository;
        this.donationRepository = donationRepository;
        this.paymentRepository = paymentRepository;
        this.paymentEventRepository = paymentEventRepository;
        this.reconciliationLogRepository = reconciliationLogRepository;
        this.receiptRepository = receiptRepository;
        this.portalUserRepository = portalUserRepository;
        this.portalUserRoleRepository = portalUserRoleRepository;
        this.cashfreeGatewayService = cashfreeGatewayService;
        this.razorpayGatewayService = razorpayGatewayService;
        this.receiptPdfService = receiptPdfService;
        this.outboxService = outboxService;
        this.emailRenderer = emailRenderer;
        this.auditLogService = auditLogService;
        this.objectMapper = objectMapper;
        this.paymentConfigurationService = paymentConfigurationService;
        this.manualClaimRepository = manualClaimRepository;
        this.whatsAppNotificationService = whatsAppNotificationService;
        this.donorMessagingPreferenceService = donorMessagingPreferenceService;
        this.activeProviderName = activeProviderName != null ? activeProviderName.trim().toUpperCase(Locale.ROOT)
                : "CASHFREE";
        this.qrExpiryMinutes = qrExpiryMinutes;
        this.schedulingEnabled = schedulingEnabled;
    }

    private PaymentGatewayProvider resolveActiveGateway() {
        return resolveGateway(activeProviderName);
    }

    private PaymentGatewayProvider resolveGateway(String providerName) {
        if (providerName != null && "CASHFREE".equalsIgnoreCase(providerName.trim())) {
            return cashfreeGatewayService;
        }
        return razorpayGatewayService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listActiveProgrammes() {
        return programmeRepository.findByActiveTrueOrderByDisplayOrderAsc().stream()
                .map(this::mapProgramme)
                .toList();
    }

    public Map<String, Object> getGatewayStatus() {
        PaymentGatewayProvider.GatewayStatus st = resolveActiveGateway().getGatewayStatus();
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("provider", st.provider());
        res.put("configured", st.configured());
        res.put("sandboxMode", st.sandboxMode());
        res.put("dynamicQrSupported", st.dynamicQrSupported());
        res.put("checkoutMode", st.checkoutMode());
        res.put("checkoutEnvironment", st.checkoutEnvironment());
        res.put("reason", st.reason());
        return res;
    }

    @Transactional
    public Map<String, Object> initiateDonation(Long optionalPortalUserId, InitiateDonationRequest req,
            String clientIp) {
        return initiateWithGateway(optionalPortalUserId, req, resolveActiveGateway(), clientIp);
    }

    @Transactional
    public Map<String, Object> initiateCashfreeDonation(Long optionalPortalUserId, InitiateDonationRequest req,
            String clientIp) {
        return initiateWithGateway(optionalPortalUserId, req, cashfreeGatewayService, clientIp);
    }

    public DonationProgramme resolveActiveProgramme(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            rawCode = "GENERAL_FUND";
        }
        String code = rawCode.trim().toUpperCase(Locale.ROOT);
        String normalized = switch (code) {
            case "GENERAL", "GENERAL_FUND", "CORPUS" -> "GENERAL_FUND";
            case "EDUCATION", "EDUCATION_LEARNING", "SCHOLARSHIP", "SHIKSHA" -> "EDUCATION_LEARNING";
            case "WATER", "SAFE_WATER_SANITATION", "JAL_SEVA" -> "SAFE_WATER_SANITATION";
            case "WOMEN", "WOMEN_EMPOWERMENT", "SWAVALAMBAN" -> "WOMEN_EMPOWERMENT";
            case "FOOD", "FOOD_SECURITY_RELIEF", "JAN_AHAR", "NUTRITION" -> "FOOD_SECURITY_RELIEF";
            case "COMMUNITY", "COMMUNITY_WELFARE" -> "COMMUNITY_WELFARE";
            case "HANUMAN_MURTI", "HANUMAN", "MURTI" -> "HANUMAN_MURTI";
            default -> code;
        };

        return programmeRepository.findByCode(normalized)
                .or(() -> programmeRepository.findByCode(code))
                .filter(DonationProgramme::isActive)
                .orElseThrow(
                        () -> new IllegalArgumentException("Selected donation programme is unavailable or inactive."));
    }

    private Map<String, Object> initiateWithGateway(
            Long optionalPortalUserId,
            InitiateDonationRequest req,
            PaymentGatewayProvider gateway,
            String clientIp) {
        paymentConfigurationService.validateDonationAmount(req.amount());
        Map<String, Object> publicConfig = paymentConfigurationService.getPublicConfigMap();

        DonationProgramme programme = resolveActiveProgramme(req.programmeCode());

        if (programme.isGeneralFund() && !Boolean.TRUE.equals(publicConfig.get("generalFundEnabled"))) {
            throw new IllegalArgumentException(
                    "General Fund contributions are currently disabled by MECT administration.");
        }
        if ("CASHFREE".equalsIgnoreCase(gateway.getGatewayStatus().provider())
                && !Boolean.TRUE.equals(publicConfig.get("cashfreeEnabled"))) {
            throw new IllegalArgumentException(
                    "Online Cashfree checkout is currently paused. Please use the verified SBI direct transfer option.");
        }

        PortalUser portalUser = optionalPortalUserId != null
                ? portalUserRepository.findById(optionalPortalUserId).orElse(null)
                : null;

        Donation donation = new Donation();
        donation.setDonationReference("MECT-DON-" + Year.now().getValue() + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT));
        donation.setPortalUser(portalUser);
        donation.setProgramme(programme);

        applyStaffAndProjectAttribution(donation, req.staffQrToken(), req.collectionProjectCode());
        donation.setAmount(req.amount().setScale(2, RoundingMode.HALF_UP));
        donation.setCurrency("INR");
        donation.setFrequency("ONE_TIME");
        donation.setDonorName(req.donorName().trim());
        donation.setDonorEmail(req.donorEmail() != null && !req.donorEmail().isBlank()
                ? req.donorEmail().trim().toLowerCase(Locale.ROOT)
                : (portalUser != null ? portalUser.getPrimaryEmail() : null));
        donation.setDonorPhone(req.donorPhone() != null && !req.donorPhone().isBlank()
                ? req.donorPhone().trim()
                : (portalUser != null ? portalUser.getPrimaryPhone() : null));
        donation.setDonorAddress(
                req.donorAddress() != null && !req.donorAddress().isBlank() ? req.donorAddress().trim() : null);
        donation.setDonorPan(
                req.donorPan() != null && !req.donorPan().isBlank() ? req.donorPan().trim().toUpperCase(Locale.ROOT)
                        : null);
        donation.setDedicationMessage(
                req.dedicationMessage() != null && !req.dedicationMessage().isBlank() ? req.dedicationMessage().trim()
                        : null);
        donation.setAnonymous(req.anonymous());
        donation.setCommunicationConsent(req.communicationConsent() == null || req.communicationConsent());
        boolean waConsent = (req.whatsappConsent() != null && req.whatsappConsent())
                || (req.communicationConsent() != null && req.communicationConsent());
        donation.setWhatsappConsent(waConsent);
        if (waConsent && donation.getDonorPhone() != null && !donation.getDonorPhone().isBlank()) {
            donorMessagingPreferenceService.saveOrUpdateConsent(
                    donation.getDonorPhone(),
                    donation.getDonorEmail(),
                    portalUser != null ? portalUser.getId() : null,
                    true,
                    false,
                    clientIp,
                    "DONATION_CHECKOUT");
        }
        String defaultMethod = "CASHFREE".equalsIgnoreCase(gateway.getGatewayStatus().provider()) ? "GATEWAY_CHECKOUT"
                : "UPI_QR";
        donation.setPaymentMethod(
                req.paymentMethod() != null && !req.paymentMethod().isBlank() ? req.paymentMethod() : defaultMethod);
        donation.setStatus("CREATED");
        donation = donationRepository.save(donation);

        Instant expiresAt = Instant.now().plus(qrExpiryMinutes, ChronoUnit.MINUTES);
        PaymentGatewayProvider.InitiatedPayment gw = gateway.createDynamicQrOrder(donation, expiresAt);

        Payment payment = new Payment();
        payment.setDonation(donation);
        payment.setProvider(gw.provider());
        payment.setProviderOrderId(gw.providerOrderId());
        payment.setProviderQrId(gw.providerQrId());
        payment.setCfOrderId(gw.cfOrderId());
        payment.setPaymentSessionId(gw.paymentSessionId());
        payment.setGatewayRawStatus(gw.paymentSessionId() != null ? "ACTIVE" : null);
        payment.setUpiUri(gw.upiUri());
        payment.setQrImageUrl(gw.qrImageUrl());
        payment.setAmount(donation.getAmount());
        payment.setCurrency(donation.getCurrency());
        payment.setStatus("PENDING");
        payment.setExpiresAt(gw.expiresAt());
        payment = paymentRepository.save(payment);

        donation.setStatus("PENDING");
        donationRepository.save(donation);

        recordReconciliation(donation, payment, "CREATED", "PENDING", "INITIATION",
                portalUser != null ? "portal:" + portalUser.getUserUuid() : "PUBLIC_CHECKOUT",
                "Payment initiated via " + gw.provider());

        if (donation.getDonorEmail() != null) {
            outboxService.enqueueEmail(
                    "DON_INIT:" + donation.getId(),
                    "DONATION_INITIATED",
                    portalUser != null ? portalUser.getId() : null,
                    donation.getId(),
                    donation.getDonorEmail(),
                    true,
                    emailRenderer.renderDonationInitiatedEmail(
                            donation.isAnonymous() ? "Supporter" : donation.getDonorName(),
                            "INR " + donation.getAmount().toPlainString(),
                            programme.getName(),
                            donation.getDonationReference()),
                    null,
                    Map.of("donationReference", donation.getDonationReference()));
        }

        auditLogService.record(
                portalUser != null ? "portal:" + portalUser.getUserUuid() : "PUBLIC_CHECKOUT",
                "DONATION_INITIATED",
                "DONATION",
                donation.getDonationReference(),
                clientIp,
                "Programme=" + programme.getCode() + ", Amount=" + donation.getAmount() + ", Provider="
                        + gw.provider()
                        + (donation.getStaff() != null ? ", Staff=" + donation.getStaff().getStaffCode() : "")
                        + (donation.getCollectionProject() != null
                                ? ", Project=" + donation.getCollectionProject().getProjectCode()
                                : ""));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("donationReference", donation.getDonationReference());
        response.put("orderId", payment.getProviderOrderId());
        response.put("status", donation.getStatus());
        response.put("amount", donation.getAmount());
        response.put("currency", donation.getCurrency());
        response.put("programmeCode", programme.getCode());
        response.put("programmeName", programme.getName());
        response.put("paymentMethod", donation.getPaymentMethod());
        response.put("provider", payment.getProvider());
        response.put("providerOrderId", payment.getProviderOrderId());
        response.put("providerQrId", payment.getProviderQrId());
        response.put("cfOrderId", payment.getCfOrderId());
        response.put("paymentSessionId", payment.getPaymentSessionId());
        response.put("checkoutEnvironment", gw.checkoutEnvironment());
        response.put("checkoutMode", gateway.getGatewayStatus().checkoutMode());
        response.put("upiUri", payment.getUpiUri());
        response.put("qrImageUrl", payment.getQrImageUrl());
        response.put("qrSvg", gw.qrSvg());
        response.put("expiresAt", payment.getExpiresAt());
        return response;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPublicStatus(String donationReference) {
        Donation d = donationRepository.findByDonationReference(donationReference)
                .orElseThrow(() -> new ResourceNotFoundException("Donation reference not found: " + donationReference));
        return buildPublicStatusMap(d);
    }

    private Map<String, Object> buildPublicStatusMap(Donation d) {
        Payment p = paymentRepository.findTopByDonationIdOrderByCreatedAtDesc(d.getId()).orElse(null);
        DonationReceipt r = receiptRepository.findByDonationId(d.getId()).orElse(null);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("donationReference", d.getDonationReference());
        res.put("orderId", p != null ? p.getProviderOrderId() : d.getDonationReference());
        res.put("cfOrderId", p != null ? p.getCfOrderId() : null);
        res.put("provider", p != null ? p.getProvider() : null);
        res.put("status", d.getStatus());
        res.put("amount", d.getAmount());
        res.put("currency", d.getCurrency());
        res.put("programmeName", d.getProgramme().getName());
        res.put("paymentMethod", d.getPaymentMethod());
        res.put("paymentStatus", p != null ? p.getStatus() : d.getStatus());
        res.put("gatewayStatus", p != null ? p.getGatewayRawStatus() : null);
        res.put("paymentGroup", p != null ? p.getPaymentGroup() : null);
        res.put("bankReference", p != null ? p.getBankReference() : null);
        res.put("failureReason", p != null ? p.getFailureReason() : null);
        res.put("expiresAt", p != null ? p.getExpiresAt() : null);
        res.put("confirmedAt", d.getConfirmedAt());
        res.put("receiptNumber", r != null ? r.getReceiptNumber() : null);
        res.put("receiptAvailable", r != null);
        return res;
    }

    @Transactional
    public Map<String, Object> verifyCashfreeOrderStatus(String orderIdOrRef, boolean refreshFromGateway, String source,
            String actor) {
        Payment payment = paymentRepository.findByProviderOrderIdForUpdate(orderIdOrRef)
                .orElseGet(() -> donationRepository.findByDonationReference(orderIdOrRef)
                        .flatMap(d -> paymentRepository.findTopByDonationIdOrderByCreatedAtDesc(d.getId()))
                        .orElseThrow(() -> new ResourceNotFoundException("Payment order not found: " + orderIdOrRef)));

        Donation donation = payment.getDonation();
        if ("SUCCESSFUL".equals(payment.getStatus()) || "REFUNDED".equals(payment.getStatus())) {
            return buildPublicStatusMap(donation);
        }

        if (refreshFromGateway && "CASHFREE".equalsIgnoreCase(payment.getProvider())
                && cashfreeGatewayService.isConfigured()) {
            CashfreePaymentGatewayService.CashfreeVerifiedOrder verified = cashfreeGatewayService
                    .fetchAndNormalizeOrderStatus(
                            payment.getProviderOrderId(),
                            payment.getAmount(),
                            payment.getCurrency());
            if (verified.cfOrderId() != null)
                payment.setCfOrderId(verified.cfOrderId());
            if (verified.orderStatus() != null)
                payment.setGatewayRawStatus(verified.orderStatus());
            if (verified.paymentGroup() != null)
                payment.setPaymentGroup(verified.paymentGroup());
            if (verified.bankReference() != null)
                payment.setBankReference(verified.bankReference());
            if (verified.payerUpiId() != null)
                payment.setPayerUpiId(verified.payerUpiId());
            if (verified.paymentMethodType() != null)
                payment.setPaymentMethodType(verified.paymentMethodType());
            if (verified.upiChannel() != null)
                payment.setUpiChannel(verified.upiChannel());
            if (verified.gatewayPaymentTime() != null)
                payment.setGatewayPaymentTime(verified.gatewayPaymentTime());
            paymentRepository.save(payment);

            String normalized = verified.normalizedStatus();
            if ("SUCCESSFUL".equals(normalized)) {
                String eventId = "cf_verify:"
                        + (verified.cfPaymentId() != null ? verified.cfPaymentId() : payment.getProviderOrderId());
                confirmSuccessfulPaymentInternal(
                        "CASHFREE",
                        eventId,
                        payment.getProviderOrderId(),
                        null,
                        verified.cfPaymentId(),
                        "Verified via Cashfree order lookup order_status=" + verified.orderStatus()
                                + ", payment_status=" + verified.paymentStatus(),
                        true,
                        source,
                        actor);
            } else if ("USER_DROPPED".equals(normalized) || "FAILED".equals(normalized)
                    || "EXPIRED".equals(normalized)) {
                String prev = payment.getStatus();
                if (!prev.equals(normalized)) {
                    payment.setStatus(normalized);
                    payment.setFailureReason(verified.failureReason());
                    if (verified.cfPaymentId() != null)
                        payment.setProviderPaymentId(verified.cfPaymentId());
                    paymentRepository.save(payment);
                    donation.setStatus(normalized);
                    donationRepository.save(donation);
                    recordReconciliation(donation, payment, prev, normalized, source, actor,
                            verified.failureReason() != null ? verified.failureReason()
                                    : "Gateway status=" + verified.orderStatus());
                }
            }
        }
        return buildPublicStatusMap(donation);
    }

    @Transactional
    public Map<String, Object> reconcileDonationForAdmin(String donationReference, String adminActor, String clientIp) {
        Donation donation = donationRepository.findByDonationReference(donationReference)
                .orElseThrow(() -> new ResourceNotFoundException("Donation reference not found: " + donationReference));
        Payment payment = paymentRepository.findTopByDonationIdOrderByCreatedAtDesc(donation.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No payment record associated with donation: " + donationReference));

        Map<String, Object> result;
        if ("CASHFREE".equalsIgnoreCase(payment.getProvider())) {
            result = verifyCashfreeOrderStatus(payment.getProviderOrderId(), true, "ADMIN_RECONCILE", adminActor);
        } else {
            result = buildPublicStatusMap(donation);
        }
        auditLogService.record(
                adminActor,
                "ADMIN_PAYMENT_RECONCILED",
                "DONATION",
                donationReference,
                clientIp,
                "Provider=" + payment.getProvider() + ", Status=" + result.get("status"));
        return result;
    }

    @Transactional
    public Map<String, Object> verifyGatewayCheckoutCallback(Long optionalPortalUserId, VerifyGatewayPaymentRequest req,
            String clientIp) {
        Donation donation = donationRepository.findByDonationReference(req.donationReference())
                .orElseThrow(() -> new ResourceNotFoundException("Donation reference not found"));

        if (donation.getPortalUser() != null && optionalPortalUserId != null
                && !donation.getPortalUser().getId().equals(optionalPortalUserId)) {
            throw new AccessDeniedException("Not authorised to verify this donation.");
        }

        Payment payment = paymentRepository.findByProviderOrderId(req.providerOrderId()).orElse(null);
        String providerName = payment != null ? payment.getProvider() : activeProviderName;
        PaymentGatewayProvider gateway = resolveGateway(providerName);

        boolean valid = gateway.verifyCheckoutSignature(
                req.providerOrderId(), req.providerPaymentId(), req.signature());
        if (!valid) {
            throw new BadCredentialsException("Payment gateway signature verification failed.");
        }

        String syntheticEventId = "checkout_verify:" + req.providerPaymentId();
        confirmSuccessfulPaymentInternal(
                providerName,
                syntheticEventId,
                req.providerOrderId(),
                null,
                req.providerPaymentId(),
                "CHECKOUT_SIGNATURE_VERIFIED",
                true,
                "GATEWAY_VERIFY",
                clientIp);

        return getPublicStatus(donation.getDonationReference());
    }

    @Transactional
    public Map<String, Object> processCashfreeWebhook(String timestampHeader, String rawPayload, String signatureHeader,
            String clientIp) {
        boolean sigValid = cashfreeGatewayService.verifyWebhookSignature(timestampHeader, rawPayload, signatureHeader);
        String safePayload = rawPayload != null ? rawPayload : "";
        String payloadSha = HmacCryptoUtil.sha256Hex(safePayload);

        if (!sigValid) {
            PaymentEvent rejected = new PaymentEvent();
            rejected.setProvider("CASHFREE");
            rejected.setProviderEventId(
                    "REJECTED_CF:" + payloadSha.substring(0, 16) + ":" + UUID.randomUUID().toString().substring(0, 6));
            rejected.setEventType("INVALID_SIGNATURE");
            rejected.setSignatureVerified(false);
            rejected.setPayloadSha256(payloadSha);
            rejected.setRawPayload(safePayload);
            rejected.setProcessingStatus("REJECTED");
            rejected.setErrorMessage("Cashfree x-webhook-signature / x-webhook-timestamp verification failed");
            paymentEventRepository.save(rejected);
            auditLogService.record("WEBHOOK_CASHFREE", "WEBHOOK_SIGNATURE_INVALID", "PAYMENT_EVENT",
                    payloadSha.substring(0, 16), clientIp, "Rejected spoofed/stale Cashfree webhook");
            throw new BadCredentialsException("Invalid or expired Cashfree webhook signature.");
        }

        try {
            JsonNode root = objectMapper.readTree(safePayload);
            String eventType = root.path("type").asString("unknown");
            JsonNode data = root.path("data");
            JsonNode orderNode = data.path("order");
            JsonNode paymentNode = data.path("payment");
            JsonNode refundNode = data.path("refund");

            String orderId = textOrNull(orderNode, "order_id");
            String cfOrderId = scalarTextOrNull(orderNode, "cf_order_id");
            BigDecimal orderAmount = decimalOrNull(orderNode, "order_amount");
            String orderCurrency = textOrNull(orderNode, "order_currency");

            String cfPaymentId = scalarTextOrNull(paymentNode, "cf_payment_id");
            String paymentStatus = textOrNull(paymentNode, "payment_status");
            BigDecimal paymentAmount = decimalOrNull(paymentNode, "payment_amount");
            String paymentCurrency = textOrNull(paymentNode, "payment_currency");
            String paymentGroup = textOrNull(paymentNode, "payment_group");
            String bankReference = textOrNull(paymentNode, "bank_reference");
            String paymentMessage = textOrNull(paymentNode, "payment_message");
            if (paymentMessage == null) {
                paymentMessage = textOrNull(paymentNode, "error_details", "error_description");
            }

            String refundId = scalarTextOrNull(refundNode, "cf_refund_id");
            if (refundId == null)
                refundId = scalarTextOrNull(refundNode, "refund_id");

            String providerEventId = cfPaymentId != null
                    ? "cf:" + eventType + ":" + cfPaymentId
                    : (refundId != null ? "cf:" + eventType + ":" + refundId
                            : "cf_hash_" + payloadSha.substring(0, 24));

            if (paymentEventRepository.existsByProviderEventId(providerEventId)) {
                return Map.of("status", "IGNORED_DUPLICATE", "providerEventId", providerEventId);
            }

            Payment payment = orderId != null
                    ? paymentRepository.findByProviderOrderIdForUpdate(orderId)
                            .orElseThrow(() -> new ResourceNotFoundException(
                                    "Matching payment order not found for Cashfree webhook: " + orderId))
                    : null;

            if (payment != null) {
                if (cfOrderId != null)
                    payment.setCfOrderId(cfOrderId);
                if (paymentGroup != null)
                    payment.setPaymentGroup(paymentGroup);
                if (bankReference != null)
                    payment.setBankReference(bankReference);
                CashfreePaymentGatewayService.CashfreePaymentMethodDetails methodDetails =
                        CashfreePaymentGatewayService.extractPaymentMethodDetails(paymentNode, paymentGroup);
                if (methodDetails != null) {
                    if (methodDetails.payerUpiId() != null)
                        payment.setPayerUpiId(methodDetails.payerUpiId());
                    if (methodDetails.paymentMethodType() != null)
                        payment.setPaymentMethodType(methodDetails.paymentMethodType());
                    if (methodDetails.upiChannel() != null)
                        payment.setUpiChannel(methodDetails.upiChannel());
                    if (methodDetails.gatewayPaymentTime() != null)
                        payment.setGatewayPaymentTime(methodDetails.gatewayPaymentTime());
                }
                paymentRepository.save(payment);
            }

            if ("REFUND_STATUS_WEBHOOK".equalsIgnoreCase(eventType)) {
                String refundStatus = textOrNull(refundNode, "refund_status");
                BigDecimal refundAmount = decimalOrNull(refundNode, "refund_amount");
                if ("SUCCESS".equalsIgnoreCase(refundStatus) && refundAmount != null) {
                    return processRefundEventInternal(
                            "CASHFREE",
                            providerEventId,
                            eventType,
                            refundId,
                            cfPaymentId != null ? cfPaymentId
                                    : (payment != null ? payment.getProviderPaymentId() : null),
                            refundAmount,
                            safePayload,
                            clientIp);
                }
            }

            if ("PAYMENT_SUCCESS_WEBHOOK".equalsIgnoreCase(eventType)) {
                if (payment == null) {
                    throw new ResourceNotFoundException("Order ID missing in Cashfree PAYMENT_SUCCESS_WEBHOOK.");
                }
                if (paymentStatus != null && !"SUCCESS".equalsIgnoreCase(paymentStatus)) {
                    throw new IllegalArgumentException(
                            "Unexpected payment_status in PAYMENT_SUCCESS_WEBHOOK: " + paymentStatus);
                }
                if (!amountsAndCurrencyMatch(payment, orderAmount, orderCurrency, paymentAmount, paymentCurrency)) {
                    recordTamperMismatch("CASHFREE", providerEventId, eventType, payment, safePayload,
                            "Webhook amount/currency mismatch detected (expected " + payment.getAmount() + " "
                                    + payment.getCurrency() + ")",
                            clientIp);
                    throw new IllegalArgumentException("Cashfree webhook payment amount or currency mismatch.");
                }
                payment.setGatewayRawStatus("PAID");
                paymentRepository.save(payment);
                confirmSuccessfulPaymentInternal("CASHFREE", providerEventId, orderId, null, cfPaymentId, safePayload,
                        true, "WEBHOOK", clientIp);
                return Map.of("status", "PROCESSED", "eventType", eventType, "providerEventId", providerEventId);
            }

            if ("PAYMENT_FAILED_WEBHOOK".equalsIgnoreCase(eventType)
                    || "PAYMENT_USER_DROPPED_WEBHOOK".equalsIgnoreCase(eventType)) {
                String targetStatus = "PAYMENT_USER_DROPPED_WEBHOOK".equalsIgnoreCase(eventType) ? "USER_DROPPED"
                        : "FAILED";
                String reason = paymentMessage != null ? paymentMessage
                        : ("USER_DROPPED".equals(targetStatus) ? "Donor dropped or cancelled checkout session"
                                : "Payment failed at Cashfree gateway");
                markNonSuccessPaymentInternal("CASHFREE", targetStatus, providerEventId, eventType, orderId, null,
                        cfPaymentId, reason, safePayload, clientIp);
                return Map.of("status", "PROCESSED_" + targetStatus, "eventType", eventType, "providerEventId",
                        providerEventId);
            }

            PaymentEvent ignored = new PaymentEvent();
            ignored.setPayment(payment);
            ignored.setProvider("CASHFREE");
            ignored.setProviderEventId(providerEventId);
            ignored.setEventType(eventType);
            ignored.setSignatureVerified(true);
            ignored.setPayloadSha256(payloadSha);
            ignored.setRawPayload(safePayload);
            ignored.setProcessingStatus("IGNORED_EVENT_TYPE");
            ignored.setProcessedAt(Instant.now());
            paymentEventRepository.save(ignored);
            return Map.of("status", "IGNORED", "eventType", eventType);
        } catch (BadCredentialsException | ResourceNotFoundException | IllegalArgumentException e) {
            throw e;
        } catch (Exception ex) {
            throw new IllegalArgumentException("Malformed Cashfree webhook payload: " + ex.getMessage(), ex);
        }
    }

    @Transactional
    public Map<String, Object> processRazorpayWebhook(String rawPayload, String signatureHeader, String eventIdHeader,
            String clientIp) {
        PaymentGatewayProvider razorpayGateway = resolveGateway("RAZORPAY");
        boolean sigValid = razorpayGateway.verifyWebhookSignature(rawPayload, signatureHeader);
        String payloadSha = HmacCryptoUtil.sha256Hex(rawPayload != null ? rawPayload : "");
        String providerEventId = (eventIdHeader != null && !eventIdHeader.isBlank())
                ? eventIdHeader.trim()
                : "rzp_hash_" + payloadSha.substring(0, 24);

        if (!sigValid) {
            PaymentEvent rejected = new PaymentEvent();
            rejected.setProvider("RAZORPAY");
            rejected.setProviderEventId(
                    "REJECTED:" + providerEventId + ":" + UUID.randomUUID().toString().substring(0, 6));
            rejected.setEventType("INVALID_SIGNATURE");
            rejected.setSignatureVerified(false);
            rejected.setPayloadSha256(payloadSha);
            rejected.setRawPayload(rawPayload != null ? rawPayload : "");
            rejected.setProcessingStatus("REJECTED");
            rejected.setErrorMessage("HMAC-SHA256 webhook signature mismatch");
            paymentEventRepository.save(rejected);
            auditLogService.record("WEBHOOK_RAZORPAY", "WEBHOOK_SIGNATURE_INVALID", "PAYMENT_EVENT", providerEventId,
                    clientIp, "Rejected spoofed/invalid webhook");
            throw new BadCredentialsException("Invalid webhook signature.");
        }

        if (paymentEventRepository.existsByProviderEventId(providerEventId)) {
            return Map.of("status", "IGNORED_DUPLICATE", "providerEventId", providerEventId);
        }

        // Parse JSON fields safely using tools.jackson.databind
        try {
            tools.jackson.databind.ObjectMapper mapper = new tools.jackson.databind.ObjectMapper();
            tools.jackson.databind.JsonNode root = mapper.readTree(rawPayload);
            String eventType = root.path("event").asString("unknown");
            tools.jackson.databind.JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
            tools.jackson.databind.JsonNode qrEntity = root.path("payload").path("qr_code").path("entity");
            tools.jackson.databind.JsonNode refundEntity = root.path("payload").path("refund").path("entity");

            String orderId = textOrNull(paymentEntity, "order_id");
            String paymentId = textOrNull(paymentEntity, "id");
            String qrId = textOrNull(qrEntity, "id");
            if (qrId == null) {
                qrId = textOrNull(paymentEntity, "notes", "qr_code_id");
            }
            if ("refund.created".equals(eventType) || "refund.processed".equals(eventType)) {
                String refundId = textOrNull(refundEntity, "id");
                String refundPaymentId = textOrNull(refundEntity, "payment_id");
                long refundAmountPaise = refundEntity.path("amount").asLong(0L);
                return processRefundEventInternal(
                        "RAZORPAY",
                        providerEventId,
                        eventType,
                        refundId,
                        refundPaymentId != null ? refundPaymentId : paymentId,
                        BigDecimal.valueOf(refundAmountPaise).divide(BigDecimal.valueOf(100)),
                        rawPayload,
                        clientIp);
            }

            if ("payment.captured".equals(eventType) || "order.paid".equals(eventType)
                    || "qr_code.credited".equals(eventType)) {
                confirmSuccessfulPaymentInternal("RAZORPAY", providerEventId, orderId, qrId, paymentId, rawPayload,
                        true, "WEBHOOK", clientIp);
                return Map.of("status", "PROCESSED", "eventType", eventType, "providerEventId", providerEventId);
            }

            if ("payment.failed".equals(eventType)) {
                String reason = paymentEntity.path("error_description").asString("Payment failed at gateway");
                markNonSuccessPaymentInternal("RAZORPAY", "FAILED", providerEventId, "payment.failed", orderId, qrId,
                        paymentId, reason, rawPayload, clientIp);
                return Map.of("status", "PROCESSED_FAILURE", "eventType", eventType);
            }

            if ("qr_code.closed".equals(eventType)) {
                markExpiredQrInternal(providerEventId, qrId, rawPayload);
                return Map.of("status", "PROCESSED_EXPIRED", "eventType", eventType);
            }

            PaymentEvent ignored = new PaymentEvent();
            ignored.setProvider("RAZORPAY");
            ignored.setProviderEventId(providerEventId);
            ignored.setEventType(eventType);
            ignored.setSignatureVerified(true);
            ignored.setPayloadSha256(payloadSha);
            ignored.setRawPayload(rawPayload);
            ignored.setProcessingStatus("IGNORED_EVENT_TYPE");
            ignored.setProcessedAt(Instant.now());
            paymentEventRepository.save(ignored);
            return Map.of("status", "IGNORED", "eventType", eventType);
        } catch (BadCredentialsException | ResourceNotFoundException e) {
            throw e;
        } catch (Exception ex) {
            throw new IllegalArgumentException("Malformed webhook payload: " + ex.getMessage(), ex);
        }
    }

    private void confirmSuccessfulPaymentInternal(
            String provider,
            String providerEventId,
            String orderId,
            String qrId,
            String providerPaymentId,
            String rawPayload,
            boolean signatureVerified,
            String source,
            String actor) {

        if (!signatureVerified) {
            throw new BadCredentialsException("Unverified payment event cannot confirm a donation.");
        }
        if (paymentEventRepository.existsByProviderEventId(providerEventId)) {
            return;
        }

        Payment payment = locatePaymentForUpdate(orderId, qrId, providerPaymentId)
                .orElseThrow(
                        () -> new ResourceNotFoundException("Matching payment record not found for webhook event."));

        PaymentEvent event = new PaymentEvent();
        event.setPayment(payment);
        event.setProvider(provider);
        event.setProviderEventId(providerEventId);
        event.setEventType("PAYMENT_CONFIRMED");
        event.setSignatureVerified(true);
        event.setPayloadSha256(HmacCryptoUtil.sha256Hex(rawPayload));
        event.setRawPayload(rawPayload);
        event.setProcessingStatus("PROCESSED");
        event.setProcessedAt(Instant.now());
        paymentEventRepository.save(event);

        Donation donation = payment.getDonation();
        String prevStatus = payment.getStatus();

        // Idempotent guard: never generate duplicate receipts on repeated capture
        // events
        if ("SUCCESSFUL".equals(payment.getStatus())
                && receiptRepository.findByDonationId(donation.getId()).isPresent()) {
            return;
        }

        Instant confirmedNow = Instant.now();
        payment.setStatus("SUCCESSFUL");
        payment.setVerifiedSignaturePresent(true);
        payment.setVerifiedAt(confirmedNow);
        if (providerPaymentId != null && !providerPaymentId.isBlank()) {
            payment.setProviderPaymentId(providerPaymentId);
        }
        paymentRepository.save(payment);

        donation.setStatus("SUCCESSFUL");
        donation.setConfirmedAt(confirmedNow);
        donationRepository.save(donation);

        recordReconciliation(donation, payment, prevStatus, "SUCCESSFUL", source, actor,
                "Payment verified (" + source + "), providerPaymentId=" + payment.getProviderPaymentId());

        if (collectionFinancialService != null) {
            collectionFinancialService.recordVerifiedOnlineDonationToLedger(donation, actor);
        }

        // Promote linked General User -> Donor safely without creating a separate
        // account
        grantDonorRoleAndIssueReceiptAndNotify(donation, payment, actor);
    }

    private void grantDonorRoleAndIssueReceiptAndNotify(Donation donation, Payment payment, String actor) {
        PortalUser portalUser = donation.getPortalUser();
        if (portalUser != null && !portalUserRoleRepository.existsByPortalUserIdAndRoleName(portalUser.getId(),
                PortalRoleName.ROLE_DONOR)) {
            portalUserRoleRepository.save(new PortalUserRole(portalUser, PortalRoleName.ROLE_DONOR));
            auditLogService.record("portal:" + portalUser.getUserUuid(), "ROLE_DONOR_GRANTED", "PORTAL_USER_ROLE",
                    portalUser.getId().toString(), actor,
                    "Granted upon verified donation " + donation.getDonationReference());
        }

        String statutoryNote = paymentConfigurationService.getStatutoryReceiptNote();

        // Deterministic PDF Receipt Generation
        DonationReceipt receipt = receiptRepository.findByDonationId(donation.getId()).orElseGet(() -> {
            String rcptNum = "MECT-RCPT-" + Year.now().getValue() + "-"
                    + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
            String donorDisplay = donation.isAnonymous() ? "Anonymous Donor" : donation.getDonorName();
            byte[] pdfBytes = receiptPdfService.generateReceiptPdf(
                    rcptNum,
                    donation,
                    payment,
                    donorDisplay,
                    statutoryNote);

            DonationReceipt dr = new DonationReceipt();
            dr.setDonation(donation);
            dr.setReceiptNumber(rcptNum);
            dr.setDonorDisplayName(donorDisplay);
            dr.setProgrammeName(donation.getProgramme().getName());
            dr.setAmount(donation.getAmount());
            dr.setCurrency(donation.getCurrency());
            dr.setReceiptType("INSTITUTIONAL_PAYMENT_RECEIPT");
            dr.setStatutoryNote(statutoryNote);
            dr.setTemplateVersion("v1.1");
            dr.setPdfBytes(pdfBytes);
            dr.setPdfSha256(HmacCryptoUtil.sha256Hex(pdfBytes));
            return receiptRepository.save(dr);
        });

        // Enqueue Idempotent Outbox Notifications (Email with PDF + Optional Consented
        // WhatsApp)
        String amountText = "INR " + donation.getAmount().toPlainString();
        String portalDashboardUrl = outboxService.getPublicBaseUrl() + "/portal/dashboard";

        if (donation.getDonorEmail() != null) {
            EmailTemplateRenderer.RenderedEmail renderedEmail = "SBI_DIRECT".equals(payment.getProvider())
                    ? emailRenderer.renderDirectBankTransferVerifiedEmail(
                            donation.isAnonymous() ? "Supporter" : donation.getDonorName(),
                            amountText,
                            donation.getProgramme().getName(),
                            donation.getDonationReference(),
                            receipt.getReceiptNumber(),
                            portalDashboardUrl)
                    : emailRenderer.renderDonationConfirmedReceiptEmail(
                            donation.isAnonymous() ? "Supporter" : donation.getDonorName(),
                            amountText,
                            donation.getProgramme().getName(),
                            donation.getDonationReference(),
                            receipt.getReceiptNumber(),
                            portalDashboardUrl);

            outboxService.enqueueEmail(
                    "DONATION_CONFIRMED_EMAIL:" + donation.getId(),
                    "DONATION_CONFIRMED_RECEIPT",
                    portalUser != null ? portalUser.getId() : null,
                    donation.getId(),
                    donation.getDonorEmail(),
                    true,
                    renderedEmail,
                    receipt.getId(),
                    Map.of("receiptNumber", receipt.getReceiptNumber()));
        }

        if (portalUser != null) {
            outboxService.enqueueWhatsAppIfConsented(
                    "DONATION_CONFIRMED_WHATSAPP:" + donation.getId(),
                    "DONATION_CONFIRMED_WHATSAPP",
                    portalUser.getId(),
                    donation.getId(),
                    List.of(
                            donation.isAnonymous() ? "Supporter" : donation.getDonorName().split("\\s+")[0],
                            amountText,
                            receipt.getReceiptNumber(),
                            portalDashboardUrl));
        }

        // Enterprise WhatsApp Subsystem: Instant alert to administrators and verified
        // receipt to opted-in donors
        String paymentMode = payment != null && payment.getProvider() != null ? payment.getProvider() : "DIRECT";
        String paymentRef = payment != null && payment.getProviderPaymentId() != null
                ? payment.getProviderPaymentId()
                : (payment != null && payment.getBankReference() != null ? payment.getBankReference()
                        : donation.getDonationReference());
        whatsAppNotificationService.notifyAdminsOnDonation(donation, paymentMode, paymentRef);
        whatsAppNotificationService.notifyDonorOnDonation(donation, receipt);
    }

    private void markNonSuccessPaymentInternal(
            String provider,
            String targetStatus,
            String providerEventId,
            String eventType,
            String orderId,
            String qrId,
            String paymentId,
            String reason,
            String rawPayload,
            String actor) {
        Payment payment = locatePaymentForUpdate(orderId, qrId, paymentId).orElse(null);
        PaymentEvent event = new PaymentEvent();
        event.setPayment(payment);
        event.setProvider(provider);
        event.setProviderEventId(providerEventId);
        event.setEventType(eventType);
        event.setSignatureVerified(true);
        event.setPayloadSha256(HmacCryptoUtil.sha256Hex(rawPayload));
        event.setRawPayload(rawPayload);
        event.setProcessingStatus("PROCESSED");
        event.setProcessedAt(Instant.now());
        paymentEventRepository.save(event);

        // Strict non-downgrade invariant: settled payments cannot be overwritten by
        // late failure/drop webhooks
        if (payment == null || "SUCCESSFUL".equals(payment.getStatus()) || "REFUNDED".equals(payment.getStatus())) {
            return;
        }
        String prev = payment.getStatus();
        payment.setStatus(targetStatus);
        payment.setFailureReason(reason);
        if (paymentId != null && !paymentId.isBlank())
            payment.setProviderPaymentId(paymentId);
        paymentRepository.save(payment);

        Donation donation = payment.getDonation();
        donation.setStatus(targetStatus);
        donationRepository.save(donation);

        recordReconciliation(donation, payment, prev, targetStatus, "WEBHOOK", actor, reason);

        if ("FAILED".equals(targetStatus) && donation.getDonorEmail() != null) {
            outboxService.enqueueEmail(
                    "DONATION_FAILED_EMAIL:" + donation.getId(),
                    "DONATION_FAILED",
                    donation.getPortalUser() != null ? donation.getPortalUser().getId() : null,
                    donation.getId(),
                    donation.getDonorEmail(),
                    true,
                    emailRenderer.renderDonationFailedEmail(
                            donation.isAnonymous() ? "Supporter" : donation.getDonorName(),
                            "INR " + donation.getAmount().toPlainString(),
                            donation.getProgramme().getName(),
                            donation.getDonationReference(),
                            reason),
                    null,
                    Map.of());
        }
    }

    private void markExpiredQrInternal(String providerEventId, String qrId, String rawPayload) {
        Payment payment = qrId != null ? paymentRepository.findByProviderQrId(qrId).orElse(null) : null;
        PaymentEvent event = new PaymentEvent();
        event.setPayment(payment);
        event.setProvider(payment != null ? payment.getProvider() : "RAZORPAY");
        event.setProviderEventId(providerEventId);
        event.setEventType("qr_code.closed");
        event.setSignatureVerified(true);
        event.setPayloadSha256(HmacCryptoUtil.sha256Hex(rawPayload));
        event.setRawPayload(rawPayload);
        event.setProcessingStatus("PROCESSED");
        event.setProcessedAt(Instant.now());
        paymentEventRepository.save(event);

        if (payment != null && "PENDING".equals(payment.getStatus())) {
            payment.setStatus("EXPIRED");
            paymentRepository.save(payment);
            Donation d = payment.getDonation();
            d.setStatus("EXPIRED");
            donationRepository.save(d);
            recordReconciliation(d, payment, "PENDING", "EXPIRED", "WEBHOOK", payment.getProvider(),
                    "Dynamic QR expired/closed before payment");
        }
    }

    private Map<String, Object> processRefundEventInternal(String provider, String providerEventId, String eventType,
            String refundId, String providerPaymentId, BigDecimal refundedAmount, String rawPayload, String actor) {
        if (refundId != null && paymentEventRepository.existsByProviderEventId("REFUND_REF:" + refundId)) {
            return Map.of("status", "IGNORED_DUPLICATE_REFUND", "refundId", refundId);
        }
        Payment payment = providerPaymentId != null
                ? paymentRepository.findByProviderPaymentId(providerPaymentId)
                        .orElseThrow(() -> new ResourceNotFoundException("Payment not found for refund"))
                : null;
        if (payment == null) {
            throw new ResourceNotFoundException("Payment reference missing in refund webhook.");
        }

        PaymentEvent event = new PaymentEvent();
        event.setPayment(payment);
        event.setProvider(provider);
        event.setProviderEventId(providerEventId);
        event.setEventType(eventType);
        event.setSignatureVerified(true);
        event.setPayloadSha256(HmacCryptoUtil.sha256Hex(rawPayload));
        event.setRawPayload(rawPayload);
        event.setProcessingStatus("PROCESSED");
        event.setProcessedAt(Instant.now());
        paymentEventRepository.save(event);

        if (refundId != null) {
            PaymentEvent dedupMarker = new PaymentEvent();
            dedupMarker.setPayment(payment);
            dedupMarker.setProvider(provider);
            dedupMarker.setProviderEventId("REFUND_REF:" + refundId);
            dedupMarker.setEventType(eventType);
            dedupMarker.setSignatureVerified(true);
            dedupMarker.setPayloadSha256(HmacCryptoUtil.sha256Hex(rawPayload));
            dedupMarker.setRawPayload("{}");
            dedupMarker.setProcessingStatus("PROCESSED");
            dedupMarker.setProcessedAt(Instant.now());
            paymentEventRepository.save(dedupMarker);
        }

        String prevStatus = payment.getStatus();
        if (refundedAmount == null || refundedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Refund amount must be greater than zero.");
        }
        if (!"SUCCESSFUL".equals(prevStatus) && !"PARTIALLY_REFUNDED".equals(prevStatus)) {
            throw new IllegalStateException("Cannot process refund for uncaptured payment status: " + prevStatus);
        }
        BigDecimal totalRefunded = payment.getRefundedAmount().add(refundedAmount);
        if (totalRefunded.compareTo(payment.getAmount()) > 0) {
            throw new IllegalStateException("Total refund amount exceeds captured payment amount.");
        }
        String targetStatus = totalRefunded.compareTo(payment.getAmount()) >= 0 ? "REFUNDED" : "PARTIALLY_REFUNDED";
        payment.setRefundedAmount(totalRefunded);
        payment.setStatus(targetStatus);
        paymentRepository.save(payment);

        Donation donation = payment.getDonation();
        donation.setStatus(targetStatus);
        donationRepository.save(donation);

        if (collectionFinancialService != null) {
            collectionFinancialService.recordRefundToLedger(
                    donation,
                    refundedAmount,
                    refundId != null ? refundId : providerEventId,
                    actor);
        }

        recordReconciliation(donation, payment, prevStatus, targetStatus, "WEBHOOK", actor,
                "Refund recorded: INR " + refundedAmount.toPlainString());

        if (donation.getDonorEmail() != null) {
            outboxService.enqueueEmail(
                    "DONATION_REFUND:" + providerEventId,
                    "DONATION_REFUNDED",
                    donation.getPortalUser() != null ? donation.getPortalUser().getId() : null,
                    donation.getId(),
                    donation.getDonorEmail(),
                    true,
                    emailRenderer.renderRefundEmail(
                            donation.isAnonymous() ? "Supporter" : donation.getDonorName(),
                            "INR " + refundedAmount.toPlainString(),
                            donation.getDonationReference()),
                    null,
                    Map.of());
        }

        // Enterprise WhatsApp Subsystem: Instant refund alert to administrators
        whatsAppNotificationService.notifyAdminsOnRefund(
                donation,
                refundId != null ? refundId : providerEventId,
                refundedAmount);

        return Map.of("status", "PROCESSED_REFUND", "donationStatus", targetStatus);
    }

    @Scheduled(fixedDelay = 120000)
    @Transactional
    public void expireStalePendingQrPayments() {
        if (!schedulingEnabled)
            return;

        // First reconcile pending Cashfree orders older than 90 seconds via
        // server-to-server API
        if (cashfreeGatewayService.isConfigured()) {
            Instant pendingCutoff = Instant.now().minus(90, ChronoUnit.SECONDS);
            List<Payment> pendingCashfree = paymentRepository.findByProviderAndStatusInAndCreatedAtBefore(
                    "CASHFREE", List.of("CREATED", "PENDING"), pendingCutoff);
            for (Payment p : pendingCashfree) {
                try {
                    verifyCashfreeOrderStatus(p.getProviderOrderId(), true, "SCHEDULED_RECONCILE", "SYSTEM");
                } catch (Exception ex) {
                    log.debug("Scheduled Cashfree reconciliation deferred for orderId={}: {}", p.getProviderOrderId(),
                            ex.getMessage());
                }
            }
        }

        List<Payment> stale = paymentRepository.findByStatusInAndExpiresAtBefore(List.of("CREATED", "PENDING"),
                Instant.now());
        for (Payment p : stale) {
            String prev = p.getStatus();
            p.setStatus("EXPIRED");
            paymentRepository.save(p);
            Donation d = p.getDonation();
            if ("PENDING".equals(d.getStatus()) || "CREATED".equals(d.getStatus())) {
                d.setStatus("EXPIRED");
                donationRepository.save(d);
            }
            recordReconciliation(d, p, prev, "EXPIRED", "EXPIRY_JOB", "SYSTEM", "Payment checkout window expired");
        }
    }

    @Transactional(readOnly = true)
    public DonationReceipt getReceiptForPortalUser(String receiptNumber, Long portalUserId) {
        DonationReceipt receipt = receiptRepository.findByReceiptNumber(receiptNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Receipt not found: " + receiptNumber));
        Donation donation = receipt.getDonation();
        if (donation.getPortalUser() == null || !donation.getPortalUser().getId().equals(portalUserId)) {
            throw new AccessDeniedException("You are not authorised to download this donation receipt.");
        }
        return receipt;
    }

    @Transactional(readOnly = true)
    public DonationReceipt getReceiptForAdmin(String receiptNumber) {
        return receiptRepository.findByReceiptNumber(receiptNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Receipt not found: " + receiptNumber));
    }

    private Optional<Payment> locatePaymentForUpdate(String orderId, String qrId, String paymentId) {
        if (orderId != null && !orderId.isBlank()) {
            Optional<Payment> byOrder = paymentRepository.findByProviderOrderIdForUpdate(orderId);
            if (byOrder.isPresent())
                return byOrder;
        }
        if (qrId != null && !qrId.isBlank()) {
            Optional<Payment> byQr = paymentRepository.findByProviderQrId(qrId);
            if (byQr.isPresent())
                return byQr;
        }
        if (paymentId != null && !paymentId.isBlank()) {
            return paymentRepository.findByProviderPaymentId(paymentId);
        }
        return Optional.empty();
    }

    private boolean amountsAndCurrencyMatch(
            Payment payment,
            BigDecimal orderAmount,
            String orderCurrency,
            BigDecimal paymentAmount,
            String paymentCurrency) {
        if (payment == null || payment.getAmount() == null)
            return false;
        BigDecimal expected = payment.getAmount().setScale(2, RoundingMode.HALF_UP);
        String expectedCurrency = payment.getCurrency();
        if (orderAmount != null && orderAmount.setScale(2, RoundingMode.HALF_UP).compareTo(expected) != 0) {
            return false;
        }
        if (paymentAmount == null || paymentAmount.setScale(2, RoundingMode.HALF_UP).compareTo(expected) != 0) {
            return false;
        }
        if (orderCurrency != null && !expectedCurrency.equalsIgnoreCase(orderCurrency)) {
            return false;
        }
        return paymentCurrency == null || expectedCurrency.equalsIgnoreCase(paymentCurrency);
    }

    private void recordTamperMismatch(
            String provider,
            String providerEventId,
            String eventType,
            Payment payment,
            String rawPayload,
            String reason,
            String actor) {
        PaymentEvent ev = new PaymentEvent();
        ev.setPayment(payment);
        ev.setProvider(provider);
        ev.setProviderEventId("MISMATCH:" + providerEventId);
        ev.setEventType(eventType);
        ev.setSignatureVerified(true);
        ev.setPayloadSha256(HmacCryptoUtil.sha256Hex(rawPayload));
        ev.setRawPayload(rawPayload);
        ev.setProcessingStatus("REJECTED_AMOUNT_MISMATCH");
        ev.setErrorMessage(reason);
        ev.setProcessedAt(Instant.now());
        paymentEventRepository.save(ev);
        if (payment != null) {
            recordReconciliation(payment.getDonation(), payment, payment.getStatus(), payment.getStatus(),
                    "WEBHOOK_SECURITY", actor, reason);
        }
        auditLogService.record("WEBHOOK_" + provider, "PAYMENT_AMOUNT_MISMATCH", "PAYMENT_EVENT", providerEventId,
                actor, reason);
    }

    private String scalarTextOrNull(JsonNode node, String field) {
        if (node == null || node.isMissingNode() || !node.has(field) || node.get(field).isNull())
            return null;
        JsonNode val = node.get(field);
        String s = val.isString() ? val.asString() : val.toString();
        return s != null && !s.isBlank() ? s : null;
    }

    private BigDecimal decimalOrNull(JsonNode node, String field) {
        if (node == null || !node.isMissingNode() && node.has(field) && !node.get(field).isNull()) {
            try {
                JsonNode val = node.get(field);
                return val.isNumber() ? val.decimalValue() : new BigDecimal(val.asString());
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    @Transactional
    public Map<String, Object> submitManualSbiUtrClaim(Long optionalPortalUserId, SubmitManualSbiUtrRequest req,
            String clientIp) {
        PaymentConfiguration paymentConfig = paymentConfigurationService.getOrCreateConfig();
        if (!paymentConfig.isSbiQrEnabled()) {
            throw new IllegalArgumentException("Manual SBI bank/UPI transfer claims are currently disabled.");
        }
        paymentConfigurationService.validateDonationAmount(req.amount());

        DonationProgramme programme = resolveActiveProgramme(req.programmeCode());
        if (programme.isGeneralFund() && !paymentConfig.isGeneralFundEnabled()) {
            throw new IllegalArgumentException(
                    "General Fund contributions are currently disabled by MECT administration.");
        }

        if (req.transferDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Transfer date cannot be in the future.");
        }

        String utrNormalized = req.utrReference().trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        if (utrNormalized.length() < 8 || utrNormalized.length() > 40) {
            throw new IllegalArgumentException("UTR / bank reference must contain 8 to 40 alphanumeric characters.");
        }

        Optional<ManualBankTransferClaim> existingUtr = manualClaimRepository.findByUtrNormalized(utrNormalized);
        if (existingUtr.isPresent()) {
            auditLogService.record(
                    optionalPortalUserId != null ? "portal:" + optionalPortalUserId : "PUBLIC_CHECKOUT",
                    "MANUAL_SBI_UTR_DUPLICATE",
                    "MANUAL_BANK_TRANSFER_CLAIM",
                    utrNormalized,
                    clientIp,
                    "Duplicate UTR rejected; existing claim=" + existingUtr.get().getClaimReference());
            throw new DuplicateResourceException(
                    "This UTR / bank reference (" + utrNormalized + ") has already been submitted under claim "
                            + existingUtr.get().getClaimReference()
                            + ". Please contact MECT support if you need assistance.");
        }

        PortalUser portalUser = optionalPortalUserId != null
                ? portalUserRepository.findById(optionalPortalUserId).orElse(null)
                : null;

        Donation donation = null;
        if (req.existingDonationReference() != null && !req.existingDonationReference().isBlank()) {
            donation = donationRepository.findByDonationReference(req.existingDonationReference().trim()).orElse(null);
            if (donation != null) {
                verifyClaimOwnership(donation, optionalPortalUserId, req);
                if ("SUCCESSFUL".equals(donation.getStatus())) {
                    throw new IllegalArgumentException(
                            "Donation " + donation.getDonationReference() + " is already verified and settled.");
                }
            }
        }

        if (donation == null) {
            donation = new Donation();
            donation.setDonationReference("MECT-DON-" + Year.now().getValue() + "-"
                    + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT));
            donation.setPortalUser(portalUser);
            donation.setProgramme(programme);
            donation.setAmount(req.amount().setScale(2, RoundingMode.HALF_UP));
            donation.setCurrency("INR");
            donation.setFrequency("ONE_TIME");
            donation.setDonorName(req.donorName().trim());
            donation.setDonorEmail(req.donorEmail() != null && !req.donorEmail().isBlank()
                    ? req.donorEmail().trim().toLowerCase(Locale.ROOT)
                    : (portalUser != null ? portalUser.getPrimaryEmail() : null));
            donation.setDonorPhone(req.donorPhone() != null && !req.donorPhone().isBlank()
                    ? req.donorPhone().trim()
                    : (portalUser != null ? portalUser.getPrimaryPhone() : null));
            donation.setDonorAddress(
                    req.donorAddress() != null && !req.donorAddress().isBlank() ? req.donorAddress().trim() : null);
            donation.setDonorPan(
                    req.donorPan() != null && !req.donorPan().isBlank() ? req.donorPan().trim().toUpperCase(Locale.ROOT)
                            : null);
            donation.setDedicationMessage(req.dedicationMessage() != null && !req.dedicationMessage().isBlank()
                    ? req.dedicationMessage().trim()
                    : null);
            donation.setAnonymous(req.anonymous());
            donation.setCommunicationConsent(req.communicationConsent() == null || req.communicationConsent());
            boolean waConsent = (req.whatsappConsent() != null && req.whatsappConsent())
                    || (req.communicationConsent() != null && req.communicationConsent());
            donation.setWhatsappConsent(waConsent);
            if (waConsent && donation.getDonorPhone() != null && !donation.getDonorPhone().isBlank()) {
                donorMessagingPreferenceService.saveOrUpdateConsent(
                        donation.getDonorPhone(),
                        donation.getDonorEmail(),
                        portalUser != null ? portalUser.getId() : null,
                        true,
                        false,
                        clientIp,
                        "MANUAL_CLAIM");
            }
        } else if (donation.getPortalUser() == null && portalUser != null) {
            donation.setPortalUser(portalUser);
        }

        if ((req.staffQrToken() != null && !req.staffQrToken().isBlank())
                || (req.collectionProjectCode() != null && !req.collectionProjectCode().isBlank())) {
            applyStaffAndProjectAttribution(donation, req.staffQrToken(), req.collectionProjectCode());
        }

        String prevStatus = donation.getStatus() != null ? donation.getStatus() : "PENDING_TRANSFER";
        donation.setPaymentMethod("SBI_DIRECT");
        donation.setStatus("PENDING_VERIFICATION");
        donation = donationRepository.save(donation);

        ManualBankTransferClaim claim = new ManualBankTransferClaim();
        claim.setClaimReference("MECT-UTR-" + Year.now().getValue() + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT));
        claim.setDonation(donation);
        claim.setUtrNumber(req.utrReference().trim());
        claim.setUtrNormalized(utrNormalized);
        claim.setClaimedAmount(req.amount().setScale(2, RoundingMode.HALF_UP));
        claim.setTransferDate(req.transferDate());
        claim.setRemitterName(
                req.paymentModeNote() != null && !req.paymentModeNote().isBlank() ? req.paymentModeNote().trim()
                        : donation.getDonorName());
        claim.setProofReference(
                req.proofSummary() != null && !req.proofSummary().isBlank() ? req.proofSummary().trim() : null);
        claim.setStatus("UTR_SUBMITTED");
        try {
            claim = manualClaimRepository.saveAndFlush(claim);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new org.mahavirtrust.backend.exception.DuplicateResourceException(
                    "A claim for UTR reference " + utrNormalized + " has already been submitted.");
        }

        Payment payment = new Payment();
        payment.setDonation(donation);
        payment.setProvider("SBI_DIRECT");
        payment.setProviderOrderId(claim.getClaimReference());
        payment.setProviderPaymentId(claim.getUtrNormalized());
        payment.setBankReference(claim.getUtrNormalized());
        payment.setPaymentGroup("SBI_DIRECT_TRANSFER");
        payment.setGatewayRawStatus("UTR_SUBMITTED");
        payment.setAmount(donation.getAmount());
        payment.setCurrency(donation.getCurrency());
        payment.setStatus("PENDING_VERIFICATION");
        payment = paymentRepository.save(payment);

        recordReconciliation(donation, payment, prevStatus, "PENDING_VERIFICATION", "SBI_UTR_SUBMISSION",
                portalUser != null ? "portal:" + portalUser.getUserUuid() : "PUBLIC_CHECKOUT",
                "Submitted UTR " + utrNormalized + " (" + claim.getClaimReference() + ") for verification");

        if (donation.getDonorEmail() != null) {
            String maskedUtr = utrNormalized.length() > 4
                    ? "••••" + utrNormalized.substring(utrNormalized.length() - 4)
                    : utrNormalized;
            outboxService.enqueueEmail(
                    "SBI_CLAIM_SUBMITTED:" + claim.getId(),
                    "DIRECT_TRANSFER_SUBMITTED",
                    portalUser != null ? portalUser.getId() : null,
                    donation.getId(),
                    donation.getDonorEmail(),
                    true,
                    emailRenderer.renderDirectBankTransferSubmittedEmail(
                            donation.isAnonymous() ? "Supporter" : donation.getDonorName(),
                            "INR " + donation.getAmount().toPlainString(),
                            programme.getName(),
                            donation.getDonationReference(),
                            maskedUtr),
                    null,
                    Map.of("claimReference", claim.getClaimReference(), "utr", utrNormalized));
        }

        // Enterprise WhatsApp Subsystem: Instant alert to administrators and pending
        // status template to opted-in donor
        whatsAppNotificationService.notifyAdminsOnClaim(donation, utrNormalized);
        whatsAppNotificationService.notifyDonorOnClaimSubmitted(donation, utrNormalized);

        auditLogService.record(
                portalUser != null ? "portal:" + portalUser.getUserUuid() : "PUBLIC_CHECKOUT",
                "MANUAL_SBI_UTR_SUBMITTED",
                "MANUAL_BANK_TRANSFER_CLAIM",
                claim.getClaimReference(),
                clientIp,
                "Donation=" + donation.getDonationReference() + ", UTR=" + utrNormalized + ", Amount="
                        + claim.getClaimedAmount());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("claimReference", claim.getClaimReference());
        res.put("donationReference", donation.getDonationReference());
        res.put("claimStatus", claim.getStatus());
        res.put("donationStatus", donation.getStatus());
        res.put("utrNormalized", claim.getUtrNormalized());
        res.put("claimedAmount", claim.getClaimedAmount());
        res.put("transferDate", claim.getTransferDate());
        res.put("programmeName", programme.getName());
        res.put("receiptIssued", false);
        res.put("message",
                "Your SBI transfer reference has been submitted for verification. Your final institutional receipt will be issued once MECT Finance reconciles the credit.");
        return res;
    }

    @Transactional
    public Map<String, Object> reviewManualSbiClaim(
            String claimReference,
            ReviewManualSbiClaimRequest req,
            String actor,
            String clientIp) {
        ManualBankTransferClaim claim = manualClaimRepository.findByClaimReference(claimReference)
                .orElseThrow(() -> new ResourceNotFoundException("Manual SBI claim not found: " + claimReference));

        if ("VERIFIED".equals(claim.getStatus())) {
            throw new IllegalArgumentException("Claim " + claimReference + " is already verified.");
        }

        Donation donation = claim.getDonation();
        String prevClaimStatus = claim.getStatus();
        String prevDonationStatus = donation.getStatus();
        String decision = req.decision().trim().toUpperCase(Locale.ROOT);

        claim.setStatus(decision);
        claim.setBankStatementRef(req.bankStatementReference() != null && !req.bankStatementReference().isBlank()
                ? req.bankStatementReference().trim()
                : claim.getBankStatementRef());
        claim.setVerificationNotes(req.verificationNotes() != null && !req.verificationNotes().isBlank()
                ? req.verificationNotes().trim()
                : claim.getVerificationNotes());
        claim.setReviewedBy(actor);
        claim.setReviewedAt(Instant.now());

        if ("VERIFIED".equals(decision)) {
            if (claim.getClaimedAmount().compareTo(donation.getAmount()) != 0) {
                donation.setAmount(claim.getClaimedAmount());
            }
            manualClaimRepository.save(claim);

            Payment payment = paymentRepository.findTopByDonationIdOrderByCreatedAtDesc(donation.getId())
                    .filter(p -> "SBI_DIRECT".equals(p.getProvider()))
                    .orElseGet(Payment::new);
            payment.setDonation(donation);
            payment.setProvider("SBI_DIRECT");
            payment.setProviderOrderId(claim.getClaimReference());
            payment.setProviderPaymentId(claim.getUtrNormalized());
            payment.setBankReference(claim.getUtrNormalized());
            payment.setPaymentGroup("SBI_DIRECT_TRANSFER");
            payment.setGatewayRawStatus("VERIFIED");
            payment.setAmount(donation.getAmount());
            payment.setCurrency(donation.getCurrency());
            payment.setStatus("SUCCESSFUL");
            payment.setVerifiedAt(Instant.now());
            payment = paymentRepository.save(payment);

            donation.setStatus("SUCCESSFUL");
            donation.setPaymentMethod("SBI_DIRECT");
            if (donation.getConfirmedAt() == null) {
                donation.setConfirmedAt(Instant.now());
            }
            donationRepository.save(donation);

            recordReconciliation(donation, payment, prevDonationStatus, "SUCCESSFUL", "ADMIN_SBI_VERIFICATION", actor,
                    "Verified SBI UTR " + claim.getUtrNormalized()
                            + (claim.getBankStatementRef() != null ? " / BankRef=" + claim.getBankStatementRef() : ""));

            grantDonorRoleAndIssueReceiptAndNotify(donation, payment, actor);
            if (collectionFinancialService != null) {
                collectionFinancialService.recordVerifiedOnlineDonationToLedger(donation, actor);
            }
            DonationReceipt verifiedReceipt = receiptRepository.findByDonationId(donation.getId()).orElse(null);
            whatsAppNotificationService.notifyDonorOnClaimVerified(donation, verifiedReceipt);
        } else {
            manualClaimRepository.save(claim);
            String targetDonationStatus = "REJECTED".equals(decision) ? "FAILED" : "PENDING_VERIFICATION";
            donation.setStatus(targetDonationStatus);
            donationRepository.save(donation);

            if ("REJECTED".equals(decision)) {
                whatsAppNotificationService.notifyDonorOnClaimRejected(donation, req.verificationNotes());
            }

            Payment payment = paymentRepository.findTopByDonationIdOrderByCreatedAtDesc(donation.getId()).orElse(null);
            if (payment != null) {
                payment.setStatus(targetDonationStatus);
                payment.setGatewayRawStatus(decision);
                paymentRepository.save(payment);
                recordReconciliation(donation, payment, prevDonationStatus, targetDonationStatus, "ADMIN_SBI_REVIEW",
                        actor,
                        "Claim " + prevClaimStatus + " -> " + decision
                                + (req.verificationNotes() != null ? ": " + req.verificationNotes() : ""));
            }
        }

        auditLogService.record(actor, "MANUAL_SBI_CLAIM_" + decision, "MANUAL_BANK_TRANSFER_CLAIM",
                claimReference, clientIp,
                "UTR=" + claim.getUtrNormalized() + ", Donation=" + donation.getDonationReference());

        return mapManualClaim(claim);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listManualSbiClaims(String statusFilter) {
        var pageReq = PageRequest.of(0, 200);
        List<ManualBankTransferClaim> claims = (statusFilter == null || statusFilter.isBlank()
                || "ALL".equalsIgnoreCase(statusFilter))
                        ? manualClaimRepository.findAllByOrderByCreatedAtDesc(pageReq).getContent()
                        : manualClaimRepository
                                .findByStatusOrderByCreatedAtDesc(statusFilter.trim().toUpperCase(Locale.ROOT), pageReq)
                                .getContent();
        return claims.stream().map(this::mapManualClaim).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAdminDonationSummary() {
        List<Donation> all = donationRepository.findAll();
        BigDecimal totalVerified = BigDecimal.ZERO;
        BigDecimal cashfreeVerified = BigDecimal.ZERO;
        BigDecimal sbiVerified = BigDecimal.ZERO;
        long verifiedCount = 0;
        long pendingGatewayCount = 0;
        long pendingVerificationCount = 0;
        long failedOrExpiredCount = 0;

        for (Donation d : all) {
            if ("SUCCESSFUL".equals(d.getStatus())) {
                verifiedCount++;
                totalVerified = totalVerified.add(d.getAmount());
                if ("SBI_DIRECT".equalsIgnoreCase(d.getPaymentMethod())) {
                    sbiVerified = sbiVerified.add(d.getAmount());
                } else {
                    cashfreeVerified = cashfreeVerified.add(d.getAmount());
                }
            } else if ("PENDING_VERIFICATION".equals(d.getStatus())) {
                pendingVerificationCount++;
            } else if ("PENDING".equals(d.getStatus()) || "CREATED".equals(d.getStatus())) {
                pendingGatewayCount++;
            } else if ("FAILED".equals(d.getStatus()) || "EXPIRED".equals(d.getStatus())) {
                failedOrExpiredCount++;
            }
        }

        Instant thirtyDaysAgo = Instant.now().minus(30, ChronoUnit.DAYS);
        BigDecimal last30DaysAmount = donationRepository.sumSuccessfulAmountSince(thirtyDaysAgo);
        long utrSubmittedQueue = manualClaimRepository.countByStatus("UTR_SUBMITTED")
                + manualClaimRepository.countByStatus("UNDER_REVIEW")
                + manualClaimRepository.countByStatus("NEEDS_REVIEW");

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalVerifiedAmount", totalVerified);
        summary.put("last30DaysVerifiedAmount", last30DaysAmount);
        summary.put("cashfreeVerifiedAmount", cashfreeVerified);
        summary.put("sbiVerifiedAmount", sbiVerified);
        summary.put("verifiedDonationCount", verifiedCount);
        summary.put("pendingVerificationCount", pendingVerificationCount);
        summary.put("utrReviewQueueCount", utrSubmittedQueue);
        summary.put("pendingGatewayCount", pendingGatewayCount);
        summary.put("failedOrExpiredCount", failedOrExpiredCount);
        summary.put("activeProgrammeCount", programmeRepository.findByActiveTrueOrderByDisplayOrderAsc().size());
        return summary;
    }

    private Map<String, Object> mapManualClaim(ManualBankTransferClaim c) {
        Donation d = c.getDonation();
        DonationReceipt receipt = receiptRepository.findByDonationId(d.getId()).orElse(null);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("claimReference", c.getClaimReference());
        m.put("donationReference", d.getDonationReference());
        m.put("programmeName", d.getProgramme().getName());
        m.put("donorName", d.getDonorName());
        m.put("donorEmail", d.getDonorEmail());
        m.put("donorPhone", d.getDonorPhone());
        m.put("utrReference", c.getUtrNumber());
        m.put("utrNormalized", c.getUtrNormalized());
        m.put("claimedAmount", c.getClaimedAmount());
        m.put("transferDate", c.getTransferDate());
        m.put("paymentModeNote", c.getRemitterName());
        m.put("proofSummary", c.getProofReference());
        m.put("status", c.getStatus());
        m.put("donationStatus", d.getStatus());
        m.put("bankStatementReference", c.getBankStatementRef());
        m.put("verificationNotes", c.getVerificationNotes());
        m.put("reviewedBy", c.getReviewedBy());
        m.put("reviewedAt", c.getReviewedAt());
        m.put("receiptNumber", receipt != null ? receipt.getReceiptNumber() : null);
        m.put("createdAt", c.getCreatedAt());
        return m;
    }

    private void recordReconciliation(Donation d, Payment p, String prev, String next, String source, String actor,
            String note) {
        PaymentReconciliationLog log = new PaymentReconciliationLog();
        log.setDonation(d);
        log.setPayment(p);
        log.setPreviousStatus(prev);
        log.setNewStatus(next);
        log.setSource(source);
        log.setActor(actor);
        log.setNote(note);
        reconciliationLogRepository.save(log);
    }

    private Map<String, Object> mapProgramme(DonationProgramme p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("code", p.getCode());
        m.put("name", p.getName());
        m.put("tagline", p.getTagline());
        m.put("description", p.getDescription());
        m.put("generalFund", p.isGeneralFund());
        m.put("active", p.isActive());
        m.put("displayOrder", p.getDisplayOrder());
        return m;
    }

    private String textOrNull(tools.jackson.databind.JsonNode node, String field) {
        if (node == null || node.isMissingNode() || !node.has(field))
            return null;
        String val = node.get(field).asString(null);
        return (val != null && !val.isBlank()) ? val : null;
    }

    private void applyStaffAndProjectAttribution(Donation donation, String staffQrToken, String collectionProjectCode) {
        if (staffQrToken != null && !staffQrToken.isBlank() && staffAndProjectService != null) {
            StaffQrIdentity qr = staffAndProjectService.validateActiveQrToken(staffQrToken);
            donation.setStaffQr(qr);
            donation.setStaff(qr.getStaff());
        }
        if (collectionProjectCode != null && !collectionProjectCode.isBlank() && collectionProjectRepository != null) {
            CollectionProject cp = collectionProjectRepository.findByProjectCode(collectionProjectCode.trim())
                    .orElseThrow(() -> new IllegalArgumentException("Collection project not found: " + collectionProjectCode));
            if (!"ACTIVE".equals(cp.getStatus())) {
                throw new IllegalArgumentException("Donations are not permitted for non-active project: " + cp.getStatus());
            }
            if (!cp.isPublicVisible()) {
                throw new IllegalArgumentException("Project is not open for public donations.");
            }
            if (donation.getStaff() != null && staffAndProjectService != null) {
                staffAndProjectService.validateStaffAssignedToProject(donation.getStaff(), cp);
            }
            if (cp.getProgramme() != null) {
                donation.setProgramme(cp.getProgramme());
            }
            donation.setCollectionProject(cp);
        } else if (donation.getStaff() != null && staffAndProjectService != null) {
            List<CollectionProject> eligible = staffAndProjectService.getEligiblePublicProjectsForStaff(donation.getStaff().getId());
            if (eligible.isEmpty()) {
                throw new IllegalArgumentException("No active public projects are assigned to staff " + donation.getStaff().getStaffCode());
            }
            if (eligible.size() == 1) {
                CollectionProject only = eligible.get(0);
                if (only.getProgramme() != null) {
                    donation.setProgramme(only.getProgramme());
                }
                donation.setCollectionProject(only);
            } else {
                throw new IllegalArgumentException("Please select an assigned project for this staff QR donation.");
            }
        }
    }

    private void verifyClaimOwnership(Donation donation, Long optionalPortalUserId, SubmitManualSbiUtrRequest req) {
        if (donation.getPortalUser() != null) {
            if (optionalPortalUserId == null || !donation.getPortalUser().getId().equals(optionalPortalUserId)) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "You are not authorized to submit a claim for this donation.");
            }
            return;
        }
        String storedEmail = donation.getDonorEmail() != null ? donation.getDonorEmail().trim() : "";
        String storedPhone = donation.getDonorPhone() != null ? donation.getDonorPhone().replaceAll("[^0-9]", "") : "";
        String reqEmail = req.donorEmail() != null ? req.donorEmail().trim() : "";
        String reqPhone = req.donorPhone() != null ? req.donorPhone().replaceAll("[^0-9]", "") : "";
        boolean emailMatches = !storedEmail.isEmpty() && !reqEmail.isEmpty() && storedEmail.equalsIgnoreCase(reqEmail);
        boolean phoneMatches = !storedPhone.isEmpty() && !reqPhone.isEmpty() && storedPhone.equals(reqPhone);
        if (!emailMatches && !phoneMatches) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Donor contact details do not match the referenced donation.");
        }
    }

    private String textOrNull(tools.jackson.databind.JsonNode node, String f1, String f2) {
        if (node == null || node.isMissingNode())
            return null;
        return textOrNull(node.path(f1), f2);
    }
}
