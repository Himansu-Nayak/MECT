package org.mahavirtrust.backend.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.mahavirtrust.backend.entity.*;
import org.mahavirtrust.backend.repository.*;
import org.mahavirtrust.backend.service.collection.AdminPaymentIntelligenceService;
import org.mahavirtrust.backend.service.collection.CollectionFinancialService;
import org.mahavirtrust.backend.service.collection.ExpenseAttachmentService;
import org.mahavirtrust.backend.service.collection.HistoricalReconciliationService;
import org.mahavirtrust.backend.service.collection.ProjectTaskService;
import org.mahavirtrust.backend.service.collection.StaffAndProjectService;
import org.mahavirtrust.backend.service.collection.WorkforceExpenseService;
import org.mahavirtrust.backend.service.collection.WorkforceNotificationService;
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
    public record ExpenseClarifyRequest(@NotBlank @Size(max = 500) String clarificationNotes) {}
    public record ExpensePayRequest(@NotBlank @Size(max = 120) String paymentReference) {}
    public record DesignationRequest(@NotBlank @Size(max = 120) String name, String description, Boolean active) {}
    public record UpdateStaffProfileRequest(
            @Size(max = 150) String fullName,
            @Email @Size(max = 255) String email,
            @Size(max = 30) String phone,
            Long designationId,
            @Size(max = 120) String designation,
            @Size(max = 120) String branchName,
            LocalDate joiningDate,
            @Size(max = 500) String reason
    ) {}
    public record ExpenseCategoryRequest(@NotBlank @Size(max = 100) String name, String description) {}
    public record CreateTaskRequest(
            @NotNull Long projectId,
            @NotNull Long staffId,
            @NotBlank @Size(max = 180) String title,
            String description,
            String priority,
            LocalDate startDate,
            LocalDate dueDate
    ) {}
    public record AdminUpdateTaskRequest(String status, String priority, LocalDate dueDate, String notes) {}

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
    private final StaffProfileAuditHistoryRepository staffAuditRepository;
    private final ExpenseAttachmentRepository expenseAttachmentRepository;
    private final ExpenseStatusHistoryRepository expenseHistoryRepository;
    private final ProjectTaskRepository taskRepository;
    private final TaskActivityHistoryRepository taskHistoryRepository;
    private final StaffAndProjectService staffAndProjectService;
    private final CollectionFinancialService financialService;
    private final WorkforceExpenseService workforceExpenseService;
    private final ExpenseAttachmentService attachmentService;
    private final ProjectTaskService projectTaskService;
    private final WorkforceNotificationService notificationService;
    private final HistoricalReconciliationService historicalReconciliationService;
    private final AdminPaymentIntelligenceService paymentIntelligenceService;
    private final PaymentRepository paymentRepository;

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
            StaffProfileAuditHistoryRepository staffAuditRepository,
            ExpenseAttachmentRepository expenseAttachmentRepository,
            ExpenseStatusHistoryRepository expenseHistoryRepository,
            ProjectTaskRepository taskRepository,
            TaskActivityHistoryRepository taskHistoryRepository,
            StaffAndProjectService staffAndProjectService,
            CollectionFinancialService financialService,
            WorkforceExpenseService workforceExpenseService,
            ExpenseAttachmentService attachmentService,
            ProjectTaskService projectTaskService,
            WorkforceNotificationService notificationService,
            HistoricalReconciliationService historicalReconciliationService,
            AdminPaymentIntelligenceService paymentIntelligenceService,
            PaymentRepository paymentRepository) {
        this.staffRepository = staffRepository;
        this.projectRepository = projectRepository;
        this.assignmentRepository = assignmentRepository;
        this.qrRepository = qrRepository;
        this.cashCollectionRepository = cashCollectionRepository;
        this.handoverRepository = handoverRepository;
        this.expenseRepository = expenseRepository;
        this.depositRepository = depositRepository;
        this.ledgerRepository = ledgerRepository;
        this.staffAuditRepository = staffAuditRepository;
        this.expenseAttachmentRepository = expenseAttachmentRepository;
        this.expenseHistoryRepository = expenseHistoryRepository;
        this.taskRepository = taskRepository;
        this.taskHistoryRepository = taskHistoryRepository;
        this.staffAndProjectService = staffAndProjectService;
        this.financialService = financialService;
        this.historicalReconciliationService = historicalReconciliationService;
        this.paymentIntelligenceService = paymentIntelligenceService;
        this.paymentRepository = paymentRepository;
        this.workforceExpenseService = workforceExpenseService;
        this.attachmentService = attachmentService;
        this.projectTaskService = projectTaskService;
        this.notificationService = notificationService;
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
        m.put("assignedStaff", assignmentRepository.findByProject_IdAndActiveTrue(id).stream().map(a -> {
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("staffId", a.getStaff().getId());
            sm.put("staffCode", a.getStaff().getStaffCode());
            sm.put("fullName", a.getStaff().getAdminUser().getFullName());
            sm.put("designation", a.getStaff().getDesignation());
            sm.put("status", a.getStaff().getStatus());
            sm.put("assignedBy", a.getAssignedBy());
            sm.put("assignedAt", a.getAssignedAt());
            return sm;
        }).toList());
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
    public ResponseEntity<Map<String, Object>> assignStaff(
            @PathVariable Long id,
            @Valid @RequestBody AssignStaffRequest req,
            Authentication auth,
            HttpServletRequest request) {
        ProjectAssignment assignment = staffAndProjectService.assignStaffToProject(id, req.staffId(), auth.getName(), getClientIp(request));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", assignment.getId());
        m.put("projectId", assignment.getProject().getId());
        m.put("projectCode", assignment.getProject().getProjectCode());
        m.put("projectName", assignment.getProject().getName());
        m.put("staffId", assignment.getStaff().getId());
        m.put("staffCode", assignment.getStaff().getStaffCode());
        m.put("staffName", assignment.getStaff().getAdminUser().getFullName());
        m.put("designation", assignment.getStaff().getDesignation());
        m.put("active", assignment.isActive());
        m.put("assignedBy", assignment.getAssignedBy());
        m.put("assignedAt", assignment.getAssignedAt());
        m.put("status", "ASSIGNED");
        return ResponseEntity.ok(m);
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
            m.put("projectId", e.getProject().getId());
            m.put("projectCode", e.getProject().getProjectCode());
            m.put("projectName", e.getProject().getName());
            m.put("staffId", e.getStaff() != null ? e.getStaff().getId() : null);
            m.put("staffCode", e.getStaff() != null ? e.getStaff().getStaffCode() : null);
            m.put("staffName", e.getStaff() != null ? e.getStaff().getAdminUser().getFullName() : e.getSubmittedBy());
            m.put("staffDesignation", e.getStaff() != null ? e.getStaff().getDesignation() : null);
            m.put("title", e.getTitle());
            m.put("category", e.getCategory());
            m.put("description", e.getDescription());
            m.put("amount", e.getAmount());
            m.put("expenseDate", e.getExpenseDate());
            m.put("vendorName", e.getVendorName());
            m.put("paymentMode", e.getPaymentMode());
            m.put("transactionReference", e.getTransactionReference());
            m.put("notes", e.getNotes());
            m.put("supportingDocRef", e.getSupportingDocRef());
            m.put("submittedBy", e.getSubmittedBy());
            m.put("status", e.getStatus());
            m.put("approvedBy", e.getApprovedBy());
            m.put("approvedAt", e.getApprovedAt());
            m.put("paymentReference", e.getPaymentReference());
            m.put("paidBy", e.getPaidBy());
            m.put("paidAt", e.getPaidAt());
            m.put("rejectionReason", e.getRejectionReason());
            m.put("clarificationNotes", e.getClarificationNotes());
            m.put("createdAt", e.getCreatedAt());
            m.put("attachments", expenseAttachmentRepository.findByExpense_IdOrderByCreatedAtDesc(e.getId()).stream().map(a -> Map.of(
                    "id", a.getId(),
                    "originalFilename", a.getOriginalFilename(),
                    "contentType", a.getContentType(),
                    "fileSize", a.getFileSize()
            )).toList());
            m.put("history", expenseHistoryRepository.findByExpense_IdOrderByCreatedAtAsc(e.getId()).stream().map(h -> Map.of(
                    "fromStatus", h.getFromStatus() != null ? h.getFromStatus() : "",
                    "toStatus", h.getToStatus(),
                    "actorUsername", h.getActorUsername(),
                    "notes", h.getNotes() != null ? h.getNotes() : "",
                    "createdAt", h.getCreatedAt()
            )).toList());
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
        ProjectExpense saved = workforceExpenseService.decideExpenseWithHistory(
                id, Boolean.TRUE.equals(req.approved()), req.paymentReference(), req.rejectionReason(),
                auth.getName(), getClientIp(request)
        );
        return ResponseEntity.ok(Map.of("id", saved.getId(), "status", saved.getStatus()));
    }

    @PostMapping("/expenses/{id}/clarify")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<Map<String, Object>> clarifyExpense(
            @PathVariable Long id,
            @Valid @RequestBody ExpenseClarifyRequest req,
            Authentication auth,
            HttpServletRequest request) {
        ProjectExpense saved = workforceExpenseService.requestClarification(
                id, req.clarificationNotes(), auth.getName(), getClientIp(request));
        return ResponseEntity.ok(Map.of("id", saved.getId(), "status", saved.getStatus()));
    }

    @PostMapping("/expenses/{id}/pay")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<Map<String, Object>> payExpense(
            @PathVariable Long id,
            @Valid @RequestBody ExpensePayRequest req,
            Authentication auth,
            HttpServletRequest request) {
        ProjectExpense saved = workforceExpenseService.markExpensePaid(
                id, req.paymentReference(), auth.getName(), getClientIp(request));
        return ResponseEntity.ok(Map.of(
                "id", saved.getId(),
                "status", saved.getStatus(),
                "paymentReference", saved.getPaymentReference()
        ));
    }

    @GetMapping("/expenses/{id}/attachments/{attId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<byte[]> downloadExpenseAttachment(@PathVariable Long id, @PathVariable Long attId, Authentication auth) {
        ExpenseAttachmentService.LoadedAttachment loaded = attachmentService.loadAuthorizedAttachment(id, attId, auth.getName(), true);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.metadata().getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + loaded.metadata().getOriginalFilename().replace("\"", "") + "\"")
                .body(loaded.bytes());
    }

    @GetMapping("/expense-categories")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<List<ExpenseCategory>> listExpenseCategories() {
        return ResponseEntity.ok(workforceExpenseService.listCategories(false));
    }

    @PostMapping("/expense-categories")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<ExpenseCategory> createExpenseCategory(
            @Valid @RequestBody ExpenseCategoryRequest req,
            Authentication auth,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workforceExpenseService.createCategory(req.name(), req.description(), auth.getName(), getClientIp(request)));
    }

    @GetMapping("/staff/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getStaffDetails(@PathVariable Long id) {
        StaffProfile sp = staffRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Staff profile not found."));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", sp.getId());
        m.put("staffCode", sp.getStaffCode());
        m.put("username", sp.getAdminUser().getUsername());
        m.put("fullName", sp.getAdminUser().getFullName());
        m.put("email", sp.getAdminUser().getEmail());
        m.put("role", sp.getAdminUser().getRole().name());
        m.put("designation", sp.getDesignation());
        m.put("designationId", sp.getDesignationRef() != null ? sp.getDesignationRef().getId() : null);
        m.put("phone", sp.getPhone());
        m.put("branchName", sp.getBranchName());
        m.put("joiningDate", sp.getJoiningDate());
        m.put("status", sp.getStatus());
        List<ProjectAssignment> allAssigns = assignmentRepository.findByStaff_Id(id);
        m.put("assignedProjects", allAssigns.stream().filter(ProjectAssignment::isActive).map(a -> Map.of(
                "projectId", a.getProject().getId(),
                "projectCode", a.getProject().getProjectCode(),
                "projectName", a.getProject().getName(),
                "status", a.getProject().getStatus(),
                "assignedAt", a.getAssignedAt()
        )).toList());
        m.put("assignmentHistory", allAssigns.stream().map(a -> Map.of(
                "id", a.getId(),
                "projectCode", a.getProject().getProjectCode(),
                "projectName", a.getProject().getName(),
                "active", a.isActive(),
                "assignedBy", a.getAssignedBy(),
                "assignedAt", a.getAssignedAt()
        )).toList());
        m.put("expenses", expenseRepository.findByStaff_IdOrderByCreatedAtDesc(id).stream().map(e -> Map.of(
                "id", e.getId(),
                "expenseReference", e.getExpenseReference(),
                "projectCode", e.getProject().getProjectCode(),
                "category", e.getCategory(),
                "amount", e.getAmount(),
                "status", e.getStatus(),
                "expenseDate", e.getExpenseDate()
        )).toList());
        m.put("auditHistory", staffAuditRepository.findByStaff_IdOrderByCreatedAtDesc(id).stream().map(h -> Map.of(
                "fieldName", h.getFieldName(),
                "oldValue", h.getOldValue() != null ? h.getOldValue() : "",
                "newValue", h.getNewValue() != null ? h.getNewValue() : "",
                "changedBy", h.getChangedBy(),
                "reason", h.getReason() != null ? h.getReason() : "",
                "createdAt", h.getCreatedAt()
        )).toList());
        return ResponseEntity.ok(m);
    }

    @PutMapping("/staff/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN')")
    public ResponseEntity<Map<String, Object>> updateStaffProfile(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStaffProfileRequest req,
            Authentication auth,
            HttpServletRequest request) {
        StaffProfile saved = staffAndProjectService.updateStaffProfile(
                id, req.fullName(), req.email(), req.phone(), req.designationId(), req.designation(),
                req.branchName(), req.joiningDate(), req.reason(), auth.getName(), getClientIp(request)
        );
        return ResponseEntity.ok(Map.of(
                "id", saved.getId(),
                "staffCode", saved.getStaffCode(),
                "fullName", saved.getAdminUser().getFullName(),
                "designation", saved.getDesignation(),
                "role", saved.getAdminUser().getRole().name()
        ));
    }

    @GetMapping("/designations")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> listDesignations() {
        List<StaffProfile> allStaff = staffRepository.findAll();
        List<Map<String, Object>> list = staffAndProjectService.listDesignations(false).stream().map(d -> {
            long count = allStaff.stream().filter(s ->
                    (s.getDesignationRef() != null && s.getDesignationRef().getId().equals(d.getId()))
                            || d.getName().equalsIgnoreCase(s.getDesignation())).count();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("name", d.getName());
            m.put("description", d.getDescription());
            m.put("active", d.isActive());
            m.put("staffCount", count);
            return m;
        }).toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping("/designations")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN')")
    public ResponseEntity<StaffDesignation> createDesignation(
            @Valid @RequestBody DesignationRequest req,
            Authentication auth,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(staffAndProjectService.createDesignation(req.name(), req.description(), auth.getName(), getClientIp(request)));
    }

    @PutMapping("/designations/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN')")
    public ResponseEntity<StaffDesignation> updateDesignation(
            @PathVariable Long id,
            @Valid @RequestBody DesignationRequest req,
            Authentication auth,
            HttpServletRequest request) {
        return ResponseEntity.ok(staffAndProjectService.updateDesignation(
                id, req.name(), req.description(), req.active(), auth.getName(), getClientIp(request)));
    }

    @GetMapping("/tasks")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> listTasks() {
        List<Map<String, Object>> list = taskRepository.findAllByOrderByCreatedAtDesc().stream().map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("taskReference", t.getTaskReference());
            m.put("projectId", t.getProject().getId());
            m.put("projectCode", t.getProject().getProjectCode());
            m.put("projectName", t.getProject().getName());
            m.put("staffId", t.getAssignedStaff().getId());
            m.put("staffCode", t.getAssignedStaff().getStaffCode());
            m.put("staffName", t.getAssignedStaff().getAdminUser().getFullName());
            m.put("title", t.getTitle());
            m.put("description", t.getDescription());
            m.put("priority", t.getPriority());
            m.put("startDate", t.getStartDate());
            m.put("dueDate", t.getDueDate());
            m.put("status", t.getStatus());
            m.put("assignedBy", t.getAssignedBy());
            m.put("completionNotes", t.getCompletionNotes());
            m.put("history", taskHistoryRepository.findByTask_IdOrderByCreatedAtAsc(t.getId()).stream().map(h -> Map.of(
                    "fromStatus", h.getFromStatus() != null ? h.getFromStatus() : "",
                    "toStatus", h.getToStatus(),
                    "actorUsername", h.getActorUsername(),
                    "notes", h.getNotes() != null ? h.getNotes() : "",
                    "createdAt", h.getCreatedAt()
            )).toList());
            return m;
        }).toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping("/tasks")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN')")
    public ResponseEntity<Map<String, Object>> createTask(
            @Valid @RequestBody CreateTaskRequest req,
            Authentication auth,
            HttpServletRequest request) {
        ProjectTask saved = projectTaskService.createTask(
                req.projectId(), req.staffId(), req.title(), req.description(), req.priority(),
                req.startDate(), req.dueDate(), auth.getName(), getClientIp(request)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", saved.getId(),
                "taskReference", saved.getTaskReference(),
                "status", saved.getStatus()
        ));
    }

    @PatchMapping("/tasks/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN')")
    public ResponseEntity<Map<String, Object>> updateTask(
            @PathVariable Long id,
            @RequestBody AdminUpdateTaskRequest req,
            Authentication auth,
            HttpServletRequest request) {
        ProjectTask saved = projectTaskService.reviewOrUpdateTaskByAdmin(
                id, req.status(), req.priority(), req.dueDate(), req.notes(), auth.getName(), getClientIp(request)
        );
        return ResponseEntity.ok(Map.of(
                "id", saved.getId(),
                "taskReference", saved.getTaskReference(),
                "status", saved.getStatus(),
                "priority", saved.getPriority()
        ));
    }

    @GetMapping("/notifications")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    public ResponseEntity<Map<String, Object>> getNotifications(Authentication auth) {
        return ResponseEntity.ok(Map.of(
                "unreadCount", notificationService.unreadCountForUser(auth.getName()),
                "items", notificationService.listForUser(auth.getName())
        ));
    }

    @PostMapping("/notifications/{id}/read")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    public ResponseEntity<Map<String, Object>> markNotificationRead(@PathVariable Long id, Authentication auth) {
        WorkforceNotification n = notificationService.markRead(id, auth.getName());
        return ResponseEntity.ok(Map.of("id", n.getId(), "read", n.isRead()));
    }

    @PostMapping("/notifications/read-all")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER','DONATION_VERIFICATION_OFFICER')")
    public ResponseEntity<Map<String, String>> markAllNotificationsRead(Authentication auth) {
        notificationService.markAllRead(auth.getName());
        return ResponseEntity.ok(Map.of("status", "OK"));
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
            @RequestParam(required = false) String donationReference,
            @RequestParam(required = false) LocalDate dateFrom,
            @RequestParam(required = false) LocalDate dateTo) {
        List<Map<String, Object>> list = financialService
                .getFilteredLedgerEntries(projectCode, staffCode, eventType, donationReference, dateFrom, dateTo)
                .stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("entryReference", e.getEntryReference());
            m.put("eventType", e.getEventType());
            m.put("donationReference", e.getDonation() != null ? e.getDonation().getDonationReference() : null);
            m.put("amount", e.getAmount());
            m.put("sourceAccount", e.getSourceAccount());
            m.put("destinationAccount", e.getDestinationAccount());
            m.put("projectCode", e.getProject() != null ? e.getProject().getProjectCode() : null);
            m.put("projectName", e.getProject() != null ? e.getProject().getName() : null);
            m.put("staffId", e.getStaff() != null ? e.getStaff().getId() : null);
            m.put("staffCode", e.getStaff() != null ? e.getStaff().getStaffCode() : null);
            m.put("staffName", e.getStaff() != null && e.getStaff().getAdminUser() != null
                    ? e.getStaff().getAdminUser().getFullName() : null);
            Payment pay = e.getDonation() != null
                    ? paymentRepository.findTopByDonationIdOrderByCreatedAtDesc(e.getDonation().getId()).orElse(null)
                    : null;
            m.put("payerUpiId", pay != null ? pay.getPayerUpiId() : null);
            m.put("bankReference", pay != null ? pay.getBankReference() : null);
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
            @RequestParam(required = false) String donationReference,
            @RequestParam(required = false) LocalDate dateFrom,
            @RequestParam(required = false) LocalDate dateTo) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"mect-financial-ledger.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(financialService.exportFilteredLedgerCsv(projectCode, staffCode, eventType, donationReference, dateFrom, dateTo));
    }

    @GetMapping("/reconciliation/dry-run")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<Map<String, Object>> dryRunHistoricalReconciliation() {
        return ResponseEntity.ok(historicalReconciliationService.dryRun());
    }

    @PostMapping("/reconciliation/execute")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<Map<String, Object>> executeHistoricalReconciliation(
            @RequestBody HistoricalReconciliationService.ExecuteReconciliationRequest request,
            Authentication auth,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(historicalReconciliationService.execute(request, auth.getName(), getClientIp(httpRequest)));
    }

    @GetMapping("/payment-intelligence")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<List<Map<String, Object>>> listPaymentIntelligence(
            @RequestParam(required = false) String donationReference,
            @RequestParam(required = false) String payerUpiId,
            @RequestParam(required = false) String staffCode,
            @RequestParam(required = false) String projectCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) LocalDate dateFrom,
            @RequestParam(required = false) LocalDate dateTo,
            Authentication auth,
            HttpServletRequest request) {
        return ResponseEntity.ok(paymentIntelligenceService.listPaymentIntelligence(
                donationReference, payerUpiId, staffCode, projectCode, status, dateFrom, dateTo,
                auth.getName(), getClientIp(request)));
    }

    @GetMapping("/payment-intelligence/{donationReference}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<Map<String, Object>> getPaymentIntelligenceDetail(
            @PathVariable String donationReference,
            Authentication auth,
            HttpServletRequest request) {
        return ResponseEntity.ok(paymentIntelligenceService.getDonationPaymentDetail(
                donationReference, auth.getName(), getClientIp(request)));
    }

    @GetMapping("/reports/payment-intelligence.csv")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','TRUSTEE','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<String> exportPaymentIntelligenceCsv(
            @RequestParam(required = false) String donationReference,
            @RequestParam(required = false) String payerUpiId,
            @RequestParam(required = false) String staffCode,
            @RequestParam(required = false) String projectCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) LocalDate dateFrom,
            @RequestParam(required = false) LocalDate dateTo,
            Authentication auth,
            HttpServletRequest request) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"mect-payment-intelligence.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(paymentIntelligenceService.exportPaymentIntelligenceCsv(
                        donationReference, payerUpiId, staffCode, projectCode, status, dateFrom, dateTo,
                        auth.getName(), getClientIp(request)));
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
