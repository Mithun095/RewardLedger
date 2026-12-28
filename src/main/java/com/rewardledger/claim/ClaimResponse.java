package com.rewardledger.claim;

import java.time.Instant;

public record ClaimResponse(Long id, Long voucherId, String voucherName, String code, ClaimStatus status,
        long pointsSpent, Instant createdAt) {

    static ClaimResponse from(Claim c) {
        return new ClaimResponse(c.getId(), c.getVoucher().getId(), c.getVoucher().getName(), c.getCode(),
                c.getStatus(), c.getPointsSpent(), c.getCreatedAt());
    }
}
