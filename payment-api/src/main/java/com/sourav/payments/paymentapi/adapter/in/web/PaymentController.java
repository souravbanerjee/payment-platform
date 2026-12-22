package com.sourav.payments.paymentapi.adapter.in.web;

import com.sourav.payments.paymentapi.application.CreatePaymentCommand;
import com.sourav.payments.paymentapi.application.PaymentService;
import com.sourav.payments.paymentapi.domain.PaymentId;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.UUID;

import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.ID_PATH;
import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.PAYMENTS_PATH;

@RestController
@RequestMapping(PAYMENTS_PATH)
class PaymentController {

    private final PaymentService paymentService;

    PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** Creates a payment and returns 201 with a Location header pointing to it. */
    @PostMapping
    ResponseEntity<PaymentResponse> create(@Valid @RequestBody CreatePaymentRequest request) {
        var payment = paymentService.createPayment(new CreatePaymentCommand(
                request.amount(), request.currency(), request.debtorAccount(), request.creditorAccount()));
        var body = PaymentResponse.from(payment);
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path(ID_PATH).buildAndExpand(body.id()).toUri();
        return ResponseEntity.created(location).body(body);
    }

    @GetMapping(ID_PATH)
    PaymentResponse get(@PathVariable UUID id) {
        return PaymentResponse.from(paymentService.getPayment(new PaymentId(id)));
    }
}
