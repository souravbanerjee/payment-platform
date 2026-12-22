package com.sourav.payments.paymentapi.adapter.out.persistence;

import com.sourav.payments.paymentapi.domain.PaymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.*;

@Entity
@Table(name = TABLE_PAYMENTS)
class PaymentEntity {

    @Id
    private UUID id;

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
    private Long version;

    protected PaymentEntity() {
    }

    PaymentEntity(UUID id, BigDecimal amount, String currency, String debtorAccount,
                  String creditorAccount, PaymentStatus status, Instant createdAt, Instant updatedAt) {
        this.id = id;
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

    UUID getId() {
        return id;
    }

    BigDecimal getAmount() {
        return amount;
    }

    String getCurrency() {
        return currency;
    }

    String getDebtorAccount() {
        return debtorAccount;
    }

    String getCreditorAccount() {
        return creditorAccount;
    }

    PaymentStatus getStatus() {
        return status;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}
