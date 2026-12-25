package com.sourav.payments.paymentapi.adapter.in.web;

import com.sourav.payments.paymentapi.application.IdempotencyKeyReusedException;
import com.sourav.payments.paymentapi.application.PaymentNotFoundException;
import com.sourav.payments.paymentapi.domain.InvalidPaymentException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.TITLE_IDEMPOTENCY_KEY_REUSED;
import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.TITLE_INVALID_PAYMENT;
import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.TITLE_PAYMENT_NOT_FOUND;

/**
 * Maps errors to RFC 9457 Problem Details. The base class already covers Spring MVC errors
 * such as bean validation failures and malformed JSON.
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler
    ProblemDetail handle(PaymentNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, TITLE_PAYMENT_NOT_FOUND, e);
    }

    @ExceptionHandler
    ProblemDetail handle(InvalidPaymentException e) {
        return problem(HttpStatus.BAD_REQUEST, TITLE_INVALID_PAYMENT, e);
    }

    @ExceptionHandler
    ProblemDetail handle(IdempotencyKeyReusedException e) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, TITLE_IDEMPOTENCY_KEY_REUSED, e);
    }

    private static ProblemDetail problem(HttpStatus status, String title, Exception e) {
        var problem = ProblemDetail.forStatusAndDetail(status, e.getMessage());
        problem.setTitle(title);
        return problem;
    }
}
