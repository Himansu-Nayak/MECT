package org.mahavirtrust.backend.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "historical_attribution_reconciliations",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_hist_recon_donation_evidence",
                columnNames = {"donation_id", "evidence_source", "evidence_reference"}))
public class HistoricalAttributionReconciliation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donation_id", nullable = false)
    private Donation donation;

    @Column(name = "donation_reference", nullable = false, length = 64)
    private String donationReference;

    @Column(name = "previous_staff_id")
    private Long previousStaffId;

    @Column(name = "new_staff_id")
    private Long newStaffId;

    @Column(name = "previous_project_id")
    private Long previousProjectId;

    @Column(name = "new_project_id")
    private Long newProjectId;

    @Column(name = "previous_qr_id")
    private Long previousQrId;

    @Column(name = "new_qr_id")
    private Long newQrId;

    @Column(name = "ledger_entry_created", nullable = false)
    private boolean ledgerEntryCreated;

    @Column(name = "evidence_source", nullable = false, length = 120)
    private String evidenceSource;

    @Column(name = "evidence_reference", nullable = false, length = 255)
    private String evidenceReference;

    @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(name = "reconciled_by", nullable = false, length = 100)
    private String reconciledBy;

    @Column(name = "reconciled_at", nullable = false)
    private Instant reconciledAt = Instant.now();

    public Long getId() { return id; }
    public Donation getDonation() { return donation; }
    public void setDonation(Donation donation) { this.donation = donation; }
    public String getDonationReference() { return donationReference; }
    public void setDonationReference(String donationReference) { this.donationReference = donationReference; }
    public Long getPreviousStaffId() { return previousStaffId; }
    public void setPreviousStaffId(Long previousStaffId) { this.previousStaffId = previousStaffId; }
    public Long getNewStaffId() { return newStaffId; }
    public void setNewStaffId(Long newStaffId) { this.newStaffId = newStaffId; }
    public Long getPreviousProjectId() { return previousProjectId; }
    public void setPreviousProjectId(Long previousProjectId) { this.previousProjectId = previousProjectId; }
    public Long getNewProjectId() { return newProjectId; }
    public void setNewProjectId(Long newProjectId) { this.newProjectId = newProjectId; }
    public Long getPreviousQrId() { return previousQrId; }
    public void setPreviousQrId(Long previousQrId) { this.previousQrId = previousQrId; }
    public Long getNewQrId() { return newQrId; }
    public void setNewQrId(Long newQrId) { this.newQrId = newQrId; }
    public boolean isLedgerEntryCreated() { return ledgerEntryCreated; }
    public void setLedgerEntryCreated(boolean ledgerEntryCreated) { this.ledgerEntryCreated = ledgerEntryCreated; }
    public String getEvidenceSource() { return evidenceSource; }
    public void setEvidenceSource(String evidenceSource) { this.evidenceSource = evidenceSource; }
    public String getEvidenceReference() { return evidenceReference; }
    public void setEvidenceReference(String evidenceReference) { this.evidenceReference = evidenceReference; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getReconciledBy() { return reconciledBy; }
    public void setReconciledBy(String reconciledBy) { this.reconciledBy = reconciledBy; }
    public Instant getReconciledAt() { return reconciledAt; }
    public void setReconciledAt(Instant reconciledAt) { this.reconciledAt = reconciledAt; }
}
