package com.sourav.payments.paymentapi.application;

import com.sourav.payments.paymentapi.application.port.out.PaymentRepository;
import com.sourav.payments.paymentapi.domain.Money;
import com.sourav.payments.paymentapi.domain.Payment;
import com.sourav.payments.paymentapi.domain.PaymentId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static com.sourav.payments.paymentapi.application.ApplicationConstants.LOG_PAYMENT_CREATED;

/** Use cases of the payment API: create a payment and look it up. */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository payments;

    PaymentService(PaymentRepository payments) {
        this.payments = payments;
    }

    @Transactional
    public Payment createPayment(CreatePaymentCommand command) {
        Money money = Money.of(command.amount(), command.currency());
        Payment payment = Payment.create(money, command.debtorAccount(), command.creditorAccount(), now());
        payments.save(payment);
        log.info(LOG_PAYMENT_CREATED, payment.id(), money.amount(), money.currency());
        return payment;
    }

    @Transactional(readOnly = true)
    public Payment getPayment(PaymentId id) {
        return payments.findById(id).orElseThrow(() -> new PaymentNotFoundException(id));
    }

    // PostgreSQL stores microseconds; truncating keeps the returned and stored values identical.
    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
