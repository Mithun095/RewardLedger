package com.rewardledger.common;

import java.util.Map;
import java.util.TreeMap;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Turns exceptions from any controller into a consistent JSON error (RFC 9457 problem details). */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    ProblemDetail handleBusiness(BusinessException ex) {
        return problem(ex.code(), ex.getMessage());
    }

    /** Last line of defence: two requests raced and a UNIQUE constraint stopped the second one. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleConstraint(DataIntegrityViolationException ex) {
        logger.warn("Database constraint rejected a request", ex);
        return problem(ErrorCode.DUPLICATE_REFERENCE, "The request conflicts with existing data");
    }

    /**
     * The row stayed locked too long, or MySQL broke a deadlock. Everything was rolled back, so the client can
     * safely send the same request again.
     */
    @ExceptionHandler(PessimisticLockingFailureException.class)
    ResponseEntity<ProblemDetail> handleBusyRow(PessimisticLockingFailureException ex) {
        logger.warn("Could not get a row lock: " + ex.getMessage());
        return ResponseEntity.status(ErrorCode.TRY_AGAIN.status())
                .header(HttpHeaders.RETRY_AFTER, "1")
                .body(problem(ErrorCode.TRY_AGAIN, "Busy right now, please try again"));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new TreeMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));

        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed");
        body.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(body);
    }

    private ProblemDetail problem(ErrorCode code, String message) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(code.status(), message);
        body.setProperty("code", code.name());
        return body;
    }
}
