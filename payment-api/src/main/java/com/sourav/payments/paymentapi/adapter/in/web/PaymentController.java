package com.sourav.payments.paymentapi.adapter.in.web;

import com.sourav.payments.paymentapi.application.CreatePaymentCommand;
import com.sourav.payments.paymentapi.application.PaymentService;
import com.sourav.payments.paymentapi.domain.IdempotencyKey;
import com.sourav.payments.paymentapi.domain.InvalidPaymentException;
import com.sourav.payments.paymentapi.domain.PaymentId;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.UUID;

import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.HEADER_IDEMPOTENCY_KEY;
import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.MSG_HEADER_SENT_MORE_THAN_ONCE;

/**
 * Payments REST API, version 1. The version comes from the path ({@code /api/v1/payments})
 * and is resolved by Spring's built-in API versioning (see {@code spring.mvc.apiversion} in application.yml).
 */
@RestController
@RequestMapping("/api/{version}/payments")
class PaymentController {

    private final PaymentService paymentService;

    PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /**
     * Returns 201 for a new payment, or 200 with the original payment if the Idempotency-Key was already used.
     * The Location header points to the payment in both cases.
     */
    @PostMapping(version = "1")
    ResponseEntity<PaymentResponse> create(
            @RequestHeader(HEADER_IDEMPOTENCY_KEY) String idempotencyKey,
            @RequestHeader HttpHeaders headers,
            @Valid @RequestBody CreatePaymentRequest request) {
        // Spring joins repeated headers into one "a,b" value, which would pass as a valid key.
        if (headers.getOrEmpty(HEADER_IDEMPOTENCY_KEY).size() > 1) {
            throw new InvalidPaymentException(MSG_HEADER_SENT_MORE_THAN_ONCE.formatted(HEADER_IDEMPOTENCY_KEY));
        }
        var result = paymentService.createPayment(new CreatePaymentCommand(
                new IdempotencyKey(idempotencyKey), request.amount(), request.currency(),
                request.debtorAccount(), request.creditorAccount()));
        var body = PaymentResponse.from(result.payment());
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(body.id()).toUri();
        var status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).location(location).body(body);
    }

    @GetMapping(path = "/{id}", version = "1")
    PaymentResponse get(@PathVariable UUID id) {
        return PaymentResponse.from(paymentService.getPayment(new PaymentId(id)));
    }
}
