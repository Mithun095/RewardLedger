package com.rewardledger.claim;

import java.security.Principal;

import com.rewardledger.customer.CustomerService;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ClaimController {

    private final ClaimService claimService;
    private final CustomerService customerService;

    public ClaimController(ClaimService claimService, CustomerService customerService) {
        this.claimService = claimService;
        this.customerService = customerService;
    }

    @PostMapping("/vouchers/{voucherId}/claims")
    @ResponseStatus(HttpStatus.CREATED)
    public ClaimResponse claim(Principal principal, @PathVariable Long voucherId,
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 64) String idempotencyKey) {
        return claimService.claim(customerId(principal), voucherId, idempotencyKey);
    }

    @GetMapping("/me/claims")
    public PagedModel<ClaimResponse> myClaims(Principal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(claimService.listForCustomer(customerId(principal), page, size));
    }

    @PostMapping("/me/claims/{claimId}/cancel")
    public ClaimResponse cancel(Principal principal, @PathVariable Long claimId) {
        return claimService.cancel(customerId(principal), claimId);
    }

    @PostMapping("/admin/claims/{code}/redeem")
    public ClaimResponse redeem(@PathVariable String code) {
        return claimService.redeem(code);
    }

    private Long customerId(Principal principal) {
        return customerService.getByEmail(principal.getName()).getId();
    }
}
