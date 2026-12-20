package io.github.ucankucuk.saga.inventory.domain;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The stock of one product and the units reserved for orders. Aggregate root of the inventory.
 *
 * <p>Invariant: the reserved quantity never exceeds the quantity on hand, so a product cannot be
 * sold twice. Reserving and releasing are idempotent per order, because a saga step may be retried.
 */
public final class StockItem {

    private final ProductId productId;
    private int quantityOnHand;
    private final Map<OrderId, Reservation> reservations = new LinkedHashMap<>();

    private StockItem(ProductId productId, int quantityOnHand, Collection<Reservation> reservations) {
        this.productId = Objects.requireNonNull(productId, "product id must not be null");
        if (quantityOnHand < 0) {
            throw new IllegalArgumentException("quantity on hand must not be negative: " + quantityOnHand);
        }
        this.quantityOnHand = quantityOnHand;
        reservations.forEach(reservation -> this.reservations.put(reservation.orderId(), reservation));
        if (reservedQuantity() > quantityOnHand) {
            throw new IllegalArgumentException("reserved quantity exceeds quantity on hand for product " + productId);
        }
    }

    /** Starts tracking the stock of a product. */
    public static StockItem create(ProductId productId, int initialQuantity) {
        return new StockItem(productId, initialQuantity, List.of());
    }

    /** Rebuilds a stock item from stored state, for example in a persistence adapter. */
    public static StockItem restore(ProductId productId, int quantityOnHand, Collection<Reservation> reservations) {
        return new StockItem(productId, quantityOnHand, reservations);
    }

    /** Goods arrived at the warehouse. */
    public void receive(int quantity) {
        requirePositive(quantity);
        this.quantityOnHand += quantity;
    }

    /**
     * Holds units for an order. Repeating the same reservation has no effect; asking for a different
     * quantity for the same order is a conflict.
     */
    public void reserve(OrderId orderId, int quantity) {
        Objects.requireNonNull(orderId, "order id must not be null");
        requirePositive(quantity);
        var existing = reservations.get(orderId);
        if (existing != null) {
            if (existing.quantity() != quantity) {
                throw new ConflictingReservationException(productId, existing, quantity);
            }
            return;
        }
        if (quantity > availableQuantity()) {
            throw new InsufficientStockException(productId, quantity, availableQuantity());
        }
        reservations.put(orderId, new Reservation(orderId, quantity));
    }

    /** Gives the units of an order back. Releasing an unknown or already released reservation has no effect. */
    public void release(OrderId orderId) {
        reservations.remove(Objects.requireNonNull(orderId, "order id must not be null"));
    }

    public ProductId productId() {
        return productId;
    }

    public int quantityOnHand() {
        return quantityOnHand;
    }

    public int reservedQuantity() {
        return reservations.values().stream().mapToInt(Reservation::quantity).sum();
    }

    public int availableQuantity() {
        return quantityOnHand - reservedQuantity();
    }

    /** The reservations in the order they were made, as a read-only copy. */
    public List<Reservation> reservations() {
        return List.copyOf(reservations.values());
    }

    private static void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive: " + quantity);
        }
    }
}
