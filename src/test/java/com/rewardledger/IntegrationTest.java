package com.rewardledger;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import com.rewardledger.customer.CustomerResponse;
import com.rewardledger.customer.CustomerService;
import com.rewardledger.customer.RegisterRequest;
import com.rewardledger.voucher.Voucher;
import com.rewardledger.voucher.VoucherRepository;
import com.rewardledger.wallet.PurchaseRequest;
import com.rewardledger.wallet.WalletService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Shared setup: the full application on a real MySQL. Every test creates its own data. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTest {

    @Autowired
    protected CustomerService customerService;

    @Autowired
    protected WalletService walletService;

    @Autowired
    protected VoucherRepository vouchers;

    protected CustomerResponse newCustomer() {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        return customerService.register(new RegisterRequest("Test User", email, "password123"));
    }

    /** New customers are BRONZE, so spending 10x earns exactly x points. */
    protected CustomerResponse newCustomerWithPoints(long points) {
        CustomerResponse customer = newCustomer();
        walletService.earnFromPurchase(new PurchaseRequest(
                customer.email(), UUID.randomUUID().toString(), BigDecimal.valueOf(points * 10)));
        return customer;
    }

    protected Voucher newVoucher(long cost, int quantity, int maxPerCustomer) {
        return vouchers.save(new Voucher("Coffee", "Free coffee", cost, quantity, maxPerCustomer,
                Instant.now().plus(Duration.ofDays(30))));
    }

    protected int remaining(Voucher voucher) {
        return vouchers.findById(voucher.getId()).orElseThrow().getRemainingQuantity();
    }

    protected long balance(CustomerResponse customer) {
        return walletService.getWallet(customer.id()).balance();
    }
}
