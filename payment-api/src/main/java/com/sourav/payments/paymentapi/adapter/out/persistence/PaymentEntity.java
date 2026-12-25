package com.sourav.payments.paymentapi.adapter.out.persistence;

import com.sourav.payments.paymentapi.domain.PaymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.ACCOUNT_LENGTH;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.AMOUNT_PRECISION;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.AMOUNT_SCALE;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.COL_CREATED_AT;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.COL_CREDITOR_ACCOUNT;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.COL_DEBTOR_ACCOUNT;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.COL_IDEMPOTENCY_KEY;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.COL_UPDATED_AT;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.CURRENCY_LENGTH;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.IDEMPOTENCY_KEY_LENGTH;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.TABLE_PAYMENTS;

@Entity
@Table(name = TABLE_PAYMENTS)
@Getter(AccessLevel.PACKAGE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class PaymentEntity {

    @Id
    private UUID id;

    @Column(name = COL_IDEMPOTENCY_KEY, nullable = false, updatable = false, length = IDEMPOTENCY_KEY_LENGTH)
    private String idempotencyKey;

    @Column(nullable = false, updatable = false, precision = AMOUNT_PRECISION, scale = AMOUNT_SCALE)
    private BigDecimal amount;

    @Column(nullable = false, updatable = false, length = CURRENCY_LENGTH)
    private String currency;

    @Column(name = COL_DEBTOR_ACCOUNT, nullable = false, updatable = false, length = ACCOUNT_LENGTH)
    private String debtorAccount;

    @Column(name = COL_CREDITOR_ACCOUNT, nullable = false, updatable = false, length = ACCOUNT_LENGTH)
    private String creditorAccount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    @Column(name = COL_CREATED_AT, nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = COL_UPDATED_AT, nullable = false)
    private Instant updatedAt;

    // Null until first persisted: this is how Spring Data tells new entities apart,
    // because the id is assigned by the domain before saving. Also guards against lost updates.
    @Version
    @Getter(AccessLevel.NONE)
    private Long version;

    PaymentEntity(UUID id, String idempotencyKey, BigDecimal amount, String currency, String debtorAccount,
                  String creditorAccount, PaymentStatus status, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.amount = amount;
        this.currency = currency;
        this.debtorAccount = debtorAccount;
        this.creditorAccount = creditorAccount;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    void updateStatus(PaymentStatus status, Instant updatedAt) {
        this.status = status;
        this.updatedAt = updatedAt;
    }
}
