package org.acme.infrastructure.adapters;

import org.acme.application.ports.OrderRepositoryPort;
import org.acme.domain.Order;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Map;
import io.quarkus.panache.common.Sort;
import io.quarkus.hibernate.orm.panache.PanacheQuery;

@ApplicationScoped
public class OrderRepositoryAdapter implements OrderRepositoryPort {

    @Override
    public Order save(Order order) {
        order.persist();
        return order;
    }

    @Override
    public Order findById(Long id) {
        return Order.findById(id);
    }

    @Override
    public List<Order> findAll() {
        return Order.listAll();
    }

    @Override
    public Sort findAllOrdered() {
        return Sort.by("createdAt").descending();
    }

    @Override
    public PanacheQuery<Order> findWithFilters(String jpql, Map<String, Object> params) {
        return Order.find(jpql, params);
    }

    @Override
    public long countWithFilters(String jpql, Map<String, Object> params) {
        return Order.find(jpql, params).count();
    }
}