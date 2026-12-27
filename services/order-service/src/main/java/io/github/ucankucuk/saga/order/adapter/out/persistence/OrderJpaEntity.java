package io.github.ucankucuk.saga.order.adapter.out.persistence;

import io.github.ucankucuk.saga.order.domain.OrderStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** "order" is a reserved word in SQL, so the table is called orders. */
@Entity
@Table(name = "orders")
class OrderJpaEntity {

    @Id
    private UUID id;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 100)
    private String idempotencyKey;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Embedded
    private ShippingAddressEmbeddable shippingAddress;

    /** Lines never change after placement; the order column keeps them in the order they were placed. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "order_line", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "line_no")
    private List<OrderLineEmbeddable> lines = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private OrderStatus status;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Version
    private long version;

    protected OrderJpaEntity() {}

    OrderJpaEntity(
            UUID id,
            String idempotencyKey,
            UUID customerId,
            ShippingAddressEmbeddable shippingAddress,
            List<OrderLineEmbeddable> lines,
            OrderStatus status,
            String rejectionReason) {
        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.customerId = customerId;
        this.shippingAddress = shippingAddress;
        this.lines = new ArrayList<>(lines);
        this.status = status;
        this.rejectionReason = rejectionReason;
    }

    void update(OrderStatus status, String rejectionReason) {
        this.status = status;
        this.rejectionReason = rejectionReason;
    }

    UUID getId() {
        return id;
    }

    String getIdempotencyKey() {
        return idempotencyKey;
    }

    UUID getCustomerId() {
        return customerId;
    }

    ShippingAddressEmbeddable getShippingAddress() {
        return shippingAddress;
    }

    List<OrderLineEmbeddable> getLines() {
        return lines;
    }

    OrderStatus getStatus() {
        return status;
    }

    String getRejectionReason() {
        return rejectionReason;
    }
}
