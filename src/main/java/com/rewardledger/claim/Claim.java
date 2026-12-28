package com.rewardledger.claim;

import java.time.Instant;

import com.rewardledger.common.BusinessException;
import com.rewardledger.common.ErrorCode;
import com.rewardledger.customer.Customer;
import com.rewardledger.voucher.Voucher;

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

/** One voucher owned by one customer. Starts CLAIMED, then ends as either REDEEMED or CANCELLED. */
@Entity
@Table(name = "claims")
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voucher_id")
    private Voucher voucher;

    private String code;

    @Enumerated(EnumType.STRING)
    private ClaimStatus status;

    /** Copied from the voucher, so a refund is right even if the voucher's price changes later. */
    private long pointsSpent;

    private String idempotencyKey;
    private Instant createdAt;

    protected Claim() {
    }

    public Claim(Customer customer, Voucher voucher, String code, String idempotencyKey) {
        this.customer = customer;
        this.voucher = voucher;
        this.code = code;
        this.status = ClaimStatus.CLAIMED;
        this.pointsSpent = voucher.getPointsCost();
        this.idempotencyKey = idempotencyKey;
        this.createdAt = Instant.now();
    }

    public void redeem() {
        moveTo(ClaimStatus.REDEEMED);
    }

    public void cancel() {
        moveTo(ClaimStatus.CANCELLED);
    }

    private void moveTo(ClaimStatus next) {
        if (status != ClaimStatus.CLAIMED) {
            throw new BusinessException(ErrorCode.INVALID_CLAIM_STATE, "Claim is already " + status);
        }
        if (voucher.isExpired()) {
            throw new BusinessException(ErrorCode.VOUCHER_UNAVAILABLE, "Voucher has expired");
        }
        status = next;
    }

    public Long getId() {
        return id;
    }

    public Voucher getVoucher() {
        return voucher;
    }

    public String getCode() {
        return code;
    }

    public ClaimStatus getStatus() {
        return status;
    }

    public long getPointsSpent() {
        return pointsSpent;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
