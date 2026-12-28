package com.rewardledger.wallet;

/** Compares the stored balance with the sum of every ledger line. They must always match. */
public record AuditResponse(Long customerId, long walletBalance, long ledgerTotal, boolean consistent) {
}
