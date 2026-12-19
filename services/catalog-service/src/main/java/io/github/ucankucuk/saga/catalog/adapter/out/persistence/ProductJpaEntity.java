package io.github.ucankucuk.saga.catalog.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "product")
class ProductJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 32)
    private String sku;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "price_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal priceAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private boolean active;

    @Version
    private long version;

    protected ProductJpaEntity() {}

    ProductJpaEntity(UUID id, String sku, String name, BigDecimal priceAmount, String currency, boolean active) {
        this.id = id;
        this.sku = sku;
        this.name = name;
        this.priceAmount = priceAmount;
        this.currency = currency;
        this.active = active;
    }

    void update(String name, BigDecimal priceAmount, boolean active) {
        this.name = name;
        this.priceAmount = priceAmount;
        this.active = active;
    }

    UUID getId() {
        return id;
    }

    String getSku() {
        return sku;
    }

    String getName() {
        return name;
    }

    BigDecimal getPriceAmount() {
        return priceAmount;
    }

    String getCurrency() {
        return currency;
    }

    boolean isActive() {
        return active;
    }
}
