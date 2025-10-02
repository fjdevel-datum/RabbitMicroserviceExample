package org.acme.infrastructure.adapters;

import org.acme.application.ports.OrderEventRepositoryPort;
import org.acme.domain.OrderEvent;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

@ApplicationScoped
public class OrderEventRepositoryAdapter implements OrderEventRepositoryPort {

    @Override
    public OrderEvent save(OrderEvent event) {
        event.persist();
        return event;
    }

    @Override
    public List<OrderEvent> findByOrderId(Long orderId) {
        return OrderEvent.find("orderId", orderId).list();
    }
}