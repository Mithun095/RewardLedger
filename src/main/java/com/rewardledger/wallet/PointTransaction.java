package com.rewardledger.wallet;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** One immutable line in the ledger. Points are positive when credited, negative when spent. */
@Entity
@Table(name = "point_transactions")
public class PointTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wallet_id")
    private Wallet wallet;

    @Enumerated(EnumType.STRING)
    private TransactionType type;

    private long points;
    private long balanceAfter;

    /** Unique business key such as ORDER:1001, so the same event can never be recorded twice. */
    private String reference;

    private String description;
    private Instant createdAt;

    protected PointTransaction() {
    }

    public PointTransaction(Wallet wallet, TransactionType type, long points, String reference, String description) {
        this.wallet = wallet;
        this.type = type;
        this.points = points;
        this.balanceAfter = wallet.getBalance();
        this.reference = reference;
        this.description = description;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Wallet getWallet() {
        return wallet;
    }

    public TransactionType getType() {
        return type;
    }

    public long getPoints() {
        return points;
    }

    public long getBalanceAfter() {
        return balanceAfter;
    }

    public String getReference() {
        return reference;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
