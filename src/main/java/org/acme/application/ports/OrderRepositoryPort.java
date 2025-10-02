package org.acme.application.ports;

import org.acme.domain.Order;
import java.util.List;
import java.util.Map;

public interface OrderRepositoryPort {
    Order save(Order order);
    Order findById(Long id);
    List<Order> findAll();
    io.quarkus.panache.common.Sort findAllOrdered();
    io.quarkus.hibernate.orm.panache.PanacheQuery<Order> findWithFilters(String jpql, Map<String, Object> params);
    long countWithFilters(String jpql, Map<String, Object> params);
}