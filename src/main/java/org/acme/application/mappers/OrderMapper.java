package org.acme.application.mappers;

import org.acme.domain.Order;
import org.acme.infrastructure.rest.dto.OrderResponse;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class OrderMapper {

    public OrderResponse toResponse(Order order) {
        return new OrderResponse(
            order.id,
            order.customerName,
            order.productCode,
            order.quantity,
            order.status,
            order.createdAt,
            order.processedAt
        );
    }
}
