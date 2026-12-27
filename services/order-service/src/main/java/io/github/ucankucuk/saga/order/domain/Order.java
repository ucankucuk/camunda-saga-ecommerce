package io.github.ucankucuk.saga.order.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * A customer's order. Aggregate root of the order service: it owns its lines, computes its total and
 * records the outcome of the checkout saga.
 *
 * <p>Invariants: at least one line, each product at most once, all prices in one currency, a
 * rejection reason exactly when the order is rejected.
 */
public final class Order {

    private final OrderId id;
    private final IdempotencyKey idempotencyKey;
    private final CustomerId customerId;
    private final PostalAddress shippingAddress;
    private final List<OrderLine> lines;
    private OrderStatus status;
    private String rejectionReason;

    private Order(
            OrderId id,
            IdempotencyKey idempotencyKey,
            CustomerId customerId,
            PostalAddress shippingAddress,
            List<OrderLine> lines,
            OrderStatus status,
            String rejectionReason) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotency key must not be null");
        this.customerId = Objects.requireNonNull(customerId, "customer id must not be null");
        this.shippingAddress = Objects.requireNonNull(shippingAddress, "shipping address must not be null");
        this.lines = List.copyOf(Objects.requireNonNull(lines, "lines must not be null"));
        this.status = Objects.requireNonNull(status, "status must not be null");
        requireValidLines(this.lines);
        if ((status == OrderStatus.REJECTED) == (rejectionReason == null || rejectionReason.isBlank())) {
            throw new IllegalArgumentException("a reason is required exactly for a rejected order");
        }
        this.rejectionReason = rejectionReason;
    }

    /** Places a new order. The checkout saga then confirms or rejects it. */
    public static Order place(
            IdempotencyKey idempotencyKey,
            CustomerId customerId,
            PostalAddress shippingAddress,
            List<OrderLine> lines) {
        return new Order(
                OrderId.newId(), idempotencyKey, customerId, shippingAddress, lines, OrderStatus.PENDING, null);
    }

    /** Rebuilds an order from stored state, for example in a persistence adapter. */
    public static Order restore(
            OrderId id,
            IdempotencyKey idempotencyKey,
            CustomerId customerId,
            PostalAddress shippingAddress,
            List<OrderLine> lines,
            OrderStatus status,
            String rejectionReason) {
        return new Order(id, idempotencyKey, customerId, shippingAddress, lines, status, rejectionReason);
    }

    private static void requireValidLines(List<OrderLine> lines) {
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("an order needs at least one line");
        }
        var products = new HashSet<ProductId>();
        for (var line : lines) {
            if (!products.add(line.productId())) {
                throw new IllegalArgumentException("product " + line.productId() + " appears twice");
            }
        }
        if (lines.stream().map(line -> line.unitPrice().currency()).distinct().count() > 1) {
            throw new IllegalArgumentException("all lines of an order must use the same currency");
        }
    }

    public Money total() {
        return lines.stream()
                .map(OrderLine::lineTotal)
                .reduce(Money.zero(lines.getFirst().unitPrice().currency()), Money::plus);
    }

    /** Whether a repeated request with the same idempotency key asks for this very order. */
    public boolean isSameRequest(CustomerId customerId, Map<ProductId, Integer> quantities) {
        var ownQuantities = lines.stream().collect(Collectors.toMap(OrderLine::productId, OrderLine::quantity));
        return this.customerId.equals(customerId) && ownQuantities.equals(quantities);
    }

    /** The saga finished every step. Repeating it does nothing. */
    public void confirm() {
        if (status == OrderStatus.CONFIRMED) {
            return;
        }
        requirePending("confirm");
        status = OrderStatus.CONFIRMED;
    }

    /** The saga failed and compensated. Repeating it keeps the first reason. */
    public void reject(String reason) {
        if (status == OrderStatus.REJECTED) {
            return;
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("a rejection needs a reason");
        }
        requirePending("reject");
        status = OrderStatus.REJECTED;
        rejectionReason = reason.strip();
    }

    private void requirePending(String action) {
        if (status != OrderStatus.PENDING) {
            throw new IllegalOrderStateException(id, status, action);
        }
    }

    public OrderId id() {
        return id;
    }

    public IdempotencyKey idempotencyKey() {
        return idempotencyKey;
    }

    public CustomerId customerId() {
        return customerId;
    }

    public PostalAddress shippingAddress() {
        return shippingAddress;
    }

    public List<OrderLine> lines() {
        return lines;
    }

    public OrderStatus status() {
        return status;
    }

    public Optional<String> rejectionReason() {
        return Optional.ofNullable(rejectionReason);
    }
}
