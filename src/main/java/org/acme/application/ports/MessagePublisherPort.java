package org.acme.application.ports;

public interface MessagePublisherPort {
    void publishOrderCreated(Long orderId);
}