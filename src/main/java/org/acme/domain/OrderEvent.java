package org.acme.domain;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "order_events")
public class OrderEvent extends PanacheEntity {

    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    public Long id;

    @Column(name = "order_id", nullable = false)
    public Long orderId;

    @Column(name = "event_type", nullable = false)
    public String eventType;

    @Column(name = "event_time")
    public LocalDateTime eventTime;

    @Column
    public String details;

    // Default constructor
    public OrderEvent() {}

    // Constructor for creating events
    public OrderEvent(Long orderId, String eventType, String details) {
        this.orderId = orderId;
        this.eventType = eventType;
        this.details = details;
        this.eventTime = LocalDateTime.now();
    }
}