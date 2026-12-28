package com.rewardledger.claim;

import java.util.Optional;

import com.rewardledger.common.BusinessException;
import com.rewardledger.common.ErrorCode;
import com.rewardledger.customer.CustomerRepository;
import com.rewardledger.voucher.Voucher;
import com.rewardledger.voucher.VoucherRepository;
import com.rewardledger.wallet.WalletService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Existing rows are always locked in the same order: claim, then voucher, then wallet.
 * (A new claim starts at the voucher, because its own row does not exist yet.)
 * A fixed order means two transactions can never each hold a lock the other one needs (a deadlock).
 */
@Service
public class ClaimService {

    private final ClaimRepository claims;
    private final VoucherRepository vouchers;
    private final CustomerRepository customers;
    private final WalletService walletService;
    private final ClaimCodeGenerator codeGenerator;

    public ClaimService(ClaimRepository claims, VoucherRepository vouchers, CustomerRepository customers,
            WalletService walletService, ClaimCodeGenerator codeGenerator) {
        this.claims = claims;
        this.vouchers = vouchers;
        this.customers = customers;
        this.walletService = walletService;
        this.codeGenerator = codeGenerator;
    }

    /**
     * Swaps points for a voucher. Stock, points, claim and ledger line all commit together or not at all.
     * We lock before reading anything else, so the checks see the newest claims. READ_COMMITTED keeps that true
     * even if someone later adds a query before the lock.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ClaimResponse claim(Long customerId, Long voucherId, String idempotencyKey) {
        // 1. Lock the voucher row. Everyone else who wants this voucher now queues behind us.
        Voucher voucher = lockVoucher(voucherId);

        // 2. Has this exact request already succeeded? Then return the same answer, without charging again.
        Optional<Claim> previous = claims.findByCustomerIdAndIdempotencyKey(customerId, idempotencyKey);
        if (previous.isPresent()) {
            return replay(previous.get(), voucherId);
        }

        // 3. Check the rules and take one voucher from stock.
        long alreadyClaimed = claims.countByCustomerIdAndVoucherIdAndStatusNot(
                customerId, voucherId, ClaimStatus.CANCELLED);
        if (alreadyClaimed >= voucher.getMaxPerCustomer()) {
            throw new BusinessException(ErrorCode.CLAIM_LIMIT_REACHED,
                    "Limit is " + voucher.getMaxPerCustomer() + " per customer");
        }
        voucher.takeOne();

        // 4. Record the claim and pay for it. If the points run short, everything above is rolled back.
        Claim claim = claims.save(new Claim(customers.getReferenceById(customerId), voucher,
                codeGenerator.next(), idempotencyKey));
        walletService.spend(customerId, claim.getPointsSpent(), "CLAIM:" + claim.getId(),
                "Claimed " + voucher.getName());
        return ClaimResponse.from(claim);
    }

    /** Gives back both the points and the stock. */
    @Transactional
    public ClaimResponse cancel(Long customerId, Long claimId) {
        Claim claim = claims.findOwnedForUpdate(claimId, customerId)
                .orElseThrow(() -> BusinessException.notFound("Claim"));
        Voucher voucher = lockVoucher(claim.getVoucher().getId());
        claim.cancel();
        voucher.returnOne();
        walletService.refund(customerId, claim.getPointsSpent(), "REFUND:" + claim.getId(),
                "Cancelled " + voucher.getName());
        return ClaimResponse.from(claim);
    }

    /** Called at the till. The lock stops one code being redeemed twice, or redeemed while being cancelled. */
    @Transactional
    public ClaimResponse redeem(String code) {
        Claim claim = claims.findByCodeForUpdate(code).orElseThrow(() -> BusinessException.notFound("Claim"));
        claim.redeem();
        return ClaimResponse.from(claim);
    }

    @Transactional(readOnly = true)
    public Page<ClaimResponse> listForCustomer(Long customerId, int page, int size) {
        return claims.findByCustomerIdOrderByIdDesc(customerId, PageRequest.of(page, size)).map(ClaimResponse::from);
    }

    private ClaimResponse replay(Claim previous, Long voucherId) {
        if (!previous.getVoucher().getId().equals(voucherId)) {
            throw new BusinessException(ErrorCode.DUPLICATE_REFERENCE,
                    "Idempotency-Key was already used for another voucher");
        }
        return ClaimResponse.from(previous);
    }

    private Voucher lockVoucher(Long id) {
        return vouchers.findByIdForUpdate(id).orElseThrow(() -> BusinessException.notFound("Voucher"));
    }
}
