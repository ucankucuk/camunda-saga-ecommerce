package io.github.ucankucuk.saga.inventory.domain;

/** A business rule violation: the order wants more units than are available. */
public class InsufficientStockException extends RuntimeException {

    private final transient ProductId productId;
    private final int requested;
    private final int available;

    public InsufficientStockException(ProductId productId, int requested, int available) {
        super("Product " + productId + ": " + requested + " requested, only " + available + " available");
        this.productId = productId;
        this.requested = requested;
        this.available = available;
    }

    public ProductId productId() {
        return productId;
    }

    public int requested() {
        return requested;
    }

    public int available() {
        return available;
    }
}
