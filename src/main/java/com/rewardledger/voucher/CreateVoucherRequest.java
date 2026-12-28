package com.rewardledger.voucher;

import java.time.Instant;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateVoucherRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 500) String description,
        @NotNull @Positive Long pointsCost,
        @NotNull @Positive Integer quantity,
        @NotNull @Positive Integer maxPerCustomer,
        @NotNull @Future Instant expiresAt) {
}
