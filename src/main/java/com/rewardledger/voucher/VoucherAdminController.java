package com.rewardledger.voucher;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/vouchers")
public class VoucherAdminController {

    private final VoucherService voucherService;

    public VoucherAdminController(VoucherService voucherService) {
        this.voucherService = voucherService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VoucherResponse create(@Valid @RequestBody CreateVoucherRequest request) {
        return voucherService.create(request);
    }

    @PostMapping("/{id}/restock")
    public VoucherResponse restock(@PathVariable Long id, @Valid @RequestBody RestockRequest request) {
        return voucherService.restock(id, request.quantity());
    }

    @PostMapping("/{id}/deactivate")
    public VoucherResponse deactivate(@PathVariable Long id) {
        return voucherService.deactivate(id);
    }
}
