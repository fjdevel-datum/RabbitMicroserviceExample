package org.acme.listener;

import org.eclipse.microprofile.reactive.messaging.Incoming;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.acme.service.OrderService;

@ApplicationScoped
public class OrderListener {

    @Inject
    OrderService orderService;

    @Incoming("ordenes-in")
    public void processOrder(Long orderId) {
        orderService.processOrder(orderId);
    }
}