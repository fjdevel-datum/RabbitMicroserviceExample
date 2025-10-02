package org.acme.infrastructure.adapters;

import org.eclipse.microprofile.reactive.messaging.Incoming;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.acme.application.usecases.ProcessOrderUseCase;
import org.jboss.logging.Logger;

@ApplicationScoped
public class RabbitMQMessageConsumerAdapter {

    private static final Logger LOG = Logger.getLogger(RabbitMQMessageConsumerAdapter.class);

    @Inject
    ProcessOrderUseCase processOrderUseCase;

    @Incoming("ordenes-in")
    public void processOrder(String orderIdString) {
        try {
            Long orderId = Long.parseLong(orderIdString);
            LOG.info("Processing order with ID: " + orderId);
            processOrderUseCase.execute(orderId);
            LOG.info("Successfully processed order with ID: " + orderId);
        } catch (NumberFormatException e) {
            LOG.error("Invalid order ID format received: " + orderIdString + ". Error: " + e.getMessage());
            throw new IllegalArgumentException("Invalid order ID format: " + orderIdString, e);
        }
    }
}