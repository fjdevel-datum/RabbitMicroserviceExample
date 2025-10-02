package org.acme.application.ports;

import org.acme.domain.OrderEvent;
import java.util.List;

public interface OrderEventRepositoryPort {
    OrderEvent save(OrderEvent event);
    List<OrderEvent> findByOrderId(Long orderId);
    // Add other methods as needed
}