package io.github.ucankucuk.saga.order.adapter.in.web;

import io.github.ucankucuk.saga.order.domain.Order;
import io.github.ucankucuk.saga.order.domain.OrderLine;
import java.util.List;

record OrderResponse(
        String id,
        String customerId,
        String status,
        String rejectionReason,
        PostalAddressDto shippingAddress,
        List<Line> lines,
        MoneyDto total) {

    record Line(String productId, String sku, String name, MoneyDto unitPrice, int quantity, MoneyDto lineTotal) {

        static Line from(OrderLine line) {
            return new Line(
                    line.productId().toString(),
                    line.sku(),
                    line.productName(),
                    MoneyDto.from(line.unitPrice()),
                    line.quantity(),
                    MoneyDto.from(line.lineTotal()));
        }
    }

    static OrderResponse from(Order order) {
        return new OrderResponse(
                order.id().toString(),
                order.customerId().toString(),
                order.status().name(),
                order.rejectionReason().orElse(null),
                PostalAddressDto.from(order.shippingAddress()),
                order.lines().stream().map(Line::from).toList(),
                MoneyDto.from(order.total()));
    }
}
