package org.mahavirtrust.backend.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.mahavirtrust.backend.entity.*;
import org.mahavirtrust.backend.repository.*;
import org.mahavirtrust.backend.service.collection.CollectionFinancialService;
import org.mahavirtrust.backend.service.collection.StaffAndProjectService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@RestController
@RequestMapping("/staff")
public class StaffCollectionController {

    public record RecordCashRequest(
            @NotNull Long projectId,
            @NotBlank @Size(max = 160) String donorName,
            @Size(max = 30) String donorPhone,
            @Email @Size(max = 255) String donorEmail,
            @Size(max = 500) String donorAddress,
            @NotNull @DecimalMin("1.00") @DecimalMax("10000000.00") BigDecimal amount,
            LocalDate collectionDate,
            @Size(max = 500) String notes,
            Boolean submitImmediately
    ) {}

    public record SubmitHandoverRequest(
            @NotEmpty List<Long> cashCollectionIds
    ) {}

    private final StaffProfileRepository staffRepository;
    private final ProjectAssignmentRepository assignmentRepository;
    private final StaffQrIdentityRepository qrRepository;
    private final CashCollectionRepository cashCollectionRepository;
    private final CashHandoverRepository handoverRepository;
    private final DonationRepository donationRepository;
    private final StaffAndProjectService staffAndProjectService;
    private final CollectionFinancialService financialService;

    public StaffCollectionController(
            StaffProfileRepository staffRepository,
            ProjectAssignmentRepository assignmentRepository,
            StaffQrIdentityRepository qrRepository,
            CashCollectionRepository cashCollectionRepository,
            CashHandoverRepository handoverRepository,
            DonationRepository donationRepository,
            StaffAndProjectService staffAndProjectService,
            CollectionFinancialService financialService) {
        this.staffRepository = staffRepository;
        this.assignmentRepository = assignmentRepository;
        this.qrRepository = qrRepository;
        this.cashCollectionRepository = cashCollectionRepository;
        this.handoverRepository = handoverRepository;
        this.donationRepository = donationRepository;
        this.staffAndProjectService = staffAndProjectService;
        this.financialService = financialService;
    }

    @GetMapping("/dashboard")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getStaffDashboard(Authentication auth) {
        StaffProfile staff = staffRepository.findByAdminUser_Username(auth.getName())
                .orElseThrow(() -> new IllegalStateException("Staff profile not found for user: " + auth.getName()));

        StaffQrIdentity activeQr = qrRepository.findByStaff_IdAndActiveTrue(staff.getId()).orElse(null);
        List<ProjectAssignment> assignments = assignmentRepository.findByStaff_IdAndActiveTrue(staff.getId());
        List<CashCollection> cashList = cashCollectionRepository.findByStaff_IdOrderByCreatedAtDesc(staff.getId());
        List<Donation> onlineList = donationRepository.findByStaff_IdOrderByCreatedAtDesc(staff.getId());
        List<CashHandover> handovers = handoverRepository.findByStaff_IdOrderByCreatedAtDesc(staff.getId());

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate monthStart = today.withDayOfMonth(1);

        BigDecimal cashToday = cashList.stream()
                .filter(c -> !"REJECTED".equals(c.getStatus()) && today.equals(c.getCollectionDate()))
                .map(CashCollection::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal cashMonth = cashList.stream()
                .filter(c -> !"REJECTED".equals(c.getStatus()) && !c.getCollectionDate().isBefore(monthStart))
                .map(CashCollection::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal cashVerified = cashList.stream()
                .filter(c -> "VERIFIED".equals(c.getStatus()))
                .map(CashCollection::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal cashPending = cashList.stream()
                .filter(c -> Set.of("RECORDED", "SUBMITTED", "UNDER_VERIFICATION").contains(c.getStatus()))
                .map(CashCollection::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal onlineVerified = onlineList.stream()
                .map(financialService::netOnlineDonationAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> profileMap = new LinkedHashMap<>();
        profileMap.put("id", staff.getId());
        profileMap.put("staffCode", staff.getStaffCode());
        profileMap.put("fullName", staff.getAdminUser().getFullName());
        profileMap.put("username", staff.getAdminUser().getUsername());
        profileMap.put("email", staff.getAdminUser().getEmail());
        profileMap.put("designation", staff.getDesignation());
        profileMap.put("branchName", staff.getBranchName());
        profileMap.put("status", staff.getStatus());

        Map<String, Object> qrMap = new LinkedHashMap<>();
        if (activeQr != null) {
            qrMap.put("active", true);
            qrMap.put("publicToken", activeQr.getPublicToken());
            qrMap.put("donationUrl", staffAndProjectService.buildQrDonationUrl(activeQr));
            qrMap.put("issuedAt", activeQr.getIssuedAt());
        } else {
            qrMap.put("active", false);
        }

        List<Map<String, Object>> projectDtos = assignments.stream().map(a -> {
            CollectionProject p = a.getProject();
            BigDecimal staffOnlineForProj = onlineList.stream()
                    .filter(d -> d.getCollectionProject() != null && d.getCollectionProject().getId().equals(p.getId()))
                    .map(financialService::netOnlineDonationAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal staffCashForProj = cashList.stream()
                    .filter(c -> c.getProject().getId().equals(p.getId()) && "VERIFIED".equals(c.getStatus()))
                    .map(CashCollection::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            Map<String, Object> projSummary = financialService.getProjectFinancialSummary(p.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("projectCode", p.getProjectCode());
            m.put("name", p.getName());
            m.put("objective", p.getObjective());
            m.put("status", p.getStatus());
            m.put("fundingTarget", p.getFundingTarget());
            m.put("staffVerifiedTotal", staffOnlineForProj.add(staffCashForProj));
            m.put("projectVerifiedTotal", projSummary.get("totalVerifiedDonations"));
            return m;
        }).toList();

        List<Map<String, Object>> cashDtos = cashList.stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("collectionReference", c.getCollectionReference());
            m.put("projectCode", c.getProject().getProjectCode());
            m.put("projectName", c.getProject().getName());
            m.put("donorName", c.getDonorName());
            m.put("amount", c.getAmount());
            m.put("collectionDate", c.getCollectionDate());
            m.put("status", c.getStatus());
            m.put("receiptNumber", c.getReceiptNumber());
            return m;
        }).toList();

        List<Map<String, Object>> onlineDtos = onlineList.stream().map(d -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("donationReference", d.getDonationReference());
            m.put("donorName", d.isAnonymous() ? "Anonymous Donor" : d.getDonorName());
            m.put("amount", d.getAmount());
            m.put("status", d.getStatus());
            m.put("paymentMethod", d.getPaymentMethod());
            m.put("projectCode", d.getCollectionProject() != null ? d.getCollectionProject().getProjectCode() : null);
            m.put("projectName", d.getCollectionProject() != null ? d.getCollectionProject().getName() : d.getProgramme().getName());
            m.put("createdAt", d.getCreatedAt());
            return m;
        }).toList();

        List<Map<String, Object>> directClaimDtos = onlineList.stream()
                .filter(d -> "SBI_DIRECT".equals(d.getPaymentMethod()))
                .map(d -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("donationReference", d.getDonationReference());
                    m.put("donorName", d.isAnonymous() ? "Anonymous Donor" : d.getDonorName());
                    m.put("amount", d.getAmount());
                    m.put("status", d.getStatus());
                    m.put("projectName", d.getCollectionProject() != null ? d.getCollectionProject().getName() : d.getProgramme().getName());
                    m.put("createdAt", d.getCreatedAt());
                    return m;
                }).toList();

        List<Map<String, Object>> handoverDtos = handovers.stream().map(h -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", h.getId());
            m.put("handoverReference", h.getHandoverReference());
            m.put("expectedAmount", h.getExpectedAmount());
            m.put("receivedAmount", h.getReceivedAmount());
            m.put("discrepancyAmount", h.getDiscrepancyAmount());
            m.put("status", h.getStatus());
            m.put("submittedAt", h.getSubmittedAt());
            return m;
        }).toList();

        Map<String, Object> totals = new LinkedHashMap<>();
        totals.put("cashTodayTotal", cashToday);
        totals.put("cashMonthTotal", cashMonth);
        totals.put("cashVerifiedTotal", cashVerified);
        totals.put("cashPendingVerificationTotal", cashPending);
        totals.put("onlineVerifiedTotal", onlineVerified);
        totals.put("totalVerifiedCollected", cashVerified.add(onlineVerified));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("profile", profileMap);
        response.put("qr", qrMap);
        response.put("totals", totals);
        response.put("assignedProjects", projectDtos);
        response.put("cashCollections", cashDtos);
        response.put("onlineAttributedDonations", onlineDtos);
        response.put("directTransferClaims", directClaimDtos);
        response.put("handovers", handoverDtos);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/qr/image")
    public ResponseEntity<byte[]> downloadMyQrPng(Authentication auth) {
        StaffProfile staff = staffRepository.findByAdminUser_Username(auth.getName())
                .orElseThrow(() -> new IllegalStateException("Staff profile not found"));
        StaffQrIdentity qr = qrRepository.findByStaff_IdAndActiveTrue(staff.getId())
                .orElseThrow(() -> new IllegalStateException("No active QR identity found"));
        byte[] png = staffAndProjectService.generateQrPng(staffAndProjectService.buildQrDonationUrl(qr), 320);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + staff.getStaffCode() + "-qr.png\"")
                .contentType(MediaType.IMAGE_PNG)
                .body(png);
    }

    @PostMapping("/cash-collections")
    public ResponseEntity<Map<String, Object>> recordCashCollection(
            Authentication auth,
            @Valid @RequestBody RecordCashRequest req,
            HttpServletRequest request) {
        CashCollection saved = financialService.recordCashCollection(
                auth.getName(),
                req.projectId(),
                req.donorName(),
                req.donorPhone(),
                req.donorEmail(),
                req.donorAddress(),
                req.amount(),
                req.collectionDate(),
                req.notes(),
                Boolean.TRUE.equals(req.submitImmediately()),
                getClientIp(request)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", saved.getId(),
                "collectionReference", saved.getCollectionReference(),
                "status", saved.getStatus(),
                "amount", saved.getAmount()
        ));
    }

    @PostMapping("/handovers")
    public ResponseEntity<Map<String, Object>> submitHandover(
            Authentication auth,
            @Valid @RequestBody SubmitHandoverRequest req,
            HttpServletRequest request) {
        CashHandover saved = financialService.submitHandover(auth.getName(), req.cashCollectionIds(), getClientIp(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", saved.getId(),
                "handoverReference", saved.getHandoverReference(),
                "expectedAmount", saved.getExpectedAmount(),
                "status", saved.getStatus()
        ));
    }

    private String getClientIp(HttpServletRequest request) {
        String xf = request.getHeader("X-Forwarded-For");
        return (xf != null && !xf.isBlank()) ? xf.split(",")[0].trim() : request.getRemoteAddr();
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleIllegalState(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Invalid state"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Invalid request"));
    }
}
