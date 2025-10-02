package org.acme.application.usecases;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.acme.application.ports.OrderRepositoryPort;
import org.acme.application.ports.OrderEventRepositoryPort;
import org.acme.domain.Order;
import org.acme.domain.OrderEvent;
import java.time.LocalDateTime;

@ApplicationScoped
public class ProcessOrderUseCase {

    private final OrderRepositoryPort orderRepository;
    private final OrderEventRepositoryPort orderEventRepository;

    public ProcessOrderUseCase(OrderRepositoryPort orderRepository, OrderEventRepositoryPort orderEventRepository) {
        this.orderRepository = orderRepository;
        this.orderEventRepository = orderEventRepository;
    }

    @Transactional
    public void execute(Long orderId) {
        Order order = orderRepository.findById(orderId);
        if (order != null && "pending".equals(order.status)) {
            order.status = "processed";
            order.processedAt = LocalDateTime.now();
            // No need to explicitly save - changes are automatically persisted in the transaction

            // Log event
            OrderEvent event = new OrderEvent(orderId, "PROCESSED", "Order processed successfully");
            orderEventRepository.save(event);
        }
    }
}