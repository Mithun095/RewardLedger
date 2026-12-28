package com.rewardledger.voucher;

import java.time.Instant;

import com.rewardledger.common.BusinessException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VoucherService {

    private final VoucherRepository vouchers;

    public VoucherService(VoucherRepository vouchers) {
        this.vouchers = vouchers;
    }

    @Transactional(readOnly = true)
    public Page<VoucherResponse> listAvailable(int page, int size) {
        return vouchers.findByActiveTrueAndExpiresAtAfterOrderById(Instant.now(), PageRequest.of(page, size))
                .map(VoucherResponse::from);
    }

    @Transactional(readOnly = true)
    public VoucherResponse get(Long id) {
        return vouchers.findById(id).map(VoucherResponse::from)
                .orElseThrow(() -> BusinessException.notFound("Voucher"));
    }

    @Transactional
    public VoucherResponse create(CreateVoucherRequest request) {
        Voucher voucher = new Voucher(request.name(), request.description(), request.pointsCost(),
                request.quantity(), request.maxPerCustomer(), request.expiresAt());
        return VoucherResponse.from(vouchers.save(voucher));
    }

    /** Locks the row too, otherwise a claim happening at the same moment could be overwritten. */
    @Transactional
    public VoucherResponse restock(Long id, int quantity) {
        Voucher voucher = lock(id);
        voucher.restock(quantity);
        return VoucherResponse.from(voucher);
    }

    @Transactional
    public VoucherResponse deactivate(Long id) {
        Voucher voucher = lock(id);
        voucher.deactivate();
        return VoucherResponse.from(voucher);
    }

    private Voucher lock(Long id) {
        return vouchers.findByIdForUpdate(id).orElseThrow(() -> BusinessException.notFound("Voucher"));
    }
}
