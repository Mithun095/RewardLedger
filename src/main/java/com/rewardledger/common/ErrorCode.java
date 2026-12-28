package com.rewardledger.common;

import org.springframework.http.HttpStatus;

/** Every reason we give for rejecting a request, with the HTTP status it maps to. */
public enum ErrorCode {
    NOT_FOUND(HttpStatus.NOT_FOUND),
    EMAIL_ALREADY_REGISTERED(HttpStatus.CONFLICT),
    DUPLICATE_REFERENCE(HttpStatus.CONFLICT),
    INSUFFICIENT_POINTS(HttpStatus.CONFLICT),
    VOUCHER_SOLD_OUT(HttpStatus.CONFLICT),
    VOUCHER_UNAVAILABLE(HttpStatus.CONFLICT),
    CLAIM_LIMIT_REACHED(HttpStatus.CONFLICT),
    INVALID_CLAIM_STATE(HttpStatus.CONFLICT),
    TRY_AGAIN(HttpStatus.SERVICE_UNAVAILABLE);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
