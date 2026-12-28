package com.rewardledger.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;

import com.rewardledger.IntegrationTest;
import com.rewardledger.common.BusinessException;
import com.rewardledger.common.ErrorCode;
import com.rewardledger.customer.CustomerResponse;

import org.junit.jupiter.api.Test;

class WalletServiceTest extends IntegrationTest {

    @Test
    void sameOrderEarnsPointsOnlyOnce() {
        CustomerResponse customer = newCustomer();
        var purchase = new PurchaseRequest(customer.email(), UUID.randomUUID().toString(), new BigDecimal("500.00"));

        TransactionResponse first = walletService.earnFromPurchase(purchase);
        TransactionResponse retry = walletService.earnFromPurchase(purchase);

        assertThat(retry.id()).isEqualTo(first.id());
        assertThat(balance(customer)).isEqualTo(50);
        assertThat(walletService.audit(customer.id()).consistent()).isTrue();
    }

    @Test
    void orderCannotBeReusedForAnotherCustomer() {
        String orderId = UUID.randomUUID().toString();
        CustomerResponse other = newCustomer();
        walletService.earnFromPurchase(new PurchaseRequest(newCustomer().email(), orderId, BigDecimal.TEN));

        assertThatThrownBy(() ->
                walletService.earnFromPurchase(new PurchaseRequest(other.email(), orderId, BigDecimal.TEN)))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.DUPLICATE_REFERENCE));
        assertThat(balance(other)).isZero();
    }

    @Test
    void orderIdsThatDifferOnlyInCaseAreDifferentOrders() {
        CustomerResponse customer = newCustomer();
        String orderId = "order-" + UUID.randomUUID();

        walletService.earnFromPurchase(new PurchaseRequest(customer.email(), orderId, new BigDecimal("100")));
        walletService.earnFromPurchase(
                new PurchaseRequest(customer.email(), orderId.toUpperCase(), new BigDecimal("100")));

        assertThat(balance(customer)).isEqualTo(20);
    }

    @Test
    void silverCustomersEarnFaster() {
        CustomerResponse customer = newCustomerWithPoints(1000);

        TransactionResponse earned = walletService.earnFromPurchase(
                new PurchaseRequest(customer.email(), UUID.randomUUID().toString(), new BigDecimal("100")));

        assertThat(earned.points()).isEqualTo(12);
    }
}
