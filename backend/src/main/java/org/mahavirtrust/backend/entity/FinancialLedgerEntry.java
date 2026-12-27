package org.mahavirtrust.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "financial_ledger_entries")
public class FinancialLedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entry_reference", nullable = false, unique = true, length = 50)
    private String entryReference;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 10)
    private String currency = "INR";

    @Column(name = "source_account", nullable = false, length = 80)
    private String sourceAccount;

    @Column(name = "destination_account", nullable = false, length = 80)
    private String destinationAccount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private CollectionProject project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "staff_id")
    private StaffProfile staff;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donation_id")
    private Donation donation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cash_collection_id")
    private CashCollection cashCollection;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "expense_id")
    private ProjectExpense expense;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bank_deposit_id")
    private BankDeposit bankDeposit;

    @Column(name = "actor_username", nullable = false, length = 100)
    private String actorUsername;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getEntryReference() { return entryReference; }
    public void setEntryReference(String entryReference) { this.entryReference = entryReference; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getSourceAccount() { return sourceAccount; }
    public void setSourceAccount(String sourceAccount) { this.sourceAccount = sourceAccount; }
    public String getDestinationAccount() { return destinationAccount; }
    public void setDestinationAccount(String destinationAccount) { this.destinationAccount = destinationAccount; }
    public CollectionProject getProject() { return project; }
    public void setProject(CollectionProject project) { this.project = project; }
    public StaffProfile getStaff() { return staff; }
    public void setStaff(StaffProfile staff) { this.staff = staff; }
    public Donation getDonation() { return donation; }
    public void setDonation(Donation donation) { this.donation = donation; }
    public CashCollection getCashCollection() { return cashCollection; }
    public void setCashCollection(CashCollection cashCollection) { this.cashCollection = cashCollection; }
    public ProjectExpense getExpense() { return expense; }
    public void setExpense(ProjectExpense expense) { this.expense = expense; }
    public BankDeposit getBankDeposit() { return bankDeposit; }
    public void setBankDeposit(BankDeposit bankDeposit) { this.bankDeposit = bankDeposit; }
    public String getActorUsername() { return actorUsername; }
    public void setActorUsername(String actorUsername) { this.actorUsername = actorUsername; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCreatedAt() { return createdAt; }
}
