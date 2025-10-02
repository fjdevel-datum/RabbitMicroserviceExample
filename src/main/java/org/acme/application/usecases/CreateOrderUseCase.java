package org.acme.application.usecases;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.acme.application.ports.OrderRepositoryPort;
import org.acme.application.ports.MessagePublisherPort;
import org.acme.domain.Order;

@ApplicationScoped
public class CreateOrderUseCase {

    private final OrderRepositoryPort orderRepository;
    private final MessagePublisherPort messagePublisher;

    public CreateOrderUseCase(OrderRepositoryPort orderRepository, MessagePublisherPort messagePublisher) {
        this.orderRepository = orderRepository;
        this.messagePublisher = messagePublisher;
    }

    @Transactional
    public Order execute(String customerName, String productCode, Integer quantity) {
        Order order = new Order(customerName, productCode, quantity);
        Order savedOrder = orderRepository.save(order);
        messagePublisher.publishOrderCreated(savedOrder.id);
        return savedOrder;
    }
}