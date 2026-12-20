package io.github.ucankucuk.saga.payment.adapter.out.persistence;

import io.github.ucankucuk.saga.payment.domain.PaymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "payment")
class PaymentJpaEntity {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false, unique = true)
    private UUID orderId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PaymentStatus status;

    @Column(name = "authorization_code", length = 64)
    private String authorizationCode;

    @Column(name = "decline_reason", length = 500)
    private String declineReason;

    @Version
    private long version;

    protected PaymentJpaEntity() {}

    PaymentJpaEntity(
            UUID id,
            UUID orderId,
            UUID customerId,
            BigDecimal amount,
            String currency,
            PaymentStatus status,
            String authorizationCode,
            String declineReason) {
        this.id = id;
        this.orderId = orderId;
        this.customerId = customerId;
        this.amount = amount;
        this.currency = currency;
        this.status = status;
        this.authorizationCode = authorizationCode;
        this.declineReason = declineReason;
    }

    /** Only the status changes after a payment was recorded. */
    void updateStatus(PaymentStatus status) {
        this.status = status;
    }

    UUID getId() {
        return id;
    }

    UUID getOrderId() {
        return orderId;
    }

    UUID getCustomerId() {
        return customerId;
    }

    BigDecimal getAmount() {
        return amount;
    }

    String getCurrency() {
        return currency;
    }

    PaymentStatus getStatus() {
        return status;
    }

    String getAuthorizationCode() {
        return authorizationCode;
    }

    String getDeclineReason() {
        return declineReason;
    }
}
