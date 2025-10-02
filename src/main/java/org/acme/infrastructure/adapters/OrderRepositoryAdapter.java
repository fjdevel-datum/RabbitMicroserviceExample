package org.acme.infrastructure.adapters;

import org.acme.application.ports.OrderRepositoryPort;
import org.acme.domain.Order;
import org.acme.repository.OrderRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;

@ApplicationScoped
public class OrderRepositoryAdapter implements OrderRepositoryPort {

    @Inject
    OrderRepository orderRepository;

    @Override
    public Order save(Order order) {
        orderRepository.persist(order);
        return order;
    }

    @Override
    public Order findById(Long id) {
        return orderRepository.findById(id);
    }

    @Override
    public List<Order> findAll() {
        return orderRepository.listAll();
    }
}