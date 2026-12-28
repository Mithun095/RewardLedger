package com.rewardledger.voucher;

import java.time.Instant;

public record VoucherResponse(Long id, String name, String description, long pointsCost, int totalQuantity,
        int remainingQuantity, int maxPerCustomer, boolean active, Instant expiresAt) {

    static VoucherResponse from(Voucher v) {
        return new VoucherResponse(v.getId(), v.getName(), v.getDescription(), v.getPointsCost(),
                v.getTotalQuantity(), v.getRemainingQuantity(), v.getMaxPerCustomer(), v.isActive(), v.getExpiresAt());
    }
}
