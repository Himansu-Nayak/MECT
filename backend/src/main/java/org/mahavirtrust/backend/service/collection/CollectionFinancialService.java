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
import java.util.*;

@Service
public class CollectionFinancialService {

    private final StaffProfileRepository staffRepository;
    private final CollectionProjectRepository projectRepository;
    private final ProjectAssignmentRepository assignmentRepository;
    private final CashCollectionRepository cashCollectionRepository;
    private final CashHandoverRepository handoverRepository;
    private final CashHandoverItemRepository handoverItemRepository;
    private final ProjectExpenseRepository expenseRepository;
    private final BankDepositRepository depositRepository;
    private final FinancialLedgerEntryRepository ledgerRepository;
    private final DonationRepository donationRepository;
    private final PaymentRepository paymentRepository;
    private final AuditLogService auditLogService;

    public CollectionFinancialService(
            StaffProfileRepository staffRepository,
            CollectionProjectRepository projectRepository,
            ProjectAssignmentRepository assignmentRepository,
            CashCollectionRepository cashCollectionRepository,
            CashHandoverRepository handoverRepository,
            CashHandoverItemRepository handoverItemRepository,
            ProjectExpenseRepository expenseRepository,
            BankDepositRepository depositRepository,
            FinancialLedgerEntryRepository ledgerRepository,
            DonationRepository donationRepository,
            PaymentRepository paymentRepository,
            AuditLogService auditLogService) {
        this.staffRepository = staffRepository;
        this.projectRepository = projectRepository;
        this.assignmentRepository = assignmentRepository;
        this.cashCollectionRepository = cashCollectionRepository;
        this.handoverRepository = handoverRepository;
        this.handoverItemRepository = handoverItemRepository;
        this.expenseRepository = expenseRepository;
        this.depositRepository = depositRepository;
        this.ledgerRepository = ledgerRepository;
        this.donationRepository = donationRepository;
        this.paymentRepository = paymentRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public CashCollection recordCashCollection(
            String staffUsername,
            Long projectId,
            String donorName,
            String donorPhone,
            String donorEmail,
            String donorAddress,
            BigDecimal amount,
            LocalDate collectionDate,
            String notes,
            boolean submitImmediately,
            String ipAddress) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Collection amount must be greater than zero.");
        }
        StaffProfile staff = staffRepository.findByAdminUser_Username(staffUsername)
                .orElseThrow(() -> new IllegalStateException("Staff profile not found for user: " + staffUsername));
        if (!"ACTIVE".equals(staff.getStatus())) {
            throw new IllegalStateException("Suspended or inactive staff cannot record new collections.");
        }
        CollectionProject project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found."));
        if (!"ACTIVE".equals(project.getStatus())) {
            throw new IllegalStateException("Cannot record donations for non-active project: " + project.getStatus());
        }
        boolean isAssigned = assignmentRepository.findByProject_IdAndStaff_Id(project.getId(), staff.getId())
                .map(ProjectAssignment::isActive)
                .orElse(false);
        if (!isAssigned) {
            throw new AccessDeniedException("Staff is not assigned to project " + project.getProjectCode());
        }

        CashCollection cc = new CashCollection();
        cc.setCollectionReference("MECT-CSH-" + Year.now().getValue() + "-" + randomSuffix());
        cc.setStaff(staff);
        cc.setProject(project);
        cc.setDonorName(donorName.trim());
        cc.setDonorPhone(donorPhone != null ? donorPhone.trim() : null);
        cc.setDonorEmail(donorEmail != null ? donorEmail.trim() : null);
        cc.setDonorAddress(donorAddress != null ? donorAddress.trim() : null);
        cc.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        cc.setCurrency("INR");
        cc.setCollectionDate(collectionDate != null ? collectionDate : LocalDate.now());
        cc.setNotes(notes);
        cc.setStatus(submitImmediately ? "SUBMITTED" : "RECORDED");
        CashCollection saved = cashCollectionRepository.save(cc);

        auditLogService.record(staffUsername, "CASH_COLLECTION_RECORDED", "CASH_COLLECTION",
                saved.getCollectionReference(), ipAddress,
                "Recorded INR " + saved.getAmount() + " for project " + project.getProjectCode());
        return saved;
    }

    @Transactional
    public CashCollection verifyCashCollection(
            Long collectionId,
            boolean approved,
            String reason,
            String verifierUsername,
            String ipAddress) {

        CashCollection cc = cashCollectionRepository.findById(collectionId)
                .orElseThrow(() -> new IllegalArgumentException("Cash collection not found."));
        String ownerUsername = cc.getStaff().getAdminUser().getUsername();
        if (ownerUsername.equalsIgnoreCase(verifierUsername)) {
            throw new AccessDeniedException("Staff cannot verify or approve their own cash collection.");
        }
        if ("VERIFIED".equals(cc.getStatus()) || "REJECTED".equals(cc.getStatus())) {
            throw new IllegalStateException("Cash collection is already finalized: " + cc.getStatus());
        }

        if (approved) {
            if (!handoverItemRepository.existsByCashCollection_Id(cc.getId())) {
                throw new IllegalStateException("Cash collection must be submitted in a cash handover before verification.");
            }
            boolean hasDisputedOrUnreceivedHandover = handoverRepository.findByStaff_IdOrderByCreatedAtDesc(cc.getStaff().getId())
                    .stream()
                    .filter(h -> handoverItemRepository.findByHandover_Id(h.getId()).stream()
                            .anyMatch(item -> item.getCashCollection().getId().equals(cc.getId())))
                    .anyMatch(h -> !"RECEIVED".equals(h.getStatus()) && !"RECONCILED".equals(h.getStatus()));
            if (hasDisputedOrUnreceivedHandover) {
                throw new IllegalStateException("Cash collection belongs to a handover that is not yet RECEIVED or RECONCILED.");
            }
            cc.setStatus("VERIFIED");
            cc.setVerifiedBy(verifierUsername);
            cc.setVerifiedAt(Instant.now());
            if (cc.getReceiptNumber() == null) {
                cc.setReceiptNumber("MECT-CR-" + Year.now().getValue() + "-" + randomSuffix());
            }
            CashCollection saved = cashCollectionRepository.save(cc);
            postLedgerEntryIfAbsentForCash(saved, verifierUsername);
            auditLogService.record(verifierUsername, "CASH_COLLECTION_VERIFIED", "CASH_COLLECTION",
                    saved.getCollectionReference(), ipAddress,
                    "Verified INR " + saved.getAmount() + " receipt=" + saved.getReceiptNumber());
            return saved;
        } else {
            cc.setStatus("REJECTED");
            cc.setVerifiedBy(verifierUsername);
            cc.setVerifiedAt(Instant.now());
            cc.setRejectionReason(reason != null ? reason.trim() : "Rejected during verification");
            CashCollection saved = cashCollectionRepository.save(cc);
            auditLogService.record(verifierUsername, "CASH_COLLECTION_REJECTED", "CASH_COLLECTION",
                    saved.getCollectionReference(), ipAddress, saved.getRejectionReason());
            return saved;
        }
    }

    @Transactional
    public CashHandover submitHandover(
            String staffUsername,
            List<Long> cashCollectionIds,
            String ipAddress) {

        if (cashCollectionIds == null || cashCollectionIds.isEmpty()) {
            throw new IllegalArgumentException("At least one cash collection must be included in a handover.");
        }
        StaffProfile staff = staffRepository.findByAdminUser_Username(staffUsername)
                .orElseThrow(() -> new IllegalStateException("Staff profile not found."));

        List<CashCollection> items = new ArrayList<>();
        BigDecimal expected = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (Long cid : cashCollectionIds) {
            CashCollection cc = cashCollectionRepository.findById(cid)
                    .orElseThrow(() -> new IllegalArgumentException("Cash collection not found: " + cid));
            if (!cc.getStaff().getId().equals(staff.getId())) {
                throw new AccessDeniedException("Cannot include another staff member's cash collection in handover.");
            }
            if (handoverItemRepository.existsByCashCollection_Id(cc.getId())) {
                throw new IllegalStateException("Cash collection already assigned to a handover: " + cc.getCollectionReference());
            }
            if (!"RECORDED".equals(cc.getStatus()) && !"SUBMITTED".equals(cc.getStatus())) {
                throw new IllegalStateException("Cash collection status ineligible for handover: " + cc.getStatus());
            }
            expected = expected.add(cc.getAmount());
            items.add(cc);
        }

        CashHandover handover = new CashHandover();
        handover.setHandoverReference("MECT-HND-" + Year.now().getValue() + "-" + randomSuffix());
        handover.setStaff(staff);
        handover.setExpectedAmount(expected);
        handover.setStatus("SUBMITTED");
        handover.setSubmittedAt(Instant.now());
        CashHandover savedHandover = handoverRepository.save(handover);

        for (CashCollection cc : items) {
            CashHandoverItem hi = new CashHandoverItem();
            hi.setHandover(savedHandover);
            hi.setCashCollection(cc);
            hi.setAmount(cc.getAmount());
            handoverItemRepository.save(hi);

            cc.setStatus("UNDER_VERIFICATION");
            cashCollectionRepository.save(cc);
        }

        auditLogService.record(staffUsername, "CASH_HANDOVER_SUBMITTED", "CASH_HANDOVER",
                savedHandover.getHandoverReference(), ipAddress,
                "Submitted " + items.size() + " items totaling INR " + expected);
        return savedHandover;
    }

    @Transactional
    public CashHandover receiveHandover(
            Long handoverId,
            BigDecimal physicallyReceivedAmount,
            String notes,
            String receiverUsername,
            String ipAddress) {

        if (physicallyReceivedAmount == null || physicallyReceivedAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Received amount cannot be negative.");
        }
        CashHandover handover = handoverRepository.findById(handoverId)
                .orElseThrow(() -> new IllegalArgumentException("Cash handover not found."));
        String submitterUsername = handover.getStaff().getAdminUser().getUsername();
        if (submitterUsername.equalsIgnoreCase(receiverUsername)) {
            throw new AccessDeniedException("Submitting staff cannot confirm receipt of their own cash handover.");
        }
        if (!"SUBMITTED".equals(handover.getStatus())) {
            throw new IllegalStateException("Handover is not in SUBMITTED state: " + handover.getStatus());
        }

        BigDecimal received = physicallyReceivedAmount.setScale(2, RoundingMode.HALF_UP);
        BigDecimal discrepancy = handover.getExpectedAmount().subtract(received).setScale(2, RoundingMode.HALF_UP);
        handover.setReceivedAmount(received);
        handover.setDiscrepancyAmount(discrepancy);
        handover.setDiscrepancyNotes(notes);
        handover.setReceivedBy(receiverUsername);
        handover.setReceivedAt(Instant.now());
        handover.setStatus(discrepancy.compareTo(BigDecimal.ZERO) == 0 ? "RECEIVED" : "DISPUTED");
        CashHandover saved = handoverRepository.save(handover);

        if ("RECEIVED".equals(saved.getStatus())) {
            for (CashHandoverItem item : handoverItemRepository.findByHandover_Id(saved.getId())) {
                CashCollection cc = item.getCashCollection();
                if (!"VERIFIED".equals(cc.getStatus())) {
                    cc.setStatus("VERIFIED");
                    cc.setVerifiedBy(receiverUsername);
                    cc.setVerifiedAt(Instant.now());
                    if (cc.getReceiptNumber() == null) {
                        cc.setReceiptNumber("MECT-CR-" + Year.now().getValue() + "-" + randomSuffix());
                    }
                    cashCollectionRepository.save(cc);
                    postLedgerEntryIfAbsentForCash(cc, receiverUsername);
                }
            }
        }

        postLedgerEntry("CASH_HANDOVER_RECEIVED", received, "STAFF_CASH_CUSTODY", "TRUST_TREASURY_CASH",
                null, saved.getStaff(), null, null, null, null, receiverUsername,
                "Handover " + saved.getHandoverReference() + " status=" + saved.getStatus());

        auditLogService.record(receiverUsername, "CASH_HANDOVER_PROCESSED", "CASH_HANDOVER",
                saved.getHandoverReference(), ipAddress,
                "Expected=" + saved.getExpectedAmount() + " Received=" + received + " Status=" + saved.getStatus());
        return saved;
    }

    @Transactional
    public CashHandover resolveDisputedHandover(Long handoverId, String resolutionNotes, String actorUsername, String ipAddress) {
        CashHandover handover = handoverRepository.findById(handoverId)
                .orElseThrow(() -> new IllegalArgumentException("Handover not found."));
        if (handover.getStaff().getAdminUser().getUsername().equalsIgnoreCase(actorUsername)) {
            throw new AccessDeniedException("Submitting staff cannot reconcile their own disputed cash handover.");
        }
        if (!"DISPUTED".equals(handover.getStatus())) {
            throw new IllegalStateException("Only DISPUTED handovers can be reconciled.");
        }
        handover.setStatus("RECONCILED");
        handover.setResolutionNotes(resolutionNotes);
        CashHandover saved = handoverRepository.save(handover);
        auditLogService.record(actorUsername, "CASH_HANDOVER_RECONCILED", "CASH_HANDOVER",
                saved.getHandoverReference(), ipAddress, resolutionNotes);
        return saved;
    }

    @Transactional
    public ProjectExpense submitExpense(
            Long projectId,
            String category,
            String description,
            BigDecimal amount,
            LocalDate expenseDate,
            String supportingDocRef,
            String submitterUsername,
            String ipAddress) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Expense amount must be greater than zero.");
        }
        CollectionProject project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found."));

        ProjectExpense expense = new ProjectExpense();
        expense.setExpenseReference("MECT-EXP-" + Year.now().getValue() + "-" + randomSuffix());
        expense.setProject(project);
        expense.setCategory(category.trim());
        expense.setDescription(description.trim());
        expense.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        expense.setExpenseDate(expenseDate != null ? expenseDate : LocalDate.now());
        expense.setSupportingDocRef(supportingDocRef);
        expense.setSubmittedBy(submitterUsername);
        expense.setStatus("PENDING_APPROVAL");
        ProjectExpense saved = expenseRepository.save(expense);

        auditLogService.record(submitterUsername, "EXPENSE_SUBMITTED", "PROJECT_EXPENSE",
                saved.getExpenseReference(), ipAddress, "Submitted INR " + saved.getAmount());
        return saved;
    }

    @Transactional
    public ProjectExpense approveOrRejectExpense(
            Long expenseId,
            boolean approved,
            String paymentReference,
            String rejectionReason,
            String approverUsername,
            String ipAddress) {

        ProjectExpense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new IllegalArgumentException("Expense not found."));
        if (expense.getSubmittedBy().equalsIgnoreCase(approverUsername)
                || (expense.getStaff() != null && expense.getStaff().getAdminUser().getUsername().equalsIgnoreCase(approverUsername))) {
            throw new AccessDeniedException("Expense submitter cannot approve their own expense.");
        }
        if (!"PENDING_APPROVAL".equals(expense.getStatus())) {
            throw new IllegalStateException("Expense is already processed: " + expense.getStatus());
        }

        if (approved) {
            projectRepository.findByIdForUpdate(expense.getProject().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Project not found."));
            BigDecimal availableBalance = (BigDecimal) getProjectFinancialSummary(expense.getProject().getId())
                    .get("availableProjectBalance");
            if (expense.getAmount().compareTo(availableBalance) > 0) {
                throw new IllegalStateException("Approved expense exceeds available project balance: INR " + availableBalance);
            }
            expense.setStatus("APPROVED");
            expense.setApprovedBy(approverUsername);
            expense.setApprovedAt(Instant.now());
            expense.setPaymentReference(paymentReference);
            ProjectExpense saved = expenseRepository.save(expense);
            postLedgerEntry("EXPENSE_APPROVED", saved.getAmount(), "PROJECT_FUND", "PROJECT_EXPENSE_DISBURSAL",
                    saved.getProject(), null, null, null, saved, null, approverUsername,
                    "Approved expense " + saved.getExpenseReference());
            auditLogService.record(approverUsername, "EXPENSE_APPROVED", "PROJECT_EXPENSE",
                    saved.getExpenseReference(), ipAddress, "Approved INR " + saved.getAmount());
            return saved;
        } else {
            expense.setStatus("REJECTED");
            expense.setApprovedBy(approverUsername);
            expense.setApprovedAt(Instant.now());
            expense.setRejectionReason(rejectionReason);
            ProjectExpense saved = expenseRepository.save(expense);
            auditLogService.record(approverUsername, "EXPENSE_REJECTED", "PROJECT_EXPENSE",
                    saved.getExpenseReference(), ipAddress, rejectionReason);
            return saved;
        }
    }

    @Transactional
    public BankDeposit recordBankDeposit(
            Long projectId,
            Long handoverId,
            BigDecimal amount,
            String bankAccountLabel,
            String bankReference,
            LocalDate depositDate,
            String notes,
            String actorUsername,
            String ipAddress) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Deposit amount must be greater than zero.");
        }
        BankDeposit deposit = new BankDeposit();
        deposit.setDepositReference("MECT-DEP-" + Year.now().getValue() + "-" + randomSuffix());
        if (projectId != null) {
            deposit.setProject(projectRepository.findById(projectId).orElse(null));
        }
        if (handoverId != null) {
            deposit.setHandover(handoverRepository.findById(handoverId).orElse(null));
        }
        deposit.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        deposit.setBankAccountLabel(bankAccountLabel.trim());
        deposit.setBankReference(bankReference.trim());
        deposit.setDepositDate(depositDate != null ? depositDate : LocalDate.now());
        deposit.setDepositedBy(actorUsername);
        deposit.setNotes(notes);
        BankDeposit saved = depositRepository.save(deposit);

        postLedgerEntry("BANK_DEPOSIT", saved.getAmount(), "TRUST_TREASURY_CASH", "TRUST_BANK_ACCOUNT",
                saved.getProject(), null, null, null, null, saved, actorUsername,
                "Bank deposit ref=" + saved.getBankReference());

        auditLogService.record(actorUsername, "BANK_DEPOSIT_RECORDED", "BANK_DEPOSIT",
                saved.getDepositReference(), ipAddress, "Deposited INR " + saved.getAmount());
        return saved;
    }

    @Transactional
    public BankDeposit reconcileBankDeposit(Long depositId, String actorUsername, String ipAddress) {
        BankDeposit deposit = depositRepository.findById(depositId)
                .orElseThrow(() -> new IllegalArgumentException("Bank deposit not found."));
        deposit.setReconciled(true);
        deposit.setReconciledBy(actorUsername);
        deposit.setReconciledAt(Instant.now());
        BankDeposit saved = depositRepository.save(deposit);
        auditLogService.record(actorUsername, "BANK_DEPOSIT_RECONCILED", "BANK_DEPOSIT",
                saved.getDepositReference(), ipAddress, "Reconciled deposit " + saved.getBankReference());
        return saved;
    }

    @Transactional
    public void recordVerifiedOnlineDonationToLedger(Donation donation, String actor) {
        if (donation == null || !"SUCCESSFUL".equals(donation.getStatus())) {
            return;
        }
        if (ledgerRepository.existsByEventTypeAndDonation_Id("ONLINE_DONATION_VERIFIED", donation.getId())) {
            return;
        }
        postLedgerEntry("ONLINE_DONATION_VERIFIED", donation.getAmount(), "PAYMENT_GATEWAY", "TRUST_BANK_ACCOUNT",
                donation.getCollectionProject(), donation.getStaff(), donation, null, null, null,
                actor != null ? actor : "GATEWAY_WEBHOOK",
                "Verified online donation " + donation.getDonationReference());
    }

    @Transactional
    public void recordRefundToLedger(Donation donation, BigDecimal refundedAmount, String refundReference, String actor) {
        if (donation == null || refundedAmount == null || refundedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        String safeRef = (refundReference != null && !refundReference.isBlank()) ? refundReference.trim() : donation.getDonationReference();
        String refMarker = "[ref:" + safeRef + "]";
        if (ledgerRepository.existsByEventTypeAndDonation_IdAndNotesContaining("ONLINE_DONATION_REFUNDED", donation.getId(), refMarker)) {
            return;
        }
        postLedgerEntry("ONLINE_DONATION_REFUNDED", refundedAmount, "TRUST_BANK_ACCOUNT", "DONOR_REFUND",
                donation.getCollectionProject(), donation.getStaff(), donation, null, null, null,
                actor != null ? actor : "GATEWAY_WEBHOOK",
                "Refund for online donation " + donation.getDonationReference() + " " + refMarker);
    }

    public BigDecimal netOnlineDonationAmount(Donation d) {
        if (d == null) {
            return BigDecimal.ZERO;
        }
        if ("SUCCESSFUL".equals(d.getStatus())) {
            return d.getAmount();
        }
        if ("PARTIALLY_REFUNDED".equals(d.getStatus())) {
            BigDecimal refunded = paymentRepository.findTopByDonationIdOrderByCreatedAtDesc(d.getId())
                    .map(Payment::getRefundedAmount)
                    .orElse(BigDecimal.ZERO);
            BigDecimal net = d.getAmount().subtract(refunded);
            return net.compareTo(BigDecimal.ZERO) > 0 ? net : BigDecimal.ZERO;
        }
        return BigDecimal.ZERO;
    }

    public Map<String, Object> getProjectFinancialSummary(Long projectId) {
        CollectionProject project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found."));
        List<Donation> onlineDonations = donationRepository.findByCollectionProject_IdOrderByCreatedAtDesc(projectId);
        List<CashCollection> cashCollections = cashCollectionRepository.findByProject_IdOrderByCreatedAtDesc(projectId);
        List<ProjectExpense> expenses = expenseRepository.findByProject_IdOrderByCreatedAtDesc(projectId);

        BigDecimal onlineVerified = onlineDonations.stream()
                .map(this::netOnlineDonationAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal cashVerified = cashCollections.stream()
                .filter(c -> "VERIFIED".equals(c.getStatus()))
                .map(CashCollection::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal cashPending = cashCollections.stream()
                .filter(c -> Set.of("RECORDED", "SUBMITTED", "UNDER_VERIFICATION").contains(c.getStatus()))
                .map(CashCollection::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal approvedExpenses = expenses.stream()
                .filter(e -> Set.of("APPROVED", "PAID").contains(e.getStatus()))
                .map(ProjectExpense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal paidExpenses = expenses.stream()
                .filter(e -> "PAID".equals(e.getStatus()))
                .map(ProjectExpense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal approvedUnpaidExpenses = expenses.stream()
                .filter(e -> "APPROVED".equals(e.getStatus()))
                .map(ProjectExpense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal pendingExpenses = expenses.stream()
                .filter(e -> "PENDING_APPROVAL".equals(e.getStatus()))
                .map(ProjectExpense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal pendingOnlineClaims = onlineDonations.stream()
                .filter(d -> "PENDING_VERIFICATION".equals(d.getStatus()))
                .map(Donation::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal refundsTotal = onlineDonations.stream()
                .map(d -> paymentRepository.findTopByDonationIdOrderByCreatedAtDesc(d.getId())
                        .map(Payment::getRefundedAmount)
                        .orElse(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<BankDeposit> projectDeposits = depositRepository.findAll().stream()
                .filter(dep -> dep.getProject() != null && dep.getProject().getId().equals(projectId))
                .toList();
        BigDecimal bankDeposited = projectDeposits.stream()
                .map(BankDeposit::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal bankReconciled = projectDeposits.stream()
                .filter(BankDeposit::isReconciled)
                .map(BankDeposit::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalVerified = onlineVerified.add(cashVerified);
        BigDecimal availableBalance = totalVerified.subtract(approvedExpenses);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("projectId", project.getId());
        summary.put("projectCode", project.getProjectCode());
        summary.put("projectName", project.getName());
        summary.put("status", project.getStatus());
        summary.put("fundingTarget", project.getFundingTarget());
        summary.put("onlineVerifiedTotal", onlineVerified);
        summary.put("cashVerifiedTotal", cashVerified);
        summary.put("cashPendingVerificationTotal", cashPending);
        summary.put("pendingOnlineClaimsTotal", pendingOnlineClaims);
        summary.put("refundsTotal", refundsTotal);
        summary.put("bankDepositedTotal", bankDeposited);
        summary.put("bankReconciledTotal", bankReconciled);
        summary.put("totalVerifiedDonations", totalVerified);
        summary.put("approvedExpensesTotal", approvedExpenses);
        summary.put("paidExpensesTotal", paidExpenses);
        summary.put("approvedUnpaidExpensesTotal", approvedUnpaidExpenses);
        summary.put("pendingExpensesTotal", pendingExpenses);
        summary.put("availableProjectBalance", availableBalance);
        return summary;
    }

    public Map<String, Object> getOrganisationFinancialSummary() {
        List<Donation> allDonations = donationRepository.findAll();
        List<CashCollection> allCash = cashCollectionRepository.findAll();
        List<CashHandover> allHandovers = handoverRepository.findAll();
        List<BankDeposit> allDeposits = depositRepository.findAll();
        List<ProjectExpense> allExpenses = expenseRepository.findAll();

        BigDecimal onlineVerified = allDonations.stream()
                .map(this::netOnlineDonationAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal cashRecordedPending = allCash.stream()
                .filter(c -> Set.of("RECORDED", "SUBMITTED", "UNDER_VERIFICATION").contains(c.getStatus()))
                .map(CashCollection::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal cashVerified = allCash.stream()
                .filter(c -> "VERIFIED".equals(c.getStatus()))
                .map(CashCollection::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal physicallyReceived = allHandovers.stream()
                .filter(h -> h.getReceivedAmount() != null)
                .map(CashHandover::getReceivedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal bankDeposited = allDeposits.stream()
                .map(BankDeposit::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal bankReconciled = allDeposits.stream()
                .filter(BankDeposit::isReconciled)
                .map(BankDeposit::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal approvedExpenses = allExpenses.stream()
                .filter(e -> Set.of("APPROVED", "PAID").contains(e.getStatus()))
                .map(ProjectExpense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal paidExpenses = allExpenses.stream()
                .filter(e -> "PAID".equals(e.getStatus()))
                .map(ProjectExpense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalVerified = onlineVerified.add(cashVerified);

        BigDecimal pendingOnlineClaims = allDonations.stream()
                .filter(d -> "PENDING_VERIFICATION".equals(d.getStatus()))
                .map(Donation::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal cashHandoverPending = allHandovers.stream()
                .filter(h -> "SUBMITTED".equals(h.getStatus()))
                .map(CashHandover::getExpectedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal refundsTotal = allDonations.stream()
                .map(d -> paymentRepository.findTopByDonationIdOrderByCreatedAtDesc(d.getId())
                        .map(Payment::getRefundedAmount)
                        .orElse(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("onlineVerifiedTotal", onlineVerified);
        summary.put("pendingOnlineClaimsTotal", pendingOnlineClaims);
        summary.put("cashRecordedPendingTotal", cashRecordedPending);
        summary.put("cashHandoverPendingTotal", cashHandoverPending);
        summary.put("cashVerifiedTotal", cashVerified);
        summary.put("refundsTotal", refundsTotal);
        summary.put("totalVerifiedDonations", totalVerified);
        summary.put("physicallyReceivedCashTotal", physicallyReceived);
        summary.put("cashBankDepositedTotal", bankDeposited);
        summary.put("cashBankReconciledTotal", bankReconciled);
        summary.put("approvedExpensesTotal", approvedExpenses);
        summary.put("paidExpensesTotal", paidExpenses);
        summary.put("availableNetBalance", totalVerified.subtract(approvedExpenses));
        summary.put("activeStaffCount", staffRepository.countByStatus("ACTIVE"));
        summary.put("activeProjectCount", projectRepository.countByStatus("ACTIVE"));
        return summary;
    }

    public String exportLedgerCsv() {
        return exportFilteredLedgerCsv(null, null, null, null, null);
    }

    public List<FinancialLedgerEntry> getFilteredLedgerEntries(
            String projectCode,
            String staffCode,
            String eventType,
            LocalDate dateFrom,
            LocalDate dateTo) {
        return getFilteredLedgerEntries(projectCode, staffCode, eventType, null, dateFrom, dateTo);
    }

    public List<FinancialLedgerEntry> getFilteredLedgerEntries(
            String projectCode,
            String staffCode,
            String eventType,
            String donationReference,
            LocalDate dateFrom,
            LocalDate dateTo) {
        return ledgerRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(e -> projectCode == null || projectCode.isBlank()
                        || (e.getProject() != null && projectCode.trim().equalsIgnoreCase(e.getProject().getProjectCode())))
                .filter(e -> staffCode == null || staffCode.isBlank()
                        || (e.getStaff() != null && staffCode.trim().equalsIgnoreCase(e.getStaff().getStaffCode())))
                .filter(e -> eventType == null || eventType.isBlank()
                        || eventType.trim().equalsIgnoreCase(e.getEventType()))
                .filter(e -> donationReference == null || donationReference.isBlank()
                        || (e.getDonation() != null && donationReference.trim().equalsIgnoreCase(e.getDonation().getDonationReference())))
                .filter(e -> {
                    if (dateFrom == null && dateTo == null) return true;
                    LocalDate d = e.getCreatedAt().atZone(java.time.ZoneOffset.UTC).toLocalDate();
                    if (dateFrom != null && d.isBefore(dateFrom)) return false;
                    if (dateTo != null && d.isAfter(dateTo)) return false;
                    return true;
                })
                .toList();
    }

    public String exportFilteredLedgerCsv(
            String projectCode,
            String staffCode,
            String eventType,
            LocalDate dateFrom,
            LocalDate dateTo) {
        return exportFilteredLedgerCsv(projectCode, staffCode, eventType, null, dateFrom, dateTo);
    }

    public String exportFilteredLedgerCsv(
            String projectCode,
            String staffCode,
            String eventType,
            String donationReference,
            LocalDate dateFrom,
            LocalDate dateTo) {
        StringBuilder sb = new StringBuilder();
        sb.append("EntryReference,EventType,DonationReference,Amount,Currency,SourceAccount,DestinationAccount,ProjectCode,ProjectName,StaffId,StaffCode,StaffName,PayerUpiId,BankReference,Actor,CreatedAt,Notes\n");
        for (FinancialLedgerEntry e : getFilteredLedgerEntries(projectCode, staffCode, eventType, donationReference, dateFrom, dateTo)) {
            String staffName = e.getStaff() != null && e.getStaff().getAdminUser() != null
                    ? e.getStaff().getAdminUser().getFullName() : "";
            Payment pay = e.getDonation() != null
                    ? paymentRepository.findTopByDonationIdOrderByCreatedAtDesc(e.getDonation().getId()).orElse(null)
                    : null;
            sb.append(csv(e.getEntryReference())).append(",")
              .append(csv(e.getEventType())).append(",")
              .append(csv(e.getDonation() != null ? e.getDonation().getDonationReference() : "")).append(",")
              .append(e.getAmount()).append(",")
              .append(csv(e.getCurrency())).append(",")
              .append(csv(e.getSourceAccount())).append(",")
              .append(csv(e.getDestinationAccount())).append(",")
              .append(csv(e.getProject() != null ? e.getProject().getProjectCode() : "")).append(",")
              .append(csv(e.getProject() != null ? e.getProject().getName() : "")).append(",")
              .append(csv(e.getStaff() != null ? String.valueOf(e.getStaff().getId()) : "")).append(",")
              .append(csv(e.getStaff() != null ? e.getStaff().getStaffCode() : "")).append(",")
              .append(csv(staffName)).append(",")
              .append(csv(pay != null && pay.getPayerUpiId() != null ? pay.getPayerUpiId() : "")).append(",")
              .append(csv(pay != null && pay.getBankReference() != null ? pay.getBankReference() : "")).append(",")
              .append(csv(e.getActorUsername())).append(",")
              .append(csv(e.getCreatedAt().toString())).append(",")
              .append(csv(e.getNotes())).append("\n");
        }
        return sb.toString();
    }

    public List<Map<String, Object>> getStaffFinancialReports() {
        return staffRepository.findAllByOrderByCreatedAtDesc().stream().map(s -> {
            List<CashCollection> staffCash = cashCollectionRepository.findByStaff_IdOrderByCreatedAtDesc(s.getId());
            List<Donation> staffOnline = donationRepository.findByStaff_IdOrderByCreatedAtDesc(s.getId());
            List<ProjectAssignment> assignments = assignmentRepository.findByStaff_IdAndActiveTrue(s.getId());

            BigDecimal cashVerified = staffCash.stream()
                    .filter(c -> "VERIFIED".equals(c.getStatus()))
                    .map(CashCollection::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal cashPending = staffCash.stream()
                    .filter(c -> Set.of("RECORDED", "SUBMITTED", "UNDER_VERIFICATION").contains(c.getStatus()))
                    .map(CashCollection::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal cashRejected = staffCash.stream()
                    .filter(c -> "REJECTED".equals(c.getStatus()))
                    .map(CashCollection::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal onlineVerified = staffOnline.stream()
                    .map(this::netOnlineDonationAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal onlinePending = staffOnline.stream()
                    .filter(d -> Set.of("PENDING", "PENDING_VERIFICATION", "PENDING_TRANSFER").contains(d.getStatus()))
                    .map(Donation::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal onlineRejected = staffOnline.stream()
                    .filter(d -> Set.of("FAILED", "EXPIRED", "USER_DROPPED").contains(d.getStatus()))
                    .map(Donation::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("staffId", s.getId());
            m.put("staffCode", s.getStaffCode());
            m.put("fullName", s.getAdminUser().getFullName());
            m.put("designation", s.getDesignation());
            m.put("branchName", s.getBranchName());
            m.put("status", s.getStatus());
            m.put("assignedProjects", assignments.stream()
                    .map(a -> a.getProject().getProjectCode() + " - " + a.getProject().getName())
                    .toList());
            m.put("cashVerifiedTotal", cashVerified);
            m.put("onlineVerifiedTotal", onlineVerified);
            m.put("verifiedTotal", cashVerified.add(onlineVerified));
            m.put("pendingTotal", cashPending.add(onlinePending));
            m.put("rejectedTotal", cashRejected.add(onlineRejected));
            m.put("cashCount", staffCash.size());
            m.put("onlineCount", staffOnline.size());
            return m;
        }).toList();
    }

    public Map<String, Object> getProjectTransactions(Long projectId) {
        List<Map<String, Object>> online = donationRepository.findByCollectionProject_IdOrderByCreatedAtDesc(projectId).stream().map(d -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("reference", d.getDonationReference());
            m.put("donorName", d.isAnonymous() ? "Anonymous Donor" : d.getDonorName());
            m.put("amount", d.getAmount());
            m.put("status", d.getStatus());
            m.put("paymentMethod", d.getPaymentMethod());
            m.put("staffCode", d.getStaff() != null ? d.getStaff().getStaffCode() : null);
            m.put("createdAt", d.getCreatedAt());
            return m;
        }).toList();
        List<Map<String, Object>> cash = cashCollectionRepository.findByProject_IdOrderByCreatedAtDesc(projectId).stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("reference", c.getCollectionReference());
            m.put("donorName", c.getDonorName());
            m.put("amount", c.getAmount());
            m.put("status", c.getStatus());
            m.put("receiptNumber", c.getReceiptNumber());
            m.put("staffCode", c.getStaff().getStaffCode());
            m.put("collectionDate", c.getCollectionDate());
            return m;
        }).toList();
        List<Map<String, Object>> expenses = expenseRepository.findByProject_IdOrderByCreatedAtDesc(projectId).stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("reference", e.getExpenseReference());
            m.put("category", e.getCategory());
            m.put("description", e.getDescription());
            m.put("amount", e.getAmount());
            m.put("status", e.getStatus());
            m.put("expenseDate", e.getExpenseDate());
            m.put("submittedBy", e.getSubmittedBy());
            m.put("approvedBy", e.getApprovedBy());
            return m;
        }).toList();
        return Map.of("onlineDonations", online, "cashCollections", cash, "expenses", expenses);
    }

    private void postLedgerEntryIfAbsentForCash(CashCollection cc, String actor) {
        if (ledgerRepository.existsByEventTypeAndCashCollection_Id("CASH_COLLECTION_VERIFIED", cc.getId())) {
            return;
        }
        postLedgerEntry("CASH_COLLECTION_VERIFIED", cc.getAmount(), "DONOR_CASH", "STAFF_CASH_CUSTODY",
                cc.getProject(), cc.getStaff(), null, cc, null, null, actor,
                "Verified cash collection " + cc.getCollectionReference());
    }

    private void postLedgerEntry(
            String eventType,
            BigDecimal amount,
            String source,
            String destination,
            CollectionProject project,
            StaffProfile staff,
            Donation donation,
            CashCollection cashCollection,
            ProjectExpense expense,
            BankDeposit bankDeposit,
            String actor,
            String notes) {

        FinancialLedgerEntry entry = new FinancialLedgerEntry();
        entry.setEntryReference("MECT-LDG-" + Year.now().getValue() + "-" + randomSuffix());
        entry.setEventType(eventType);
        entry.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        entry.setCurrency("INR");
        entry.setSourceAccount(source);
        entry.setDestinationAccount(destination);
        entry.setProject(project);
        entry.setStaff(staff);
        entry.setDonation(donation);
        entry.setCashCollection(cashCollection);
        entry.setExpense(expense);
        entry.setBankDeposit(bankDeposit);
        entry.setActorUsername(actor);
        entry.setNotes(notes);
        ledgerRepository.save(entry);
    }

    private static String csv(String v) {
        if (v == null) return "\"\"";
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    private static String randomSuffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
    }
}
