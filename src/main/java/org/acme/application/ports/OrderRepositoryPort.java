package org.acme.application.ports;

import org.acme.domain.Order;
import java.util.List;

public interface OrderRepositoryPort {
    Order save(Order order);
    Order findById(Long id);
    List<Order> findAll();
    // Add other methods as needed
}