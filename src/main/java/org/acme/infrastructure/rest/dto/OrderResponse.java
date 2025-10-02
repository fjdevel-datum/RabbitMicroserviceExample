package org.acme.infrastructure.rest.dto;

import java.time.LocalDateTime;

public class OrderResponse {
    private Long id;
    private String customerName;
    private String productCode;
    private Integer quantity;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime processedAt;

    // Default constructor
    public OrderResponse() {}

    // Constructor
    public OrderResponse(Long id, String customerName, String productCode, Integer quantity, String status, LocalDateTime createdAt, LocalDateTime processedAt) {
        this.id = id;
        this.customerName = customerName;
        this.productCode = productCode;
        this.quantity = quantity;
        this.status = status;
        this.createdAt = createdAt;
        this.processedAt = processedAt;
    }

    // Getters and setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getProductCode() {
        return productCode;
    }

    public void setProductCode(String productCode) {
        this.productCode = productCode;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }
}
