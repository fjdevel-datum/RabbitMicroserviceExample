package org.acme.infrastructure.rest;

import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.acme.infrastructure.rest.dto.CreateOrderRequest;
import org.acme.infrastructure.rest.dto.OrderResponse;
import org.acme.infrastructure.rest.dto.PagedOrderResponse;
import org.acme.domain.Order;
import org.acme.application.usecases.CreateOrderUseCase;
import org.acme.application.usecases.GetOrdersUseCase;
import org.acme.application.mappers.OrderMapper;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.QueryParam;

@Path("/orders")
public class OrderResource {

    @Inject
    CreateOrderUseCase createOrderUseCase;

    @Inject
    GetOrdersUseCase getOrdersUseCase;

    @Inject
    OrderMapper orderMapper;

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response createOrder(CreateOrderRequest request) {
        Order order = createOrderUseCase.execute(request.getCustomerName(), request.getProductCode(), request.getQuantity());
        OrderResponse response = orderMapper.toResponse(order);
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
        PagedOrderResponse pagedResponse = getOrdersUseCase.execute(status, customerName, page, size);
        return Response.ok(pagedResponse).build();
    }
}
