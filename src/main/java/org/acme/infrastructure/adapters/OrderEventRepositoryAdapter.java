package org.acme.infrastructure.adapters;

import org.acme.application.ports.OrderEventRepositoryPort;
import org.acme.domain.OrderEvent;
import org.acme.repository.OrderEventRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;

@ApplicationScoped
public class OrderEventRepositoryAdapter implements OrderEventRepositoryPort {

    @Inject
    OrderEventRepository orderEventRepository;

    @Override
    public OrderEvent save(OrderEvent event) {
        orderEventRepository.persist(event);
        return event;
    }

    @Override
    public List<OrderEvent> findByOrderId(Long orderId) {
        return orderEventRepository.find("orderId", orderId).list();
    }
}