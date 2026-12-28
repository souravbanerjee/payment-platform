package com.sourav.payments.paymentapi.application;

import com.sourav.payments.paymentapi.application.port.out.DuplicateIdempotencyKeyException;
import com.sourav.payments.paymentapi.application.port.out.PaymentOutbox;
import com.sourav.payments.paymentapi.application.port.out.PaymentRepository;
import com.sourav.payments.paymentapi.domain.Money;
import com.sourav.payments.paymentapi.domain.Payment;
import com.sourav.payments.paymentapi.domain.PaymentId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static com.sourav.payments.paymentapi.application.ApplicationConstants.LOG_PAYMENT_ALREADY_EXISTS;
import static com.sourav.payments.paymentapi.application.ApplicationConstants.LOG_PAYMENT_CREATED;

/** Use cases of the payment API: create a payment and look it up. */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository payments;
    private final PaymentOutbox outbox;
    private final TransactionOperations transaction;

    PaymentService(PaymentRepository payments, PaymentOutbox outbox, TransactionOperations transaction) {
        this.payments = payments;
        this.outbox = outbox;
        this.transaction = transaction;
    }

    /**
     * Creates a payment, or returns the original one if the idempotency key was already used.
     *
     * <p>Not {@code @Transactional} on purpose: only the payment and its outbox event share a transaction,
     * the lookups run in their own. If the insert fails on a duplicate key, PostgreSQL aborts that
     * transaction, so the original payment has to be read in a new one.
     *
     * @throws IdempotencyKeyReusedException if the original payment has different details
     */
    public CreatePaymentResult createPayment(CreatePaymentCommand command) {
        Money money = Money.of(command.amount(), command.currency());
        Payment payment = Payment.create(command.idempotencyKey(), money,
                command.debtorAccount(), command.creditorAccount(), now());

        var existing = payments.findByIdempotencyKey(command.idempotencyKey());
        if (existing.isPresent()) {
            return originalPayment(existing.get(), payment);
        }

        try {
            // Both or neither: a stored payment always has its event.
            transaction.executeWithoutResult(status -> {
                payments.save(payment);
                outbox.addPaymentCreated(payment);
            });
        } catch (DuplicateIdempotencyKeyException e) {
            // Another request with the same key was stored after the lookup above.
            var original = payments.findByIdempotencyKey(command.idempotencyKey()).orElseThrow(() -> e);
            return originalPayment(original, payment);
        }
        log.info(LOG_PAYMENT_CREATED, payment.id(), money.amount(), money.currency());
        return new CreatePaymentResult(payment, true);
    }

    private static CreatePaymentResult originalPayment(Payment original, Payment requested) {
        if (!original.hasSameDetailsAs(requested)) {
            throw new IdempotencyKeyReusedException();
        }
        log.info(LOG_PAYMENT_ALREADY_EXISTS, original.id());
        return new CreatePaymentResult(original, false);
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
