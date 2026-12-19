package io.github.ucankucuk.saga.catalog.domain;

import java.util.Objects;

/** A product that can be ordered. Aggregate root of the catalog. */
public final class Product {

    private static final int MAX_NAME_LENGTH = 200;

    private final ProductId id;
    private final Sku sku;
    private String name;
    private Money price;
    private boolean active;

    private Product(ProductId id, Sku sku, String name, Money price, boolean active) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.sku = Objects.requireNonNull(sku, "sku must not be null");
        this.name = validName(name);
        this.price = Objects.requireNonNull(price, "price must not be null");
        this.active = active;
    }

    /** Creates a new, active product. */
    public static Product create(Sku sku, String name, Money price) {
        return new Product(ProductId.newId(), sku, name, price, true);
    }

    /** Rebuilds a product from stored state, for example in a persistence adapter. */
    public static Product restore(ProductId id, Sku sku, String name, Money price, boolean active) {
        return new Product(id, sku, name, price, active);
    }

    public void changePrice(Money newPrice) {
        Objects.requireNonNull(newPrice, "price must not be null");
        if (!newPrice.currency().equals(price.currency())) {
            throw new IllegalArgumentException("currency of a product cannot change");
        }
        this.price = newPrice;
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    public ProductId id() {
        return id;
    }

    public Sku sku() {
        return sku;
    }

    public String name() {
        return name;
    }

    public Money price() {
        return price;
    }

    public boolean isActive() {
        return active;
    }

    private static String validName(String name) {
        if (name == null || name.isBlank() || name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("name must be 1-" + MAX_NAME_LENGTH + " characters");
        }
        return name.strip();
    }
}
