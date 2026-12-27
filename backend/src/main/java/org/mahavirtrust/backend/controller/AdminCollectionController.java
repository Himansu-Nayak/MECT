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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/admin/collection")
public class AdminCollectionController {

    public record RegisterStaffRequest(
            @NotBlank @Size(max = 50) String username,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Size(max = 120) String designation,
            @Size(max = 30) String phone,
            @Size(max = 120) String branchName,
            LocalDate joiningDate
    ) {}

    public record UpdateStatusRequest(@NotBlank String status) {}
    public record QrReasonRequest(String reason) {}

    public record CreateProjectRequest(
            @NotBlank @Size(max = 160) String name,
            String description,
            String objective,
            BigDecimal fundingTarget,
            LocalDate startDate,
            LocalDate endDate,
            Long managerStaffId,
            String programmeCode,
            String status,
            Boolean publicVisible
    ) {}

    public record AssignStaffRequest(@NotNull Long staffId) {}
    public record VerifyCashRequest(@NotNull Boolean approved, String reason) {}
    public record ReceiveHandoverRequest(@NotNull @DecimalMin("0.00") BigDecimal receivedAmount, String notes) {}
    public record ReconcileHandoverRequest(@NotBlank String resolutionNotes) {}

    public record SubmitExpenseRequest(
            @NotNull Long projectId,
            @NotBlank @Size(max = 80) String category,
            @NotBlank @Size(max = 500) String description,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            LocalDate expenseDate,
            String supportingDocRef
    ) {}

    public record ExpenseDecisionRequest(@NotNull Boolean approved, String paymentReference, String rejectionReason) {}

    public record RecordDepositRequest(
            Long projectId,
            Long handoverId,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotBlank @Size(max = 120) String bankAccountLabel,
            @NotBlank @Size(max = 120) String bankReference,
            LocalDate depositDate,
            String notes
    ) {}

    private final StaffProfileRepository staffRepository;
    private final CollectionProjectRepository projectRepository;
    private final ProjectAssignmentRepository assignmentRepository;
    private final StaffQrIdentityRepository qrRepository;
    private final CashCollectionRepository cashCollectionRepository;
    private final CashHandoverRepository handoverRepository;
    private final ProjectExpenseRepository expenseRepository;
    private final BankDepositRepository depositRepository;
    private final FinancialLedgerEntryRepository ledgerRepository;
    private final StaffAndProjectService staffAndProjectService;
    private final CollectionFinancialService financialService;

    public AdminCollectionController(
            StaffProfileRepository staffRepository,
            CollectionProjectRepository projectRepository,
            ProjectAssignmentRepository assignmentRepository,
            StaffQrIdentityRepository qrRepository,
            CashCollectionRepository cashCollectionRepository,
            CashHandoverRepository handoverRepository,
            ProjectExpenseRepository expenseRepository,
            BankDepositRepository depositRepository,
            FinancialLedgerEntryRepository ledgerRepository,
            StaffAndProjectService staffAndProjectService,
            CollectionFinancialService financialService) {
        this.staffRepository = staffRepository;
        this.projectRepository = projectRepository;
        this.assignmentRepository = assignmentRepository;
        this.qrRepository = qrRepository;
        this.cashCollectionRepository = cashCollectionRepository;
        this.handoverRepository = handoverRepository;
        this.expenseRepository = expenseRepository;
        this.depositRepository = depositRepository;
        this.ledgerRepository = ledgerRepository;
        this.staffAndProjectService = staffAndProjectService;
        this.financialService = financialService;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getSummary() {
        return ResponseEntity.ok(financialService.getOrganisationFinancialSummary());
    }

    @GetMapping("/staff")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> listStaff() {
        List<Map<String, Object>> list = staffRepository.findAllByOrderByCreatedAtDesc().stream().map(s -> {
            StaffQrIdentity qr = qrRepository.findByStaff_IdAndActiveTrue(s.getId()).orElse(null);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("staffCode", s.getStaffCode());
            m.put("username", s.getAdminUser().getUsername());
            m.put("fullName", s.getAdminUser().getFullName());
            m.put("email", s.getAdminUser().getEmail());
            m.put("designation", s.getDesignation());
            m.put("phone", s.getPhone());
            m.put("branchName", s.getBranchName());
            m.put("status", s.getStatus());
            m.put("activeQrToken", qr != null ? qr.getPublicToken() : null);
            m.put("qrDonationUrl", qr != null ? staffAndProjectService.buildQrDonationUrl(qr) : null);
            return m;
        }).toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping("/staff")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN')")
    public ResponseEntity<Map<String, Object>> registerStaff(
            @Valid @RequestBody RegisterStaffRequest req,
            Authentication auth,
            HttpServletRequest request) {
        StaffProfile saved = staffAndProjectService.registerStaff(
                req.username(), req.email(), req.password(), req.fullName(),
                req.designation(), req.phone(), req.branchName(), req.joiningDate(),
                auth.getName(), getClientIp(request)
        );
        StaffQrIdentity qr = qrRepository.findByStaff_IdAndActiveTrue(saved.getId()).orElse(null);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", saved.getId(),
                "staffCode", saved.getStaffCode(),
                "status", saved.getStatus(),
                "qrToken", qr != null ? qr.getPublicToken() : ""
        ));
    }

    @PatchMapping("/staff/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN')")
    public ResponseEntity<Map<String, Object>> updateStaffStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest req,
            Authentication auth,
            HttpServletRequest request) {
        StaffProfile saved = staffAndProjectService.updateStaffStatus(id, req.status(), auth.getName(), getClientIp(request));
        return ResponseEntity.ok(Map.of("id", saved.getId(), "staffCode", saved.getStaffCode(), "status", saved.getStatus()));
    }

    @PostMapping("/staff/{id}/qr/regenerate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN')")
    public ResponseEntity<Map<String, Object>> regenerateQr(
            @PathVariable Long id,
            @RequestBody(required = false) QrReasonRequest req,
            Authentication auth,
            HttpServletRequest request) {
        StaffQrIdentity qr = staffAndProjectService.regenerateStaffQr(id, req != null ? req.reason() : null, auth.getName(), getClientIp(request));
        return ResponseEntity.ok(Map.of(
                "publicToken", qr.getPublicToken(),
                "donationUrl", staffAndProjectService.buildQrDonationUrl(qr)
        ));
    }

    @PostMapping("/staff/{id}/qr/revoke")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN')")
    public ResponseEntity<Map<String, String>> revokeQr(
            @PathVariable Long id,
            @RequestBody(required = false) QrReasonRequest req,
            Authentication auth,
            HttpServletRequest request) {
        staffAndProjectService.revokeStaffQr(id, req != null ? req.reason() : null, auth.getName(), getClientIp(request));
        return ResponseEntity.ok(Map.of("status", "REVOKED"));
    }

    @GetMapping("/staff/{id}/qr/image")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> downloadStaffQrPng(@PathVariable Long id) {
        StaffQrIdentity qr = qrRepository.findByStaff_IdAndActiveTrue(id)
                .orElseThrow(() -> new IllegalStateException("No active QR identity found for staff."));
        String url = staffAndProjectService.buildQrDonationUrl(qr);
        byte[] png = staffAndProjectService.generateQrPng(url, 320);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + qr.getStaff().getStaffCode() + "-qr.png\"")
                .contentType(MediaType.IMAGE_PNG)
                .body(png);
    }

    @GetMapping("/projects")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> listProjects() {
        List<Map<String, Object>> list = projectRepository.findAllByOrderByCreatedAtDesc().stream().map(p -> {
            Map<String, Object> summary = financialService.getProjectFinancialSummary(p.getId());
            List<ProjectAssignment> activeAssigns = assignmentRepository.findByProject_IdAndActiveTrue(p.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("projectCode", p.getProjectCode());
            m.put("name", p.getName());
            m.put("description", p.getDescription());
            m.put("objective", p.getObjective());
            m.put("fundingTarget", p.getFundingTarget());
            m.put("startDate", p.getStartDate());
            m.put("endDate", p.getEndDate());
            m.put("managerStaffId", p.getManagerStaff() != null ? p.getManagerStaff().getId() : null);
            m.put("managerName", p.getManagerStaff() != null ? p.getManagerStaff().getAdminUser().getFullName() : null);
            m.put("status", p.getStatus());
            m.put("publicVisible", p.isPublicVisible());
            m.put("programmeCode", p.getProgramme() != null ? p.getProgramme().getCode() : null);
            m.put("verifiedCollectionTotal", summary.get("totalVerifiedDonations"));
            m.put("availableBalance", summary.get("availableProjectBalance"));
            m.put("assignedStaffCount", activeAssigns.size());
            m.put("assignedStaff", activeAssigns.stream().map(a -> Map.of(
                    "staffId", a.getStaff().getId(),
                    "staffCode", a.getStaff().getStaffCode(),
                    "fullName", a.getStaff().getAdminUser().getFullName()
            )).toList());
            return m;
        }).toList();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/projects/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getProjectDetails(@PathVariable Long id) {
        CollectionProject p = projectRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Project not found."));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("projectCode", p.getProjectCode());
        m.put("name", p.getName());
        m.put("description", p.getDescription());
        m.put("objective", p.getObjective());
        m.put("fundingTarget", p.getFundingTarget());
        m.put("startDate", p.getStartDate());
        m.put("endDate", p.getEndDate());
        m.put("managerStaffId", p.getManagerStaff() != null ? p.getManagerStaff().getId() : null);
        m.put("status", p.getStatus());
        m.put("publicVisible", p.isPublicVisible());
        m.put("programmeCode", p.getProgramme() != null ? p.getProgramme().getCode() : null);
        m.put("summary", financialService.getProjectFinancialSummary(id));
        m.put("transactions", financialService.getProjectTransactions(id));
        m.put("assignedStaff", assignmentRepository.findByProject_IdAndActiveTrue(id).stream().map(a -> Map.of(
                "staffId", a.getStaff().getId(),
                "staffCode", a.getStaff().getStaffCode(),
                "fullName", a.getStaff().getAdminUser().getFullName(),
                "assignedAt", a.getAssignedAt()
        )).toList());
        return ResponseEntity.ok(m);
    }

    @PutMapping("/projects/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<Map<String, Object>> updateProject(
            @PathVariable Long id,
            @Valid @RequestBody CreateProjectRequest req,
            Authentication auth,
            HttpServletRequest request) {
        CollectionProject saved = staffAndProjectService.updateProject(
                id, req.name(), req.description(), req.objective(), req.fundingTarget(),
                req.startDate(), req.endDate(), req.managerStaffId(), req.programmeCode(),
                req.publicVisible(), auth.getName(), getClientIp(request)
        );
        return ResponseEntity.ok(Map.of(
                "id", saved.getId(),
                "projectCode", saved.getProjectCode(),
                "name", saved.getName(),
                "status", saved.getStatus()
        ));
    }

    @PostMapping("/projects")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<Map<String, Object>> createProject(
            @Valid @RequestBody CreateProjectRequest req,
            Authentication auth,
            HttpServletRequest request) {
        CollectionProject saved = staffAndProjectService.createProject(
                req.name(), req.description(), req.objective(), req.fundingTarget(),
                req.startDate(), req.endDate(), req.managerStaffId(), req.programmeCode(),
                req.status() != null ? req.status() : "ACTIVE",
                req.publicVisible() == null || req.publicVisible(),
                auth.getName(), getClientIp(request)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", saved.getId(),
                "projectCode", saved.getProjectCode(),
                "name", saved.getName(),
                "status", saved.getStatus()
        ));
    }

    @PatchMapping("/projects/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<Map<String, Object>> updateProjectStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest req,
            Authentication auth,
            HttpServletRequest request) {
        CollectionProject saved = staffAndProjectService.updateProjectStatus(id, req.status(), auth.getName(), getClientIp(request));
        return ResponseEntity.ok(Map.of("id", saved.getId(), "projectCode", saved.getProjectCode(), "status", saved.getStatus()));
    }

    @PostMapping("/projects/{id}/assign")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN')")
    public ResponseEntity<Map<String, String>> assignStaff(
            @PathVariable Long id,
            @Valid @RequestBody AssignStaffRequest req,
            Authentication auth,
            HttpServletRequest request) {
        ProjectAssignment assignment = staffAndProjectService.assignStaffToProject(id, req.staffId(), auth.getName(), getClientIp(request));
        return ResponseEntity.ok(Map.of("status", "ASSIGNED", "staffCode", assignment.getStaff().getStaffCode()));
    }

    @PostMapping("/projects/{id}/unassign")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN')")
    public ResponseEntity<Map<String, String>> unassignStaff(
            @PathVariable Long id,
            @Valid @RequestBody AssignStaffRequest req,
            Authentication auth,
            HttpServletRequest request) {
        staffAndProjectService.unassignStaffFromProject(id, req.staffId(), auth.getName(), getClientIp(request));
        return ResponseEntity.ok(Map.of("status", "UNASSIGNED"));
    }

    @GetMapping("/assignments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> listAssignments() {
        List<Map<String, Object>> list = assignmentRepository.findAll().stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("projectId", a.getProject().getId());
            m.put("projectCode", a.getProject().getProjectCode());
            m.put("projectName", a.getProject().getName());
            m.put("staffId", a.getStaff().getId());
            m.put("staffCode", a.getStaff().getStaffCode());
            m.put("staffName", a.getStaff().getAdminUser().getFullName());
            m.put("active", a.isActive());
            m.put("assignedBy", a.getAssignedBy());
            m.put("assignedAt", a.getAssignedAt());
            return m;
        }).toList();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/reports/staff")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> getStaffReports() {
        return ResponseEntity.ok(financialService.getStaffFinancialReports());
    }

    @GetMapping("/projects/{id}/summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getProjectSummary(@PathVariable Long id) {
        return ResponseEntity.ok(financialService.getProjectFinancialSummary(id));
    }

    @GetMapping("/cash-collections")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> listCashCollections() {
        List<Map<String, Object>> list = cashCollectionRepository.findAllByOrderByCreatedAtDesc().stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("collectionReference", c.getCollectionReference());
            m.put("staffCode", c.getStaff().getStaffCode());
            m.put("staffName", c.getStaff().getAdminUser().getFullName());
            m.put("projectCode", c.getProject().getProjectCode());
            m.put("projectName", c.getProject().getName());
            m.put("donorName", c.getDonorName());
            m.put("amount", c.getAmount());
            m.put("collectionDate", c.getCollectionDate());
            m.put("status", c.getStatus());
            m.put("receiptNumber", c.getReceiptNumber());
            m.put("verifiedBy", c.getVerifiedBy());
            return m;
        }).toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping("/cash-collections/{id}/verify")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    public ResponseEntity<Map<String, Object>> verifyCashCollection(
            @PathVariable Long id,
            @Valid @RequestBody VerifyCashRequest req,
            Authentication auth,
            HttpServletRequest request) {
        CashCollection saved = financialService.verifyCashCollection(
                id, Boolean.TRUE.equals(req.approved()), req.reason(), auth.getName(), getClientIp(request)
        );
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("id", saved.getId());
        resp.put("collectionReference", saved.getCollectionReference());
        resp.put("status", saved.getStatus());
        resp.put("receiptNumber", saved.getReceiptNumber());
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/handovers")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> listHandovers() {
        List<Map<String, Object>> list = handoverRepository.findAllByOrderByCreatedAtDesc().stream().map(h -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", h.getId());
            m.put("handoverReference", h.getHandoverReference());
            m.put("staffCode", h.getStaff().getStaffCode());
            m.put("staffName", h.getStaff().getAdminUser().getFullName());
            m.put("expectedAmount", h.getExpectedAmount());
            m.put("receivedAmount", h.getReceivedAmount());
            m.put("discrepancyAmount", h.getDiscrepancyAmount());
            m.put("status", h.getStatus());
            m.put("receivedBy", h.getReceivedBy());
            m.put("submittedAt", h.getSubmittedAt());
            return m;
        }).toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping("/handovers/{id}/receive")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    public ResponseEntity<Map<String, Object>> receiveHandover(
            @PathVariable Long id,
            @Valid @RequestBody ReceiveHandoverRequest req,
            Authentication auth,
            HttpServletRequest request) {
        CashHandover saved = financialService.receiveHandover(id, req.receivedAmount(), req.notes(), auth.getName(), getClientIp(request));
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("id", saved.getId());
        resp.put("handoverReference", saved.getHandoverReference());
        resp.put("status", saved.getStatus());
        resp.put("discrepancyAmount", saved.getDiscrepancyAmount());
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/handovers/{id}/reconcile")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<Map<String, Object>> reconcileHandover(
            @PathVariable Long id,
            @Valid @RequestBody ReconcileHandoverRequest req,
            Authentication auth,
            HttpServletRequest request) {
        CashHandover saved = financialService.resolveDisputedHandover(id, req.resolutionNotes(), auth.getName(), getClientIp(request));
        return ResponseEntity.ok(Map.of("id", saved.getId(), "status", saved.getStatus()));
    }

    @GetMapping("/expenses")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> listExpenses() {
        List<Map<String, Object>> list = expenseRepository.findAllByOrderByCreatedAtDesc().stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.getId());
            m.put("expenseReference", e.getExpenseReference());
            m.put("projectCode", e.getProject().getProjectCode());
            m.put("projectName", e.getProject().getName());
            m.put("category", e.getCategory());
            m.put("description", e.getDescription());
            m.put("amount", e.getAmount());
            m.put("expenseDate", e.getExpenseDate());
            m.put("submittedBy", e.getSubmittedBy());
            m.put("status", e.getStatus());
            m.put("approvedBy", e.getApprovedBy());
            return m;
        }).toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping("/expenses")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','SUPPORT_ADMIN')")
    public ResponseEntity<Map<String, Object>> submitExpense(
            @Valid @RequestBody SubmitExpenseRequest req,
            Authentication auth,
            HttpServletRequest request) {
        ProjectExpense saved = financialService.submitExpense(
                req.projectId(), req.category(), req.description(), req.amount(),
                req.expenseDate(), req.supportingDocRef(), auth.getName(), getClientIp(request)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", saved.getId(),
                "expenseReference", saved.getExpenseReference(),
                "status", saved.getStatus()
        ));
    }

    @PostMapping("/expenses/{id}/decision")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<Map<String, Object>> decideExpense(
            @PathVariable Long id,
            @Valid @RequestBody ExpenseDecisionRequest req,
            Authentication auth,
            HttpServletRequest request) {
        ProjectExpense saved = financialService.approveOrRejectExpense(
                id, Boolean.TRUE.equals(req.approved()), req.paymentReference(), req.rejectionReason(),
                auth.getName(), getClientIp(request)
        );
        return ResponseEntity.ok(Map.of("id", saved.getId(), "status", saved.getStatus()));
    }

    @GetMapping("/deposits")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<List<Map<String, Object>>> listDeposits() {
        List<Map<String, Object>> list = depositRepository.findAllByOrderByCreatedAtDesc().stream().map(d -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("depositReference", d.getDepositReference());
            m.put("amount", d.getAmount());
            m.put("bankAccountLabel", d.getBankAccountLabel());
            m.put("bankReference", d.getBankReference());
            m.put("depositDate", d.getDepositDate());
            m.put("reconciled", d.isReconciled());
            return m;
        }).toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping("/deposits")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<Map<String, Object>> recordDeposit(
            @Valid @RequestBody RecordDepositRequest req,
            Authentication auth,
            HttpServletRequest request) {
        BankDeposit saved = financialService.recordBankDeposit(
                req.projectId(), req.handoverId(), req.amount(), req.bankAccountLabel(),
                req.bankReference(), req.depositDate(), req.notes(), auth.getName(), getClientIp(request)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", saved.getId(),
                "depositReference", saved.getDepositReference(),
                "reconciled", saved.isReconciled()
        ));
    }

    @PostMapping("/deposits/{id}/reconcile")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<Map<String, Object>> reconcileDeposit(
            @PathVariable Long id,
            Authentication auth,
            HttpServletRequest request) {
        BankDeposit saved = financialService.reconcileBankDeposit(id, auth.getName(), getClientIp(request));
        return ResponseEntity.ok(Map.of("id", saved.getId(), "reconciled", saved.isReconciled()));
    }

    @GetMapping("/ledger")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> listLedgerEntries(
            @RequestParam(required = false) String projectCode,
            @RequestParam(required = false) String staffCode,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) LocalDate dateFrom,
            @RequestParam(required = false) LocalDate dateTo) {
        List<Map<String, Object>> list = financialService
                .getFilteredLedgerEntries(projectCode, staffCode, eventType, dateFrom, dateTo)
                .stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("entryReference", e.getEntryReference());
            m.put("eventType", e.getEventType());
            m.put("amount", e.getAmount());
            m.put("sourceAccount", e.getSourceAccount());
            m.put("destinationAccount", e.getDestinationAccount());
            m.put("projectCode", e.getProject() != null ? e.getProject().getProjectCode() : null);
            m.put("staffCode", e.getStaff() != null ? e.getStaff().getStaffCode() : null);
            m.put("actorUsername", e.getActorUsername());
            m.put("createdAt", e.getCreatedAt());
            m.put("notes", e.getNotes());
            return m;
        }).toList();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/reports/ledger.csv")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<String> exportLedgerCsv(
            @RequestParam(required = false) String projectCode,
            @RequestParam(required = false) String staffCode,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) LocalDate dateFrom,
            @RequestParam(required = false) LocalDate dateTo) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"mect-financial-ledger.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(financialService.exportFilteredLedgerCsv(projectCode, staffCode, eventType, dateFrom, dateTo));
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
