package com.rewardledger.claim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;

import com.rewardledger.IntegrationTest;
import com.rewardledger.common.BusinessException;
import com.rewardledger.common.ErrorCode;
import com.rewardledger.customer.CustomerResponse;
import com.rewardledger.voucher.Voucher;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ClaimServiceTest extends IntegrationTest {

    @Autowired
    ClaimService claimService;

    @Test
    void claimTakesStockAndPoints() {
        CustomerResponse customer = newCustomerWithPoints(100);
        Voucher voucher = newVoucher(40, 5, 1);

        ClaimResponse claim = claimService.claim(customer.id(), voucher.getId(), "key");

        assertThat(claim.status()).isEqualTo(ClaimStatus.CLAIMED);
        assertThat(balance(customer)).isEqualTo(60);
        assertThat(remaining(voucher)).isEqualTo(4);
        assertThat(walletService.audit(customer.id()).consistent()).isTrue();
    }

    @Test
    void notEnoughPointsRollsBackTheStockChange() {
        CustomerResponse customer = newCustomerWithPoints(10);
        Voucher voucher = newVoucher(40, 5, 1);

        assertRejected(ErrorCode.INSUFFICIENT_POINTS,
                () -> claimService.claim(customer.id(), voucher.getId(), "key"));

        assertThat(balance(customer)).isEqualTo(10);
        assertThat(remaining(voucher)).isEqualTo(5);
        assertThat(claimService.listForCustomer(customer.id(), 0, 10)).isEmpty();
    }

    @Test
    void retryWithSameKeyDoesNotChargeTwice() {
        CustomerResponse customer = newCustomerWithPoints(100);
        Voucher voucher = newVoucher(40, 5, 2);

        ClaimResponse first = claimService.claim(customer.id(), voucher.getId(), "key");
        ClaimResponse retry = claimService.claim(customer.id(), voucher.getId(), "key");

        assertThat(retry.code()).isEqualTo(first.code());
        assertThat(balance(customer)).isEqualTo(60);
        assertThat(remaining(voucher)).isEqualTo(4);
    }

    @Test
    void customerLimitIsEnforced() {
        CustomerResponse customer = newCustomerWithPoints(100);
        Voucher voucher = newVoucher(10, 5, 1);
        claimService.claim(customer.id(), voucher.getId(), "first");

        assertRejected(ErrorCode.CLAIM_LIMIT_REACHED,
                () -> claimService.claim(customer.id(), voucher.getId(), "second"));
    }

    @Test
    void expiredVoucherCannotBeClaimed() {
        CustomerResponse customer = newCustomerWithPoints(100);
        Voucher expired = vouchers.save(new Voucher("Old", "Expired", 10, 5, 1,
                Instant.now().minus(Duration.ofDays(1))));

        assertRejected(ErrorCode.VOUCHER_UNAVAILABLE,
                () -> claimService.claim(customer.id(), expired.getId(), "key"));
    }

    @Test
    void cancelReturnsPointsAndStock() {
        CustomerResponse customer = newCustomerWithPoints(100);
        Voucher voucher = newVoucher(40, 5, 1);
        ClaimResponse claim = claimService.claim(customer.id(), voucher.getId(), "key");

        claimService.cancel(customer.id(), claim.id());

        assertThat(balance(customer)).isEqualTo(100);
        assertThat(remaining(voucher)).isEqualTo(5);
        assertThat(walletService.audit(customer.id()).consistent()).isTrue();
        assertRejected(ErrorCode.INVALID_CLAIM_STATE, () -> claimService.cancel(customer.id(), claim.id()));
    }

    @Test
    void claimCannotBeCancelledBySomeoneElse() {
        CustomerResponse owner = newCustomerWithPoints(100);
        CustomerResponse stranger = newCustomer();
        ClaimResponse claim = claimService.claim(owner.id(), newVoucher(40, 5, 1).getId(), "key");

        assertRejected(ErrorCode.NOT_FOUND, () -> claimService.cancel(stranger.id(), claim.id()));
    }

    @Test
    void codeCanBeRedeemedOnlyOnceAndThenNotCancelled() {
        CustomerResponse customer = newCustomerWithPoints(100);
        ClaimResponse claim = claimService.claim(customer.id(), newVoucher(40, 5, 1).getId(), "key");

        assertThat(claimService.redeem(claim.code()).status()).isEqualTo(ClaimStatus.REDEEMED);

        assertRejected(ErrorCode.INVALID_CLAIM_STATE, () -> claimService.redeem(claim.code()));
        assertRejected(ErrorCode.INVALID_CLAIM_STATE, () -> claimService.cancel(customer.id(), claim.id()));
    }

    private void assertRejected(ErrorCode expected, ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOfSatisfying(BusinessException.class,
                ex -> assertThat(ex.code()).isEqualTo(expected));
    }
}
