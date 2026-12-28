package com.rewardledger.claim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.rewardledger.IntegrationTest;
import com.rewardledger.customer.CustomerResponse;
import com.rewardledger.voucher.Voucher;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

@AutoConfigureMockMvc
class BusyVoucherTest extends IntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    TransactionTemplate transaction;

    @Test
    void lockedTooLongAsksTheClientToRetryAndTheRetryIsSafe() throws Exception {
        CustomerResponse customer = newCustomerWithPoints(100);
        Voucher voucher = newVoucher(40, 5, 1);

        try (ExecutorService otherThread = Executors.newSingleThreadExecutor()) {
            transaction.executeWithoutResult(tx -> {
                vouchers.findByIdForUpdate(voucher.getId());    // this transaction now holds the row
                try {
                    otherThread.submit(() -> claim(customer, voucher)
                            .andExpect(status().isServiceUnavailable())
                            .andExpect(header().string("Retry-After", "1"))
                            .andExpect(jsonPath("$.code").value("TRY_AGAIN"))).get();
                } catch (Exception ex) {
                    throw new IllegalStateException(ex);
                }
            });
        }

        claim(customer, voucher).andExpect(status().isCreated());
        assertThat(balance(customer)).isEqualTo(60);
        assertThat(remaining(voucher)).isEqualTo(4);
    }

    private ResultActions claim(CustomerResponse customer, Voucher voucher) throws Exception {
        return mvc.perform(post("/api/vouchers/{id}/claims", voucher.getId())
                .with(httpBasic(customer.email(), "password123"))
                .header("Idempotency-Key", "same-key"));
    }
}
