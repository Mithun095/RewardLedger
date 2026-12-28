package com.rewardledger.wallet;

import java.security.Principal;

import com.rewardledger.customer.CustomerService;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** "me" always means the logged-in customer, so nobody can ask for someone else's wallet. */
@RestController
@RequestMapping("/api/me")
public class WalletController {

    private final WalletService walletService;
    private final CustomerService customerService;

    public WalletController(WalletService walletService, CustomerService customerService) {
        this.walletService = walletService;
        this.customerService = customerService;
    }

    @GetMapping("/wallet")
    public WalletResponse wallet(Principal principal) {
        return walletService.getWallet(customerId(principal));
    }

    @GetMapping("/transactions")
    public PagedModel<TransactionResponse> transactions(Principal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(walletService.getTransactions(customerId(principal), page, size));
    }

    private Long customerId(Principal principal) {
        return customerService.getByEmail(principal.getName()).getId();
    }
}
