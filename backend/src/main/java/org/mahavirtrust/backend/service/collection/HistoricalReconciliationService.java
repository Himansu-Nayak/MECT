package org.mahavirtrust.backend.service.collection;

import org.mahavirtrust.backend.entity.*;
import org.mahavirtrust.backend.exception.ResourceNotFoundException;
import org.mahavirtrust.backend.repository.*;
import org.mahavirtrust.backend.service.AuditLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class HistoricalReconciliationService {

    private static final Pattern AUDIT_STAFF_PATTERN = Pattern.compile("Staff=([A-Za-z0-9\\-_]+)");
    private static final Pattern AUDIT_PROJECT_PATTERN = Pattern.compile("Project=([A-Za-z0-9\\-_]+)");

    private final DonationRepository donationRepository;
    private final StaffProfileRepository staffRepository;
    private final CollectionProjectRepository projectRepository;
    private final FinancialLedgerEntryRepository ledgerRepository;
    private final AuditLogRepository auditLogRepository;
    private final HistoricalAttributionReconciliationRepository reconciliationRepository;
    private final CollectionFinancialService financialService;
    private final AuditLogService auditLogService;

    public HistoricalReconciliationService(
            DonationRepository donationRepository,
            StaffProfileRepository staffRepository,
            CollectionProjectRepository projectRepository,
            FinancialLedgerEntryRepository ledgerRepository,
            AuditLogRepository auditLogRepository,
            HistoricalAttributionReconciliationRepository reconciliationRepository,
            CollectionFinancialService financialService,
            AuditLogService auditLogService) {
        this.donationRepository = donationRepository;
        this.staffRepository = staffRepository;
        this.projectRepository = projectRepository;
        this.ledgerRepository = ledgerRepository;
        this.auditLogRepository = auditLogRepository;
        this.reconciliationRepository = reconciliationRepository;
        this.financialService = financialService;
        this.auditLogService = auditLogService;
    }

    public record ExplicitReconciliationItem(
            String donationReference,
            String staffCode,
            String projectCode,
            String evidenceSource,
            String evidenceReference,
            String reason) {}

    public record ExecuteReconciliationRequest(
            boolean createMissingLedgerEntries,
            List<ExplicitReconciliationItem> items) {}

    @Transactional(readOnly = true)
    public Map<String, Object> dryRun() {
        List<Donation> successful = donationRepository.findAll().stream()
                .filter(d -> "SUCCESSFUL".equals(d.getStatus()))
                .sorted(Comparator.comparing(Donation::getId))
                .toList();

        int unattributedCount = 0;
        int missingLedgerCount = 0;
        int eligibleCount = 0;
        int unverifiableCount = 0;
        List<Map<String, Object>> candidates = new ArrayList<>();

        for (Donation d : successful) {
            boolean missingStaff = d.getStaff() == null;
            boolean missingProject = d.getCollectionProject() == null;
            boolean missingLedger = !ledgerRepository.existsByEventTypeAndDonation_Id(
                    "ONLINE_DONATION_VERIFIED", d.getId());

            if (!missingStaff && !missingProject && !missingLedger) {
                continue;
            }
            if (missingStaff || missingProject) {
                unattributedCount++;
            }
            if (missingLedger) {
                missingLedgerCount++;
            }

            String evidenceStaffCode = d.getStaffQr() != null ? d.getStaffQr().getStaff().getStaffCode() : null;
            String evidenceProjectCode = null;
            String evidenceSource = d.getStaffQr() != null ? "DONATION_STAFF_QR_FK" : null;
            String evidenceReference = d.getStaffQr() != null ? "qr_id:" + d.getStaffQr().getId() : null;

            if (evidenceStaffCode == null || evidenceProjectCode == null) {
                List<AuditLog> logs = auditLogRepository.findByResourceTypeAndResourceIdOrderByCreatedAtDesc(
                        "DONATION", d.getDonationReference());
                for (AuditLog log : logs) {
                    if (log.getDetails() == null) continue;
                    Matcher sm = AUDIT_STAFF_PATTERN.matcher(log.getDetails());
                    Matcher pm = AUDIT_PROJECT_PATTERN.matcher(log.getDetails());
                    if (evidenceStaffCode == null && sm.find()) {
                        evidenceStaffCode = sm.group(1);
                        evidenceSource = "AUDIT_LOG:" + log.getAction();
                        evidenceReference = "audit_log:" + log.getId();
                    }
                    if (evidenceProjectCode == null && pm.find()) {
                        evidenceProjectCode = pm.group(1);
                        if (evidenceSource == null) {
                            evidenceSource = "AUDIT_LOG:" + log.getAction();
                            evidenceReference = "audit_log:" + log.getId();
                        }
                    }
                }
            }

            String classification;
            if (!missingStaff && !missingProject && missingLedger) {
                classification = "MISSING_LEDGER_ONLY";
                eligibleCount++;
            } else if ((evidenceStaffCode != null && staffRepository.findByStaffCode(evidenceStaffCode).isPresent())
                    || (evidenceProjectCode != null && projectRepository.findByProjectCode(evidenceProjectCode).isPresent())) {
                classification = "ELIGIBLE_WITH_VERIFIED_EVIDENCE";
                eligibleCount++;
            } else if (missingLedger && missingStaff && missingProject) {
                classification = "UNVERIFIABLE_ATTRIBUTION_MISSING_LEDGER";
                unverifiableCount++;
            } else {
                classification = "UNVERIFIABLE";
                unverifiableCount++;
            }

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("donationReference", d.getDonationReference());
            row.put("amount", d.getAmount());
            row.put("paymentMethod", d.getPaymentMethod());
            row.put("currentStaffCode", d.getStaff() != null ? d.getStaff().getStaffCode() : null);
            row.put("currentProjectCode", d.getCollectionProject() != null ? d.getCollectionProject().getProjectCode() : null);
            row.put("missingLedger", missingLedger);
            row.put("evidenceSource", evidenceSource);
            row.put("evidenceReference", evidenceReference);
            row.put("evidenceStaffCode", evidenceStaffCode);
            row.put("evidenceProjectCode", evidenceProjectCode);
            row.put("classification", classification);
            candidates.add(row);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalSuccessfulDonations", successful.size());
        result.put("unattributedCount", unattributedCount);
        result.put("missingLedgerCount", missingLedgerCount);
        result.put("eligibleCount", eligibleCount);
        result.put("unverifiableCount", unverifiableCount);
        result.put("candidates", candidates);
        return result;
    }

    @Transactional
    public Map<String, Object> execute(ExecuteReconciliationRequest request, String adminActor, String clientIp) {
        if (request == null) {
            throw new IllegalArgumentException("Reconciliation request is required.");
        }

        int appliedCount = 0;
        int skippedCount = 0;
        int ledgerCreatedCount = 0;
        List<Map<String, Object>> results = new ArrayList<>();

        if (request.items() != null) {
            for (ExplicitReconciliationItem item : request.items()) {
                if (item.donationReference() == null || item.donationReference().isBlank()
                        || item.evidenceSource() == null || item.evidenceSource().isBlank()
                        || item.evidenceReference() == null || item.evidenceReference().isBlank()
                        || item.reason() == null || item.reason().isBlank()) {
                    throw new IllegalArgumentException(
                            "Each reconciliation item requires donationReference, evidenceSource, evidenceReference, and reason.");
                }

                Donation donation = donationRepository.findByDonationReference(item.donationReference().trim())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Donation not found: " + item.donationReference()));
                if (!"SUCCESSFUL".equals(donation.getStatus())) {
                    throw new IllegalStateException(
                            "Only SUCCESSFUL donations can be reconciled: " + donation.getDonationReference());
                }

                String evSource = item.evidenceSource().trim();
                String evRef = item.evidenceReference().trim();
                if (reconciliationRepository.existsByDonation_IdAndEvidenceSourceAndEvidenceReference(
                        donation.getId(), evSource, evRef)) {
                    skippedCount++;
                    results.add(Map.of(
                            "donationReference", donation.getDonationReference(),
                            "status", "SKIPPED_ALREADY_RECONCILED"));
                    continue;
                }

                Long prevStaffId = donation.getStaff() != null ? donation.getStaff().getId() : null;
                Long prevProjectId = donation.getCollectionProject() != null ? donation.getCollectionProject().getId() : null;
                Long prevQrId = donation.getStaffQr() != null ? donation.getStaffQr().getId() : null;

                if (item.staffCode() != null && !item.staffCode().isBlank()) {
                    StaffProfile staff = staffRepository.findByStaffCode(item.staffCode().trim())
                            .orElseThrow(() -> new ResourceNotFoundException("Staff not found: " + item.staffCode()));
                    if (donation.getStaff() != null && !donation.getStaff().getId().equals(staff.getId())) {
                        throw new IllegalStateException(
                                "Donation already has a different staff attribution: " + donation.getStaff().getStaffCode());
                    }
                    donation.setStaff(staff);
                }

                if (item.projectCode() != null && !item.projectCode().isBlank()) {
                    CollectionProject project = projectRepository.findByProjectCode(item.projectCode().trim())
                            .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + item.projectCode()));
                    if (donation.getCollectionProject() != null
                            && !donation.getCollectionProject().getId().equals(project.getId())) {
                        throw new IllegalStateException(
                                "Donation already has a different project attribution: "
                                        + donation.getCollectionProject().getProjectCode());
                    }
                    donation.setCollectionProject(project);
                }

                donationRepository.save(donation);

                boolean createdLedger = false;
                if (!ledgerRepository.existsByEventTypeAndDonation_Id("ONLINE_DONATION_VERIFIED", donation.getId())) {
                    financialService.recordVerifiedOnlineDonationToLedger(donation, adminActor);
                    createdLedger = true;
                    ledgerCreatedCount++;
                }

                HistoricalAttributionReconciliation auditRow = new HistoricalAttributionReconciliation();
                auditRow.setDonation(donation);
                auditRow.setDonationReference(donation.getDonationReference());
                auditRow.setPreviousStaffId(prevStaffId);
                auditRow.setNewStaffId(donation.getStaff() != null ? donation.getStaff().getId() : null);
                auditRow.setPreviousProjectId(prevProjectId);
                auditRow.setNewProjectId(donation.getCollectionProject() != null ? donation.getCollectionProject().getId() : null);
                auditRow.setPreviousQrId(prevQrId);
                auditRow.setNewQrId(donation.getStaffQr() != null ? donation.getStaffQr().getId() : null);
                auditRow.setLedgerEntryCreated(createdLedger);
                auditRow.setEvidenceSource(evSource);
                auditRow.setEvidenceReference(evRef);
                auditRow.setReason(item.reason().trim());
                auditRow.setReconciledBy(adminActor);
                reconciliationRepository.save(auditRow);

                auditLogService.record(
                        adminActor,
                        "HISTORICAL_ATTRIBUTION_RECONCILED",
                        "DONATION",
                        donation.getDonationReference(),
                        clientIp,
                        "Evidence=" + evSource + ":" + evRef
                                + ", Staff=" + (donation.getStaff() != null ? donation.getStaff().getStaffCode() : "NONE")
                                + ", Project=" + (donation.getCollectionProject() != null
                                        ? donation.getCollectionProject().getProjectCode() : "NONE"));

                appliedCount++;
                results.add(Map.of(
                        "donationReference", donation.getDonationReference(),
                        "status", "RECONCILED",
                        "ledgerEntryCreated", createdLedger));
            }
        }

        if (request.createMissingLedgerEntries()) {
            List<Donation> successful = donationRepository.findAll().stream()
                    .filter(d -> "SUCCESSFUL".equals(d.getStatus()))
                    .toList();
            for (Donation d : successful) {
                if (!ledgerRepository.existsByEventTypeAndDonation_Id("ONLINE_DONATION_VERIFIED", d.getId())) {
                    financialService.recordVerifiedOnlineDonationToLedger(d, adminActor);
                    ledgerCreatedCount++;
                    results.add(Map.of(
                            "donationReference", d.getDonationReference(),
                            "status", "LEDGER_BACKFILLED"));
                }
            }
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("appliedCount", appliedCount);
        summary.put("skippedCount", skippedCount);
        summary.put("ledgerCreatedCount", ledgerCreatedCount);
        summary.put("results", results);
        return summary;
    }
}
