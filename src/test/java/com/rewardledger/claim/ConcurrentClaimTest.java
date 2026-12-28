package com.rewardledger.claim;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import com.rewardledger.IntegrationTest;
import com.rewardledger.common.BusinessException;
import com.rewardledger.customer.CustomerResponse;
import com.rewardledger.voucher.Voucher;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ConcurrentClaimTest extends IntegrationTest {

    @Autowired
    ClaimService claimService;

    @Test
    void hundredConcurrentClaimsForTenVouchersNeverOversell() throws Exception {
        Voucher voucher = newVoucher(100, 10, 1);
        List<CustomerResponse> customers = IntStream.range(0, 100).mapToObj(i -> newCustomerWithPoints(100)).toList();

        List<String> outcomes = runTogether(customers.stream()
                .<Callable<?>>map(c -> () -> claimService.claim(c.id(), voucher.getId(), "key"))
                .toList());

        assertThat(Collections.frequency(outcomes, "OK")).isEqualTo(10);
        assertThat(Collections.frequency(outcomes, "VOUCHER_SOLD_OUT")).isEqualTo(90);
        assertThat(remaining(voucher)).isZero();
        assertThat(customers.stream().filter(c -> balance(c) == 0)).hasSize(10);
        assertThat(customers.stream().filter(c -> balance(c) == 100)).hasSize(90);
        assertThat(customers).allMatch(c -> walletService.audit(c.id()).consistent());
    }

    @Test
    void oneCustomerClickingManyTimesCannotPassTheLimit() throws Exception {
        CustomerResponse customer = newCustomerWithPoints(1000);
        Voucher voucher = newVoucher(10, 50, 1);

        List<String> outcomes = runTogether(IntStream.range(0, 20)
                .<Callable<?>>mapToObj(i -> () -> claimService.claim(customer.id(), voucher.getId(), "key-" + i))
                .toList());

        assertThat(Collections.frequency(outcomes, "OK")).isEqualTo(1);
        assertThat(Collections.frequency(outcomes, "CLAIM_LIMIT_REACHED")).isEqualTo(19);
        assertThat(balance(customer)).isEqualTo(990);
    }

    @Test
    void samePointsCannotBeSpentOnTwoVouchersAtOnce() throws Exception {
        CustomerResponse customer = newCustomerWithPoints(100);
        List<Voucher> choices = IntStream.range(0, 5).mapToObj(i -> newVoucher(100, 10, 1)).toList();

        List<String> outcomes = runTogether(choices.stream()
                .<Callable<?>>map(v -> () -> claimService.claim(customer.id(), v.getId(), "key-" + v.getId()))
                .toList());

        assertThat(Collections.frequency(outcomes, "OK")).isEqualTo(1);
        assertThat(Collections.frequency(outcomes, "INSUFFICIENT_POINTS")).isEqualTo(4);
        assertThat(balance(customer)).isZero();
    }

    @Test
    void cancelsAndClaimsTogetherKeepStockCorrect() throws Exception {
        Voucher voucher = newVoucher(10, 40, 1);
        List<Callable<?>> actions = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            CustomerResponse leaving = newCustomerWithPoints(10);
            CustomerResponse joining = newCustomerWithPoints(10);
            Long claimId = claimService.claim(leaving.id(), voucher.getId(), "key").id();
            actions.add(() -> claimService.cancel(leaving.id(), claimId));
            actions.add(() -> claimService.claim(joining.id(), voucher.getId(), "key"));
        }

        List<String> outcomes = runTogether(actions);

        assertThat(outcomes).containsOnly("OK");
        assertThat(remaining(voucher)).isEqualTo(20);
    }

    /** One thread per action. They all wait at the latch and are released at the same moment. */
    private List<String> runTogether(List<Callable<?>> actions) throws Exception {
        CountDownLatch ready = new CountDownLatch(actions.size());
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(actions.size())) {
            List<Future<String>> futures = new ArrayList<>();
            for (Callable<?> action : actions) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    try {
                        action.call();
                        return "OK";
                    } catch (BusinessException ex) {
                        return ex.code().name();
                    }
                }));
            }
            ready.await();
            start.countDown();

            List<String> outcomes = new ArrayList<>();
            for (Future<String> future : futures) {
                outcomes.add(future.get());
            }
            return outcomes;
        }
    }
}
