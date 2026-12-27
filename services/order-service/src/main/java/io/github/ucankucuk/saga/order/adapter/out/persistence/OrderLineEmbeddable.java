package io.github.ucankucuk.saga.order.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.util.UUID;

/** One row of the order_line table. */
@Embeddable
class OrderLineEmbeddable {

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(nullable = false, length = 64)
    private String sku;

    @Column(name = "product_name", nullable = false, length = 200)
    private String productName;

    @Column(name = "unit_price_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitPriceAmount;

    @Column(name = "unit_price_currency", nullable = false, length = 3)
    private String unitPriceCurrency;

    @Column(nullable = false)
    private int quantity;

    protected OrderLineEmbeddable() {}

    OrderLineEmbeddable(
            UUID productId,
            String sku,
            String productName,
            BigDecimal unitPriceAmount,
            String unitPriceCurrency,
            int quantity) {
        this.productId = productId;
        this.sku = sku;
        this.productName = productName;
        this.unitPriceAmount = unitPriceAmount;
        this.unitPriceCurrency = unitPriceCurrency;
        this.quantity = quantity;
    }

    UUID getProductId() {
        return productId;
    }

    String getSku() {
        return sku;
    }

    String getProductName() {
        return productName;
    }

    BigDecimal getUnitPriceAmount() {
        return unitPriceAmount;
    }

    String getUnitPriceCurrency() {
        return unitPriceCurrency;
    }

    int getQuantity() {
        return quantity;
    }
}
