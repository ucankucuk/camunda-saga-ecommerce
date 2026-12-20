package io.github.ucankucuk.saga.customer.adapter.out.persistence;

import io.github.ucankucuk.saga.customer.domain.CustomerStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "customer")
class CustomerJpaEntity {

    @Id
    private UUID id;

    @Column(name = "full_name", nullable = false, length = 200)
    private String fullName;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Embedded
    private ShippingAddressEmbeddable shippingAddress;

    @Column(name = "credit_limit_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal creditLimitAmount;

    @Column(name = "credit_limit_currency", nullable = false, length = 3)
    private String creditLimitCurrency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private CustomerStatus status;

    @Version
    private long version;

    protected CustomerJpaEntity() {}

    CustomerJpaEntity(
            UUID id,
            String fullName,
            String email,
            ShippingAddressEmbeddable shippingAddress,
            BigDecimal creditLimitAmount,
            String creditLimitCurrency,
            CustomerStatus status) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.shippingAddress = shippingAddress;
        this.creditLimitAmount = creditLimitAmount;
        this.creditLimitCurrency = creditLimitCurrency;
        this.status = status;
    }

    /** Copies the fields that can change after registration. Id, name and email never change. */
    void update(ShippingAddressEmbeddable shippingAddress, BigDecimal creditLimitAmount, CustomerStatus status) {
        this.shippingAddress = shippingAddress;
        this.creditLimitAmount = creditLimitAmount;
        this.status = status;
    }

    UUID getId() {
        return id;
    }

    String getFullName() {
        return fullName;
    }

    String getEmail() {
        return email;
    }

    ShippingAddressEmbeddable getShippingAddress() {
        return shippingAddress;
    }

    BigDecimal getCreditLimitAmount() {
        return creditLimitAmount;
    }

    String getCreditLimitCurrency() {
        return creditLimitCurrency;
    }

    CustomerStatus getStatus() {
        return status;
    }
}
