package org.acme.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.acme.domain.Order;
import org.acme.domain.OrderEvent;
import org.acme.repository.OrderRepository;
import org.acme.repository.OrderEventRepository;
import org.acme.dto.OrderResponse;
import org.acme.dto.PagedOrderResponse;
import io.quarkus.panache.common.Page;
import java.util.HashMap;
import java.util.Map;

@ApplicationScoped
public class OrderService {

    @Inject
    OrderRepository orderRepository;

    @Inject
    OrderEventRepository orderEventRepository;

    @Transactional
    public Order createOrder(String customerName, String productCode, Integer quantity) {
        Order order = new Order(customerName, productCode, quantity);
        orderRepository.persist(order);
        return order;
    }

    @Transactional
    public void processOrder(Long orderId) {
        Order order = orderRepository.findById(orderId);
        if (order != null && "pending".equals(order.status)) {
            order.status = "processed";
            order.processedAt = LocalDateTime.now();
            orderRepository.persist(order);

            // Registrar evento
            OrderEvent event = new OrderEvent(orderId, "PROCESSED", "Order processed successfully");
            orderEventRepository.persist(event);
        }
    }

    public OrderResponse mapToResponse(Order order) {
        return new OrderResponse(
            order.id,
            order.customerName,
            order.productCode,
            order.quantity,
            order.status,
            order.createdAt,
            order.processedAt
        );
    }

    public PagedOrderResponse getPagedOrders(String status, String customerName, int page, int size) {
        // Sanitizar parámetros
        String sanitizedStatus = (status != null) ? status.trim() : null;
        String sanitizedCustomerName = (customerName != null) ? customerName.trim().replaceAll("[^a-zA-Z0-9\\s]", "") : null;

        // Construir query dinámicamente para evitar SQL injection y manejar filtros opcionales
        StringBuilder jpql = new StringBuilder("SELECT o FROM Order o WHERE 1=1");
        Map<String, Object> params = new HashMap<>();

        if (sanitizedStatus != null && !sanitizedStatus.isEmpty()) {
            jpql.append(" AND o.status = :status");
            params.put("status", sanitizedStatus);
        }

        if (sanitizedCustomerName != null && !sanitizedCustomerName.isEmpty()) {
            jpql.append(" AND LOWER(o.customerName) LIKE LOWER(:customerName)");
            params.put("customerName", "%" + sanitizedCustomerName + "%");
        }

        jpql.append(" ORDER BY o.createdAt DESC");

        var query = orderRepository.find(jpql.toString(), params);
        var pagedQuery = query.page(Page.of(page, size));
        List<Order> orders = pagedQuery.list();
        List<OrderResponse> orderResponses = orders.stream().map(this::mapToResponse).collect(Collectors.toList());

        int totalPages = pagedQuery.pageCount();
        long totalElements = pagedQuery.count();
        boolean hasNext = pagedQuery.hasNextPage();
        boolean hasPrev = pagedQuery.hasPreviousPage();

        return new PagedOrderResponse(orderResponses, totalPages, totalElements, page, size, hasNext, hasPrev);
    }
}