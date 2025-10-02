package org.acme.infrastructure.rest.dto;

public class CreateOrderRequest {
    private String customerName;
    private String productCode;
    private Integer quantity;

    // Default constructor
    public CreateOrderRequest() {}

    // Constructor
    public CreateOrderRequest(String customerName, String productCode, Integer quantity) {
        this.customerName = customerName;
        this.productCode = productCode;
        this.quantity = quantity;
    }

    // Getters and setters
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
}
