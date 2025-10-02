package org.acme.application.usecases;

import jakarta.enterprise.context.ApplicationScoped;
import org.acme.application.ports.OrderRepositoryPort;
import org.acme.application.mappers.OrderMapper;
import org.acme.domain.Order;
import org.acme.infrastructure.rest.dto.OrderResponse;
import org.acme.infrastructure.rest.dto.PagedOrderResponse;
import io.quarkus.panache.common.Page;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@ApplicationScoped
public class GetOrdersUseCase {

    private final OrderRepositoryPort orderRepository;
    private final OrderMapper orderMapper;

    public GetOrdersUseCase(OrderRepositoryPort orderRepository, OrderMapper orderMapper) {
        this.orderRepository = orderRepository;
        this.orderMapper = orderMapper;
    }

    public PagedOrderResponse execute(String status, String customerName, int page, int size) {
        // Sanitize parameters
        String sanitizedStatus = (status != null) ? status.trim() : null;
        String sanitizedCustomerName = (customerName != null) ? customerName.trim().replaceAll("[^a-zA-Z0-9\\s]", "") : null;

        // Build query dynamically to avoid SQL injection and handle optional filters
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

        var query = orderRepository.findWithFilters(jpql.toString(), params);
        var pagedQuery = query.page(Page.of(page, size));
        List<Order> orders = pagedQuery.list();
        List<OrderResponse> orderResponses = orders.stream()
            .map(orderMapper::toResponse)
            .collect(Collectors.toList());

        int totalPages = pagedQuery.pageCount();
        long totalElements = orderRepository.countWithFilters(jpql.toString(), params);
        boolean hasNext = pagedQuery.hasNextPage();
        boolean hasPrev = pagedQuery.hasPreviousPage();

        return new PagedOrderResponse(orderResponses, totalPages, totalElements, page, size, hasNext, hasPrev);
    }
}
