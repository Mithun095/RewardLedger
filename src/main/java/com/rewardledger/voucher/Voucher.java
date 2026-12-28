package com.rewardledger.voucher;

import java.time.Instant;

import com.rewardledger.common.BusinessException;
import com.rewardledger.common.ErrorCode;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "vouchers")
public class Voucher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String description;
    private long pointsCost;
    private int totalQuantity;
    private int remainingQuantity;
    private int maxPerCustomer;
    private boolean active;
    private Instant expiresAt;

    protected Voucher() {
    }

    public Voucher(String name, String description, long pointsCost, int quantity, int maxPerCustomer,
            Instant expiresAt) {
        this.name = name;
        this.description = description;
        this.pointsCost = pointsCost;
        this.totalQuantity = quantity;
        this.remainingQuantity = quantity;
        this.maxPerCustomer = maxPerCustomer;
        this.active = true;
        this.expiresAt = expiresAt;
    }

    /** Only correct when this row was loaded with a lock; see ClaimService.claim. */
    public void takeOne() {
        if (!active || isExpired()) {
            throw new BusinessException(ErrorCode.VOUCHER_UNAVAILABLE, "Voucher is inactive or expired");
        }
        if (remainingQuantity == 0) {
            throw new BusinessException(ErrorCode.VOUCHER_SOLD_OUT, "Voucher is sold out");
        }
        remainingQuantity--;
    }

    public void returnOne() {
        remainingQuantity++;
    }

    public void restock(int quantity) {
        totalQuantity = Math.addExact(totalQuantity, quantity);
        remainingQuantity += quantity;
    }

    public void deactivate() {
        active = false;
    }

    public boolean isExpired() {
        return !Instant.now().isBefore(expiresAt);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public long getPointsCost() {
        return pointsCost;
    }

    public int getTotalQuantity() {
        return totalQuantity;
    }

    public int getRemainingQuantity() {
        return remainingQuantity;
    }

    public int getMaxPerCustomer() {
        return maxPerCustomer;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
