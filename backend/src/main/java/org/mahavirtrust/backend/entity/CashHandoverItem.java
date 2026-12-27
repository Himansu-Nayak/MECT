package org.mahavirtrust.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "cash_handover_items")
public class CashHandoverItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "handover_id", nullable = false)
    private CashHandover handover;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cash_collection_id", nullable = false, unique = true)
    private CashCollection cashCollection;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    public Long getId() { return id; }
    public CashHandover getHandover() { return handover; }
    public void setHandover(CashHandover handover) { this.handover = handover; }
    public CashCollection getCashCollection() { return cashCollection; }
    public void setCashCollection(CashCollection cashCollection) { this.cashCollection = cashCollection; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}
