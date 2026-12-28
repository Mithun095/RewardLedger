package com.rewardledger.wallet;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Sent by the shop's billing system after a customer pays. */
public record PurchaseRequest(
        @NotBlank @Email String customerEmail,
        @NotBlank @Size(max = 50) String orderId,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount) {
}
