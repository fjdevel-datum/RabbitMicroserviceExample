package org.acme.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import org.acme.entity.Order;

public interface OrderRepositoryInterface extends PanacheRepository<Order> {
    // Métodos personalizados pueden agregarse aquí
}