package org.mahavirtrust.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "bank_deposits")
public class BankDeposit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "deposit_reference", nullable = false, unique = true, length = 40)
    private String depositReference;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private CollectionProject project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "handover_id")
    private CashHandover handover;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 10)
    private String currency = "INR";

    @Column(name = "bank_account_label", nullable = false, length = 120)
    private String bankAccountLabel;

    @Column(name = "bank_reference", nullable = false, length = 120)
    private String bankReference;

    @Column(name = "deposit_date", nullable = false)
    private LocalDate depositDate = LocalDate.now();

    @Column(name = "deposited_by", nullable = false, length = 100)
    private String depositedBy;

    @Column(nullable = false)
    private boolean reconciled = false;

    @Column(name = "reconciled_by", length = 100)
    private String reconciledBy;

    @Column(name = "reconciled_at")
    private Instant reconciledAt;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getDepositReference() { return depositReference; }
    public void setDepositReference(String depositReference) { this.depositReference = depositReference; }
    public CollectionProject getProject() { return project; }
    public void setProject(CollectionProject project) { this.project = project; }
    public CashHandover getHandover() { return handover; }
    public void setHandover(CashHandover handover) { this.handover = handover; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getBankAccountLabel() { return bankAccountLabel; }
    public void setBankAccountLabel(String bankAccountLabel) { this.bankAccountLabel = bankAccountLabel; }
    public String getBankReference() { return bankReference; }
    public void setBankReference(String bankReference) { this.bankReference = bankReference; }
    public LocalDate getDepositDate() { return depositDate; }
    public void setDepositDate(LocalDate depositDate) { this.depositDate = depositDate; }
    public String getDepositedBy() { return depositedBy; }
    public void setDepositedBy(String depositedBy) { this.depositedBy = depositedBy; }
    public boolean isReconciled() { return reconciled; }
    public void setReconciled(boolean reconciled) { this.reconciled = reconciled; }
    public String getReconciledBy() { return reconciledBy; }
    public void setReconciledBy(String reconciledBy) { this.reconciledBy = reconciledBy; }
    public Instant getReconciledAt() { return reconciledAt; }
    public void setReconciledAt(Instant reconciledAt) { this.reconciledAt = reconciledAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCreatedAt() { return createdAt; }
}
