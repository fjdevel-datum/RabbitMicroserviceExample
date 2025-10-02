package org.acme.repository;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import org.acme.entity.OrderEvent;

@ApplicationScoped
public class OrderEventRepository implements PanacheRepository<OrderEvent> {
}