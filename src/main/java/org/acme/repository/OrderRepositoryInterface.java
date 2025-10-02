package org.acme.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import org.acme.domain.Order;

public interface OrderRepositoryInterface extends PanacheRepository<Order> {
    
}