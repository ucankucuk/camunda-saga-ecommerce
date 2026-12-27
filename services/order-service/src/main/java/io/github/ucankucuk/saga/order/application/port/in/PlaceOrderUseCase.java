package io.github.ucankucuk.saga.order.application.port.in;

import io.github.ucankucuk.saga.order.domain.CustomerId;
import io.github.ucankucuk.saga.order.domain.IdempotencyKey;
import io.github.ucankucuk.saga.order.domain.Order;
import io.github.ucankucuk.saga.order.domain.PostalAddress;
import io.github.ucankucuk.saga.order.domain.ProductId;
import java.util.Map;
import java.util.Optional;

/**
 * Places an order after checking the customer and the products with their owning services. A repeated
 * request with the same idempotency key returns the order of the first request.
 */
public interface PlaceOrderUseCase {

    PlacementResult placeOrder(PlaceOrderCommand command);

    /**
     * @param quantities the requested quantity per product
     * @param shippingAddress the delivery address; empty means the customer's stored address
     */
    record PlaceOrderCommand(
            IdempotencyKey idempotencyKey,
            CustomerId customerId,
            Map<ProductId, Integer> quantities,
            Optional<PostalAddress> shippingAddress) {

        public PlaceOrderCommand {
            quantities = Map.copyOf(quantities);
            if (quantities.isEmpty()) {
                throw new IllegalArgumentException("an order needs at least one line");
            }
        }
    }

    /** The order and whether this call placed it or found it from an earlier call. */
    record PlacementResult(Order order, boolean created) {}
}
