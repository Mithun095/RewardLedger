package com.rewardledger.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 255) String email,
        // BCrypt accepts at most 72 bytes, and plain ASCII is one byte per character
        @NotBlank @Size(min = 8, max = 64)
        @Pattern(regexp = "[ -~]*", message = "must use only English letters, digits and symbols") String password) {
}
