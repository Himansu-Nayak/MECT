package org.mahavirtrust.backend.service.collection;

import org.mahavirtrust.backend.entity.*;
import org.mahavirtrust.backend.repository.*;
import org.mahavirtrust.backend.service.AuditLogService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class WorkforceExpenseService {

    private final StaffProfileRepository staffRepository;
    private final CollectionProjectRepository projectRepository;
    private final ProjectAssignmentRepository assignmentRepository;
    private final ProjectExpenseRepository expenseRepository;
    private final ExpenseCategoryRepository categoryRepository;
    private final ExpenseStatusHistoryRepository historyRepository;
    private final FinancialLedgerEntryRepository ledgerRepository;
    private final CollectionFinancialService financialService;
    private final WorkforceNotificationService notificationService;
    private final AuditLogService auditLogService;

    public WorkforceExpenseService(
            StaffProfileRepository staffRepository,
            CollectionProjectRepository projectRepository,
            ProjectAssignmentRepository assignmentRepository,
            ProjectExpenseRepository expenseRepository,
            ExpenseCategoryRepository categoryRepository,
            ExpenseStatusHistoryRepository historyRepository,
            FinancialLedgerEntryRepository ledgerRepository,
            CollectionFinancialService financialService,
            WorkforceNotificationService notificationService,
            AuditLogService auditLogService) {
        this.staffRepository = staffRepository;
        this.projectRepository = projectRepository;
        this.assignmentRepository = assignmentRepository;
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
        this.historyRepository = historyRepository;
        this.ledgerRepository = ledgerRepository;
        this.financialService = financialService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public ProjectExpense submitOrSaveDraftStaffExpense(
            String staffUsername,
            Long projectId,
            String title,
            String category,
            String description,
            BigDecimal amount,
            LocalDate expenseDate,
            String vendorName,
            String paymentMode,
            String transactionReference,
            String notes,
            boolean submitImmediately,
            String ipAddress) {
        StaffProfile staff = staffRepository.findByAdminUser_Username(staffUsername)
                .orElseThrow(() -> new AccessDeniedException("Authenticated user does not have a staff profile."));
        if (!"ACTIVE".equals(staff.getStatus())) {
            throw new AccessDeniedException("Suspended or inactive staff cannot submit expenses.");
        }
        CollectionProject project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found."));
        if (!"ACTIVE".equals(project.getStatus())) {
            throw new IllegalStateException("Expenses can only be submitted for ACTIVE projects.");
        }
        boolean assigned = assignmentRepository.findByProject_IdAndStaff_Id(projectId, staff.getId())
                .map(ProjectAssignment::isActive)
                .orElse(false);
        if (!assigned) {
            throw new AccessDeniedException("You are not actively assigned to project " + project.getProjectCode());
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Expense amount must be greater than zero.");
        }
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Expense category is required.");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Expense description is required.");
        }

        ProjectExpense expense = new ProjectExpense();
        expense.setExpenseReference("MECT-EXP-" + Year.now().getValue() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        expense.setProject(project);
        expense.setStaff(staff);
        expense.setTitle(title != null && !title.isBlank() ? title.trim() : category.trim());
        expense.setCategory(category.trim());
        expense.setDescription(description.trim());
        expense.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        expense.setExpenseDate(expenseDate != null ? expenseDate : LocalDate.now());
        expense.setVendorName(vendorName != null ? vendorName.trim() : null);
        expense.setPaymentMode(paymentMode != null ? paymentMode.trim() : null);
        expense.setTransactionReference(transactionReference != null ? transactionReference.trim() : null);
        expense.setNotes(notes != null ? notes.trim() : null);
        expense.setSubmittedBy(staffUsername);
        expense.setStatus(submitImmediately ? "PENDING_APPROVAL" : "DRAFT");
        ProjectExpense saved = expenseRepository.save(expense);

        recordHistory(saved, null, saved.getStatus(), staffUsername,
                submitImmediately ? "Submitted project expense" : "Saved expense draft");
        auditLogService.record(staffUsername,
                submitImmediately ? "STAFF_EXPENSE_SUBMITTED" : "STAFF_EXPENSE_DRAFT_SAVED",
                "PROJECT_EXPENSE", saved.getExpenseReference(), ipAddress,
                "Project " + project.getProjectCode() + " INR " + saved.getAmount());

        if (submitImmediately) {
            notificationService.notifyFinanceAndAdmins(
                    staffUsername,
                    "EXPENSE_SUBMITTED",
                    "New Staff Expense " + saved.getExpenseReference(),
                    staff.getAdminUser().getFullName() + " (" + staff.getStaffCode() + ") submitted INR " + saved.getAmount() + " for " + project.getProjectCode(),
                    "PROJECT_EXPENSE",
                    saved.getExpenseReference()
            );
        }
        return saved;
    }

    @Transactional
    public ProjectExpense updateDraftOrClarifyExpense(
            String staffUsername,
            Long expenseId,
            String title,
            String category,
            String description,
            BigDecimal amount,
            LocalDate expenseDate,
            String vendorName,
            String paymentMode,
            String transactionReference,
            String notes,
            boolean submitNow,
            String ipAddress) {
        StaffProfile staff = staffRepository.findByAdminUser_Username(staffUsername)
                .orElseThrow(() -> new AccessDeniedException("Staff profile not found."));
        ProjectExpense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new IllegalArgumentException("Expense not found."));
        if (expense.getStaff() == null || !expense.getStaff().getId().equals(staff.getId())) {
            throw new AccessDeniedException("You cannot modify another staff member's expense.");
        }
        if (!Set.of("DRAFT", "NEEDS_INFORMATION").contains(expense.getStatus())) {
            throw new IllegalStateException("Submitted or processed expenses cannot be modified (" + expense.getStatus() + ").");
        }
        String prevStatus = expense.getStatus();
        if (title != null && !title.isBlank()) expense.setTitle(title.trim());
        if (category != null && !category.isBlank()) expense.setCategory(category.trim());
        if (description != null && !description.isBlank()) expense.setDescription(description.trim());
        if (amount != null && amount.compareTo(BigDecimal.ZERO) > 0) expense.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        if (expenseDate != null) expense.setExpenseDate(expenseDate);
        if (vendorName != null) expense.setVendorName(vendorName.trim());
        if (paymentMode != null) expense.setPaymentMode(paymentMode.trim());
        if (transactionReference != null) expense.setTransactionReference(transactionReference.trim());
        if (notes != null) expense.setNotes(notes.trim());
        if (submitNow) {
            expense.setStatus("PENDING_APPROVAL");
        }
        ProjectExpense saved = expenseRepository.save(expense);
        recordHistory(saved, prevStatus, saved.getStatus(), staffUsername,
                submitNow ? "Resubmitted expense for approval" : "Updated draft");
        auditLogService.record(staffUsername, "STAFF_EXPENSE_UPDATED", "PROJECT_EXPENSE",
                saved.getExpenseReference(), ipAddress, prevStatus + " -> " + saved.getStatus());
        if (submitNow) {
            notificationService.notifyFinanceAndAdmins(
                    staffUsername,
                    "EXPENSE_SUBMITTED",
                    "Expense Resubmitted " + saved.getExpenseReference(),
                    staff.getAdminUser().getFullName() + " resubmitted " + saved.getExpenseReference() + " (INR " + saved.getAmount() + ").",
                    "PROJECT_EXPENSE",
                    saved.getExpenseReference()
            );
        }
        return saved;
    }

    @Transactional
    public ProjectExpense requestClarification(Long expenseId, String clarificationNotes, String reviewerUsername, String ipAddress) {
        ProjectExpense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new IllegalArgumentException("Expense not found."));
        if (expense.getSubmittedBy().equalsIgnoreCase(reviewerUsername)
                || (expense.getStaff() != null && expense.getStaff().getAdminUser().getUsername().equalsIgnoreCase(reviewerUsername))) {
            throw new AccessDeniedException("Expense submitter cannot review their own expense.");
        }
        if (!"PENDING_APPROVAL".equals(expense.getStatus())) {
            throw new IllegalStateException("Clarification can only be requested for PENDING_APPROVAL expenses.");
        }
        if (clarificationNotes == null || clarificationNotes.isBlank()) {
            throw new IllegalArgumentException("Clarification notes are required.");
        }
        expense.setStatus("NEEDS_INFORMATION");
        expense.setClarificationNotes(clarificationNotes.trim());
        ProjectExpense saved = expenseRepository.save(expense);
        recordHistory(saved, "PENDING_APPROVAL", "NEEDS_INFORMATION", reviewerUsername, clarificationNotes.trim());
        auditLogService.record(reviewerUsername, "EXPENSE_CLARIFICATION_REQUESTED", "PROJECT_EXPENSE",
                saved.getExpenseReference(), ipAddress, clarificationNotes.trim());
        if (saved.getStaff() != null) {
            notificationService.notifyUser(
                    saved.getStaff().getAdminUser().getUsername(),
                    saved.getStaff().getAdminUser().getRole().name(),
                    "EXPENSE_NEEDS_INFO",
                    "Clarification Requested: " + saved.getExpenseReference(),
                    clarificationNotes.trim(),
                    "PROJECT_EXPENSE",
                    saved.getExpenseReference()
            );
        }
        return saved;
    }

    @Transactional
    public ProjectExpense decideExpenseWithHistory(
            Long expenseId,
            boolean approved,
            String paymentReference,
            String rejectionReason,
            String approverUsername,
            String ipAddress) {
        if (!approved && (rejectionReason == null || rejectionReason.isBlank())) {
            throw new IllegalArgumentException("Rejection reason is required.");
        }
        ProjectExpense saved = financialService.approveOrRejectExpense(
                expenseId, approved, paymentReference, rejectionReason, approverUsername, ipAddress);
        recordHistory(saved, "PENDING_APPROVAL", saved.getStatus(), approverUsername,
                approved ? "Approved expense" : rejectionReason.trim());
        if (saved.getStaff() != null) {
            notificationService.notifyUser(
                    saved.getStaff().getAdminUser().getUsername(),
                    saved.getStaff().getAdminUser().getRole().name(),
                    approved ? "EXPENSE_APPROVED" : "EXPENSE_REJECTED",
                    (approved ? "Expense Approved: " : "Expense Rejected: ") + saved.getExpenseReference(),
                    approved ? ("Your expense " + saved.getExpenseReference() + " (INR " + saved.getAmount() + ") was approved.")
                            : ("Rejected: " + rejectionReason.trim()),
                    "PROJECT_EXPENSE",
                    saved.getExpenseReference()
            );
        }
        return saved;
    }

    @Transactional
    public ProjectExpense markExpensePaid(Long expenseId, String paymentReference, String financeUsername, String ipAddress) {
        ProjectExpense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new IllegalArgumentException("Expense not found."));
        if ("PAID".equals(expense.getStatus())) {
            throw new IllegalStateException("Expense is already marked as PAID.");
        }
        if (!"APPROVED".equals(expense.getStatus())) {
            throw new IllegalStateException("Only APPROVED expenses can be disbursed (" + expense.getStatus() + ").");
        }
        if (paymentReference == null || paymentReference.isBlank()) {
            throw new IllegalArgumentException("Payment reference is required to mark expense as paid.");
        }
        if (expense.getSubmittedBy().equalsIgnoreCase(financeUsername)
                || (expense.getStaff() != null && expense.getStaff().getAdminUser().getUsername().equalsIgnoreCase(financeUsername))) {
            throw new AccessDeniedException("Expense submitter cannot disburse their own expense.");
        }

        expense.setStatus("PAID");
        expense.setPaymentReference(paymentReference.trim());
        expense.setPaidBy(financeUsername);
        expense.setPaidAt(Instant.now());
        ProjectExpense saved = expenseRepository.save(expense);

        // Record immutable EXPENSE_PAID ledger event idempotently
        boolean alreadyPosted = ledgerRepository.findAllByOrderByCreatedAtDesc().stream()
                .anyMatch(l -> "EXPENSE_PAID".equals(l.getEventType())
                        && l.getExpense() != null && l.getExpense().getId().equals(saved.getId()));
        if (!alreadyPosted) {
            FinancialLedgerEntry entry = new FinancialLedgerEntry();
            entry.setEntryReference("MECT-LDG-" + Year.now().getValue() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            entry.setEventType("EXPENSE_PAID");
            entry.setAmount(saved.getAmount());
            entry.setCurrency(saved.getCurrency());
            entry.setSourceAccount("TRUST_BANK_ACCOUNT");
            entry.setDestinationAccount("STAFF_REIMBURSEMENT_OR_VENDOR");
            entry.setProject(saved.getProject());
            entry.setStaff(saved.getStaff());
            entry.setExpense(saved);
            entry.setActorUsername(financeUsername);
            entry.setNotes("Disbursed expense " + saved.getExpenseReference() + " ref=" + saved.getPaymentReference());
            ledgerRepository.save(entry);
        }

        recordHistory(saved, "APPROVED", "PAID", financeUsername, "Paid ref=" + saved.getPaymentReference());
        auditLogService.record(financeUsername, "EXPENSE_PAID", "PROJECT_EXPENSE",
                saved.getExpenseReference(), ipAddress, "Paid INR " + saved.getAmount() + " ref=" + saved.getPaymentReference());
        if (saved.getStaff() != null) {
            notificationService.notifyUser(
                    saved.getStaff().getAdminUser().getUsername(),
                    saved.getStaff().getAdminUser().getRole().name(),
                    "EXPENSE_PAID",
                    "Expense Paid: " + saved.getExpenseReference(),
                    "Payment of INR " + saved.getAmount() + " recorded (Ref: " + saved.getPaymentReference() + ").",
                    "PROJECT_EXPENSE",
                    saved.getExpenseReference()
            );
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<ExpenseCategory> listCategories(boolean activeOnly) {
        return activeOnly ? categoryRepository.findByActiveTrueOrderByNameAsc()
                : categoryRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public ExpenseCategory createCategory(String name, String description, String actorUsername, String ipAddress) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Category name is required.");
        }
        String trimmed = name.trim();
        if (categoryRepository.findByNameIgnoreCase(trimmed).isPresent()) {
            throw new org.mahavirtrust.backend.exception.DuplicateResourceException("Category already exists: " + trimmed);
        }
        ExpenseCategory c = new ExpenseCategory();
        c.setName(trimmed);
        c.setDescription(description != null ? description.trim() : null);
        c.setActive(true);
        ExpenseCategory saved = categoryRepository.save(c);
        auditLogService.record(actorUsername, "EXPENSE_CATEGORY_CREATED", "EXPENSE_CATEGORY",
                String.valueOf(saved.getId()), ipAddress, saved.getName());
        return saved;
    }

    private void recordHistory(ProjectExpense expense, String fromStatus, String toStatus, String actor, String notes) {
        ExpenseStatusHistory h = new ExpenseStatusHistory();
        h.setExpense(expense);
        h.setFromStatus(fromStatus);
        h.setToStatus(toStatus);
        h.setActorUsername(actor);
        h.setNotes(notes);
        historyRepository.save(h);
    }
}
