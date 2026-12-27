package org.mahavirtrust.backend.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.mahavirtrust.backend.entity.*;
import org.mahavirtrust.backend.repository.*;
import org.mahavirtrust.backend.service.collection.CollectionFinancialService;
import org.mahavirtrust.backend.service.collection.ExpenseAttachmentService;
import org.mahavirtrust.backend.service.collection.ProjectTaskService;
import org.mahavirtrust.backend.service.collection.StaffAndProjectService;
import org.mahavirtrust.backend.service.collection.WorkforceExpenseService;
import org.mahavirtrust.backend.service.collection.WorkforceNotificationService;
import org.springframework.web.multipart.MultipartFile;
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

    public record StaffExpenseRequest(
            @NotNull Long projectId,
            @Size(max = 160) String title,
            @NotBlank @Size(max = 80) String category,
            @NotBlank @Size(max = 500) String description,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            LocalDate expenseDate,
            @Size(max = 160) String vendorName,
            @Size(max = 40) String paymentMode,
            @Size(max = 120) String transactionReference,
            @Size(max = 500) String notes,
            Boolean submitImmediately
    ) {}

    public record StaffTaskUpdateRequest(
            @NotBlank String status,
            @Size(max = 1000) String completionNotes,
            @Size(max = 255) String evidenceDocRef
    ) {}

    private final StaffProfileRepository staffRepository;
    private final ProjectAssignmentRepository assignmentRepository;
    private final StaffQrIdentityRepository qrRepository;
    private final CashCollectionRepository cashCollectionRepository;
    private final CashHandoverRepository handoverRepository;
    private final DonationRepository donationRepository;
    private final ProjectExpenseRepository expenseRepository;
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

    public StaffCollectionController(
            StaffProfileRepository staffRepository,
            ProjectAssignmentRepository assignmentRepository,
            StaffQrIdentityRepository qrRepository,
            CashCollectionRepository cashCollectionRepository,
            CashHandoverRepository handoverRepository,
            DonationRepository donationRepository,
            ProjectExpenseRepository expenseRepository,
            ExpenseAttachmentRepository expenseAttachmentRepository,
            ExpenseStatusHistoryRepository expenseHistoryRepository,
            ProjectTaskRepository taskRepository,
            TaskActivityHistoryRepository taskHistoryRepository,
            StaffAndProjectService staffAndProjectService,
            CollectionFinancialService financialService,
            WorkforceExpenseService workforceExpenseService,
            ExpenseAttachmentService attachmentService,
            ProjectTaskService projectTaskService,
            WorkforceNotificationService notificationService) {
        this.staffRepository = staffRepository;
        this.assignmentRepository = assignmentRepository;
        this.qrRepository = qrRepository;
        this.cashCollectionRepository = cashCollectionRepository;
        this.handoverRepository = handoverRepository;
        this.donationRepository = donationRepository;
        this.expenseRepository = expenseRepository;
        this.expenseAttachmentRepository = expenseAttachmentRepository;
        this.expenseHistoryRepository = expenseHistoryRepository;
        this.taskRepository = taskRepository;
        this.taskHistoryRepository = taskHistoryRepository;
        this.staffAndProjectService = staffAndProjectService;
        this.financialService = financialService;
        this.workforceExpenseService = workforceExpenseService;
        this.attachmentService = attachmentService;
        this.projectTaskService = projectTaskService;
        this.notificationService = notificationService;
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

        List<ProjectExpense> staffExpenses = expenseRepository.findByStaff_IdOrderByCreatedAtDesc(staff.getId());
        List<Map<String, Object>> expenseDtos = staffExpenses.stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.getId());
            m.put("expenseReference", e.getExpenseReference());
            m.put("projectId", e.getProject().getId());
            m.put("projectCode", e.getProject().getProjectCode());
            m.put("projectName", e.getProject().getName());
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

        BigDecimal expSubmittedAmt = staffExpenses.stream()
                .filter(e -> !"DRAFT".equals(e.getStatus()))
                .map(ProjectExpense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expApprovedAmt = staffExpenses.stream()
                .filter(e -> Set.of("APPROVED", "PAID").contains(e.getStatus()))
                .map(ProjectExpense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expPaidAmt = staffExpenses.stream()
                .filter(e -> "PAID".equals(e.getStatus()))
                .map(ProjectExpense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> expenseSummary = new LinkedHashMap<>();
        expenseSummary.put("totalSubmittedCount", staffExpenses.stream().filter(e -> !"DRAFT".equals(e.getStatus())).count());
        expenseSummary.put("pendingCount", staffExpenses.stream().filter(e -> "PENDING_APPROVAL".equals(e.getStatus())).count());
        expenseSummary.put("approvedCount", staffExpenses.stream().filter(e -> "APPROVED".equals(e.getStatus())).count());
        expenseSummary.put("rejectedCount", staffExpenses.stream().filter(e -> "REJECTED".equals(e.getStatus())).count());
        expenseSummary.put("paidCount", staffExpenses.stream().filter(e -> "PAID".equals(e.getStatus())).count());
        expenseSummary.put("totalSubmittedAmount", expSubmittedAmt);
        expenseSummary.put("totalApprovedAmount", expApprovedAmt);
        expenseSummary.put("totalPaidAmount", expPaidAmt);

        List<Map<String, Object>> taskDtos = taskRepository.findByAssignedStaff_IdOrderByCreatedAtDesc(staff.getId()).stream().map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("taskReference", t.getTaskReference());
            m.put("projectId", t.getProject().getId());
            m.put("projectCode", t.getProject().getProjectCode());
            m.put("projectName", t.getProject().getName());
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

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("profile", profileMap);
        response.put("qr", qrMap);
        response.put("totals", totals);
        response.put("assignedProjects", projectDtos);
        response.put("cashCollections", cashDtos);
        response.put("onlineAttributedDonations", onlineDtos);
        response.put("directTransferClaims", directClaimDtos);
        response.put("handovers", handoverDtos);
        response.put("expenseCategories", workforceExpenseService.listCategories(true));
        response.put("expenses", expenseDtos);
        response.put("expenseSummary", expenseSummary);
        response.put("tasks", taskDtos);
        response.put("notifications", notificationService.listForUser(auth.getName()));
        response.put("unreadNotificationCount", notificationService.unreadCountForUser(auth.getName()));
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

    @PostMapping("/expenses")
    public ResponseEntity<Map<String, Object>> submitExpense(
            Authentication auth,
            @Valid @RequestBody StaffExpenseRequest req,
            HttpServletRequest request) {
        ProjectExpense saved = workforceExpenseService.submitOrSaveDraftStaffExpense(
                auth.getName(), req.projectId(), req.title(), req.category(), req.description(),
                req.amount(), req.expenseDate(), req.vendorName(), req.paymentMode(),
                req.transactionReference(), req.notes(),
                req.submitImmediately() == null || req.submitImmediately(),
                getClientIp(request)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", saved.getId(),
                "expenseReference", saved.getExpenseReference(),
                "status", saved.getStatus(),
                "amount", saved.getAmount()
        ));
    }

    @PutMapping("/expenses/{id}")
    public ResponseEntity<Map<String, Object>> updateDraftOrClarifyExpense(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody StaffExpenseRequest req,
            HttpServletRequest request) {
        ProjectExpense saved = workforceExpenseService.updateDraftOrClarifyExpense(
                auth.getName(), id, req.title(), req.category(), req.description(),
                req.amount(), req.expenseDate(), req.vendorName(), req.paymentMode(),
                req.transactionReference(), req.notes(),
                Boolean.TRUE.equals(req.submitImmediately()),
                getClientIp(request)
        );
        return ResponseEntity.ok(Map.of(
                "id", saved.getId(),
                "expenseReference", saved.getExpenseReference(),
                "status", saved.getStatus()
        ));
    }

    @PostMapping(value = "/expenses/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> uploadExpenseAttachment(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            Authentication auth,
            HttpServletRequest request) {
        ExpenseAttachment saved = attachmentService.uploadAttachment(id, file, auth.getName(), false, getClientIp(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", saved.getId(),
                "originalFilename", saved.getOriginalFilename(),
                "contentType", saved.getContentType(),
                "fileSize", saved.getFileSize()
        ));
    }

    @GetMapping("/expenses/{id}/attachments/{attId}")
    public ResponseEntity<byte[]> downloadOwnExpenseAttachment(
            @PathVariable Long id,
            @PathVariable Long attId,
            Authentication auth) {
        ExpenseAttachmentService.LoadedAttachment loaded = attachmentService.loadAuthorizedAttachment(id, attId, auth.getName(), false);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.metadata().getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + loaded.metadata().getOriginalFilename().replace("\"", "") + "\"")
                .body(loaded.bytes());
    }

    @PatchMapping("/tasks/{id}")
    public ResponseEntity<Map<String, Object>> updateOwnTask(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody StaffTaskUpdateRequest req,
            HttpServletRequest request) {
        ProjectTask saved = projectTaskService.updateTaskByStaff(
                id, req.status(), req.completionNotes(), req.evidenceDocRef(), auth.getName(), getClientIp(request)
        );
        return ResponseEntity.ok(Map.of(
                "id", saved.getId(),
                "taskReference", saved.getTaskReference(),
                "status", saved.getStatus()
        ));
    }

    @GetMapping("/notifications")
    public ResponseEntity<Map<String, Object>> getNotifications(Authentication auth) {
        return ResponseEntity.ok(Map.of(
                "unreadCount", notificationService.unreadCountForUser(auth.getName()),
                "items", notificationService.listForUser(auth.getName())
        ));
    }

    @PostMapping("/notifications/{id}/read")
    public ResponseEntity<Map<String, Object>> markNotificationRead(@PathVariable Long id, Authentication auth) {
        WorkforceNotification n = notificationService.markRead(id, auth.getName());
        return ResponseEntity.ok(Map.of("id", n.getId(), "read", n.isRead()));
    }

    @PostMapping("/notifications/read-all")
    public ResponseEntity<Map<String, String>> markAllNotificationsRead(Authentication auth) {
        notificationService.markAllRead(auth.getName());
        return ResponseEntity.ok(Map.of("status", "OK"));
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
