package io.github.ucankucuk.saga.inventory.adapter.out.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "stock_item")
class StockItemJpaEntity {

    @Id
    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "quantity_on_hand", nullable = false)
    private int quantityOnHand;

    /**
     * The reservations are part of the aggregate, so they are an element collection, not a separate
     * entity with its own repository. A change to the collection also increments {@link #version}.
     */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "stock_reservation", joinColumns = @JoinColumn(name = "product_id"))
    private List<ReservationEmbeddable> reservations = new ArrayList<>();

    @Version
    private long version;

    protected StockItemJpaEntity() {}

    StockItemJpaEntity(UUID productId, int quantityOnHand, List<ReservationEmbeddable> reservations) {
        this.productId = productId;
        this.quantityOnHand = quantityOnHand;
        this.reservations.addAll(reservations);
    }

    void update(int quantityOnHand, List<ReservationEmbeddable> reservations) {
        this.quantityOnHand = quantityOnHand;
        this.reservations.clear();
        this.reservations.addAll(reservations);
    }

    UUID getProductId() {
        return productId;
    }

    int getQuantityOnHand() {
        return quantityOnHand;
    }

    List<ReservationEmbeddable> getReservations() {
        return reservations;
    }
}
