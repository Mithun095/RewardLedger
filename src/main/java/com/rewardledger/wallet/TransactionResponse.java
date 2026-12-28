package com.rewardledger.wallet;

import java.time.Instant;

public record TransactionResponse(Long id, TransactionType type, long points, long balanceAfter,
        String reference, String description, Instant createdAt) {

    static TransactionResponse from(PointTransaction t) {
        return new TransactionResponse(t.getId(), t.getType(), t.getPoints(), t.getBalanceAfter(),
                t.getReference(), t.getDescription(), t.getCreatedAt());
    }
}
