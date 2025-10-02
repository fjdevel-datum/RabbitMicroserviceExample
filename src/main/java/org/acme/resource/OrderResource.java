package org.acme.resource;

import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.acme.dto.CreateOrderRequest;
import org.acme.dto.OrderResponse;
import org.acme.dto.PagedOrderResponse;
import org.acme.entity.Order;
import org.acme.service.OrderService;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.QueryParam;

@Path("/orders")
public class OrderResource {

    @Inject
    OrderService orderService;

    @Inject
    @Channel("ordenes-out")
    Emitter<Long> orderEmitter;

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response createOrder(CreateOrderRequest request) {
        Order order = orderService.createOrder(request.getCustomerName(), request.getProductCode(), request.getQuantity());
        // Publicar el evento en RabbitMQ (solo el id de la orden)
        orderEmitter.send(order.id);
        OrderResponse response = orderService.mapToResponse(order);
        return Response.status(Response.Status.CREATED).entity(response).build();
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response getOrders(
        @QueryParam("status") String status,
        @QueryParam("customerName") String customerName,
        @DefaultValue("0") @QueryParam("page") int page,
        @DefaultValue("10") @QueryParam("size") int size
    ) {
        PagedOrderResponse pagedResponse = orderService.getPagedOrders(status, customerName, page, size);
        return Response.ok(pagedResponse).build();
    }
}