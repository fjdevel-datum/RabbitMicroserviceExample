package org.acme.infrastructure.adapters;

import org.acme.application.ports.MessagePublisherPort;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class RabbitMQMessagePublisherAdapter implements MessagePublisherPort {

    @Inject
    @Channel("ordenes-out")
    Emitter<Long> orderEmitter;

    @Override
    public void publishOrderCreated(Long orderId) {
        orderEmitter.send(orderId);
    }
}