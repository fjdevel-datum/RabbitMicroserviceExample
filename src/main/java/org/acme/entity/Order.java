package org.acme.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @SequenceGenerator(name = "order_seq", sequenceName = "order_sequence", initialValue = 1000, allocationSize = 1)
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "order_seq")
    public Long id;

    @Column(name = "customer_name", nullable = false)
    public String customerName;

    @Column(name = "product_code", nullable = false)
    public String productCode;

    @Column(nullable = false)
    public Integer quantity;

    @Column(nullable = false)
    public String status;

    @Column(name = "created_at")
    public LocalDateTime createdAt;

    @Column(name = "processed_at")
    public LocalDateTime processedAt;

    // Default constructor
    public Order() {}

    // Constructor for creating new orders
    public Order(String customerName, String productCode, Integer quantity) {
        this.customerName = customerName;
        this.productCode = productCode;
        this.quantity = quantity;
        this.status = "pending";
        this.createdAt = LocalDateTime.now();
    }
}