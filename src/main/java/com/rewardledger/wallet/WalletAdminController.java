package com.rewardledger.wallet;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class WalletAdminController {

    private final WalletService walletService;

    public WalletAdminController(WalletService walletService) {
        this.walletService = walletService;
    }

    @PostMapping("/purchases")
    public TransactionResponse recordPurchase(@Valid @RequestBody PurchaseRequest request) {
        return walletService.earnFromPurchase(request);
    }

    @GetMapping("/customers/{customerId}/audit")
    public AuditResponse audit(@PathVariable Long customerId) {
        return walletService.audit(customerId);
    }
}
