# Plan de Implementación Técnico - Gestión de Órdenes por Establecimiento

## Resumen Ejecutivo
Implementación iterativa de funcionalidades para asociar órdenes a establecimientos y registro batch, siguiendo arquitectura hexagonal y convenciones Quarkus del proyecto.

---

## Fase 1: Fundamentos - Modelo de Establecimiento
**Duración estimada:** 2-3 horas  
**Validación:** `./mvnw test`

### 1.1 Crear entidad de dominio `Establishment`
```java
package org.acme.domain;

import java.time.LocalDateTime;

public class Establishment {
    private Long id;
    private String code;
    private String name;
    private String address;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Establishment() {
        this.active = true;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    
    public boolean isActive() { return active; }
    public void setActive(boolean active) { 
        this.active = active; 
        this.updatedAt = LocalDateTime.now();
    }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
```

### 1.2 Extender entidad `Order` con establecimiento
```java
// filepath: src/main/java/org/acme/domain/Order.java
package org.acme.domain;

import java.time.LocalDateTime;

public class Order {
    private Long id;
    private String customerName;
    private String productCode;
    private int quantity;
    private String status;
    private LocalDateTime createdAt;
    
    // Nuevos campos
    private Long establishmentId;
    private String establishmentCode;

    // ...existing code...
    
    public Long getEstablishmentId() { return establishmentId; }
    public void setEstablishmentId(Long establishmentId) { this.establishmentId = establishmentId; }
    
    public String getEstablishmentCode() { return establishmentCode; }
    public void setEstablishmentCode(String establishmentCode) { this.establishmentCode = establishmentCode; }
}
```

### 1.3 Crear repositorio de establecimiento
```java
package org.acme.domain.repositories;

import org.acme.domain.Establishment;
import java.util.List;
import java.util.Optional;

public interface EstablishmentRepository {
    Optional<Establishment> findByCode(String code);
    Optional<Establishment> findById(Long id);
    List<Establishment> findAll();
    List<Establishment> findAllActive();
    Establishment save(Establishment establishment);
    void deleteByCode(String code);
    boolean existsByCode(String code);
}
```

### 1.4 Implementación con Oracle (mock inicial)
```java
package org.acme.infrastructure.persistence.oracle;

import jakarta.enterprise.context.ApplicationScoped;
import org.acme.domain.Establishment;
import org.acme.domain.repositories.EstablishmentRepository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@ApplicationScoped
public class OracleEstablishmentRepository implements EstablishmentRepository {
    
    // In-memory mock - will be replaced with JDBC
    private final Map<Long, Establishment> storage = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    @Override
    public Optional<Establishment> findByCode(String code) {
        return storage.values().stream()
            .filter(e -> e.getCode().equals(code))
            .findFirst();
    }

    @Override
    public Optional<Establishment> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Establishment> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public List<Establishment> findAllActive() {
        return storage.values().stream()
            .filter(Establishment::isActive)
            .toList();
    }

    @Override
    public Establishment save(Establishment establishment) {
        if (establishment.getId() == null) {
            establishment.setId(idGenerator.getAndIncrement());
        }
        storage.put(establishment.getId(), establishment);
        return establishment;
    }

    @Override
    public void deleteByCode(String code) {
        storage.values().removeIf(e -> e.getCode().equals(code));
    }

    @Override
    public boolean existsByCode(String code) {
        return storage.values().stream()
            .anyMatch(e -> e.getCode().equals(code));
    }
}
```

### 1.5 Test unitario del repositorio
```java
package org.acme.infrastructure.persistence.oracle;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.acme.domain.Establishment;
import org.acme.domain.repositories.EstablishmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class OracleEstablishmentRepositoryTest {

    @Inject
    EstablishmentRepository repository;

    @BeforeEach
    void cleanup() {
        // Clear test data if needed
    }

    @Test
    void shouldSaveAndFindEstablishmentByCode() {
        Establishment establishment = new Establishment();
        establishment.setCode("EST-001");
        establishment.setName("Sucursal Centro");
        establishment.setAddress("Calle 123");

        Establishment saved = repository.save(establishment);
        
        assertNotNull(saved.getId());
        assertTrue(repository.findByCode("EST-001").isPresent());
        assertEquals("Sucursal Centro", repository.findByCode("EST-001").get().getName());
    }

    @Test
    void shouldReturnEmptyWhenEstablishmentNotFound() {
        assertFalse(repository.findByCode("NONEXISTENT").isPresent());
    }

    @Test
    void shouldFindAllActiveEstablishments() {
        Establishment active = new Establishment();
        active.setCode("EST-ACTIVE");
        active.setName("Active Store");
        
        Establishment inactive = new Establishment();
        inactive.setCode("EST-INACTIVE");
        inactive.setName("Inactive Store");
        inactive.setActive(false);

        repository.save(active);
        repository.save(inactive);

        assertEquals(1, repository.findAllActive().size());
    }
}
```

**✓ Checkpoint:** `./mvnw test` debe pasar. Crear PR con título "feat: Add Establishment domain model and repository"

---

## Fase 2: CRUD de Establecimientos
**Duración estimada:** 3-4 horas  
**Validación:** `./mvnw quarkus:dev` + tests REST

### 2.1 DTOs para establecimiento
```java
package org.acme.infrastructure.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CreateEstablishmentRequest {
    
    @NotBlank(message = "Code is required")
    @Size(max = 50, message = "Code must be less than 50 characters")
    private String code;
    
    @NotBlank(message = "Name is required")
    @Size(max = 200, message = "Name must be less than 200 characters")
    private String name;
    
    @Size(max = 500, message = "Address must be less than 500 characters")
    private String address;

    // Getters and setters
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
}
```

```java
package org.acme.infrastructure.rest.dto;

import java.time.LocalDateTime;

public class EstablishmentResponse {
    private Long id;
    private String code;
    private String name;
    private String address;
    private boolean active;
    private LocalDateTime createdAt;

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
```

### 2.2 Mapper de establecimiento
```java
package org.acme.application.mappers;

import jakarta.enterprise.context.ApplicationScoped;
import org.acme.domain.Establishment;
import org.acme.infrastructure.rest.dto.CreateEstablishmentRequest;
import org.acme.infrastructure.rest.dto.EstablishmentResponse;

import java.util.List;

@ApplicationScoped
public class EstablishmentMapper {

    public Establishment toDomain(CreateEstablishmentRequest request) {
        Establishment establishment = new Establishment();
        establishment.setCode(request.getCode());
        establishment.setName(request.getName());
        establishment.setAddress(request.getAddress());
        return establishment;
    }

    public EstablishmentResponse toResponse(Establishment establishment) {
        EstablishmentResponse response = new EstablishmentResponse();
        response.setId(establishment.getId());
        response.setCode(establishment.getCode());
        response.setName(establishment.getName());
        response.setAddress(establishment.getAddress());
        response.setActive(establishment.isActive());
        response.setCreatedAt(establishment.getCreatedAt());
        return response;
    }

    public List<EstablishmentResponse> toResponseList(List<Establishment> establishments) {
        return establishments.stream()
            .map(this::toResponse)
            .toList();
    }
}
```

### 2.3 Casos de uso para establecimiento
```java
package org.acme.application.usecases;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.acme.domain.Establishment;
import org.acme.domain.repositories.EstablishmentRepository;

@ApplicationScoped
public class CreateEstablishmentUseCase {

    @Inject
    EstablishmentRepository repository;

    @Transactional
    public Establishment execute(String code, String name, String address) {
        if (repository.existsByCode(code)) {
            throw new IllegalArgumentException("Establishment with code " + code + " already exists");
        }

        Establishment establishment = new Establishment();
        establishment.setCode(code);
        establishment.setName(name);
        establishment.setAddress(address);

        return repository.save(establishment);
    }
}
```

```java
package org.acme.application.usecases;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.acme.domain.Establishment;
import org.acme.domain.repositories.EstablishmentRepository;

import java.util.List;

@ApplicationScoped
public class GetEstablishmentsUseCase {

    @Inject
    EstablishmentRepository repository;

    public List<Establishment> execute(boolean onlyActive) {
        return onlyActive ? repository.findAllActive() : repository.findAll();
    }

    public Establishment getByCode(String code) {
        return repository.findByCode(code)
            .orElseThrow(() -> new IllegalArgumentException("Establishment not found: " + code));
    }
}
```

### 2.4 REST Resource para establecimientos
```java
package org.acme.infrastructure.rest;

import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.acme.application.mappers.EstablishmentMapper;
import org.acme.application.usecases.CreateEstablishmentUseCase;
import org.acme.application.usecases.GetEstablishmentsUseCase;
import org.acme.domain.Establishment;
import org.acme.infrastructure.rest.dto.CreateEstablishmentRequest;
import org.acme.infrastructure.rest.dto.EstablishmentResponse;

import java.util.List;

@Path("/establishments")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EstablishmentResource {

    @Inject
    CreateEstablishmentUseCase createUseCase;

    @Inject
    GetEstablishmentsUseCase getUseCase;

    @Inject
    EstablishmentMapper mapper;

    @POST
    public Response create(@Valid CreateEstablishmentRequest request) {
        Establishment establishment = createUseCase.execute(
            request.getCode(),
            request.getName(),
            request.getAddress()
        );
        EstablishmentResponse response = mapper.toResponse(establishment);
        return Response.status(Response.Status.CREATED).entity(response).build();
    }

    @GET
    public Response getAll(@QueryParam("active") @DefaultValue("false") boolean onlyActive) {
        List<Establishment> establishments = getUseCase.execute(onlyActive);
        List<EstablishmentResponse> responses = mapper.toResponseList(establishments);
        return Response.ok(responses).build();
    }

    @GET
    @Path("/{code}")
    public Response getByCode(@PathParam("code") String code) {
        Establishment establishment = getUseCase.getByCode(code);
        EstablishmentResponse response = mapper.toResponse(establishment);
        return Response.ok(response).build();
    }
}
```

### 2.5 Test de integración REST
```java
package org.acme.infrastructure.rest;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.*;

@QuarkusTest
class EstablishmentResourceTest {

    @Test
    void shouldCreateEstablishment() {
        String requestBody = """
            {
                "code": "EST-TEST-001",
                "name": "Test Store",
                "address": "123 Test Street"
            }
            """;

        given()
            .contentType(ContentType.JSON)
            .body(requestBody)
        .when()
            .post("/establishments")
        .then()
            .statusCode(201)
            .body("code", equalTo("EST-TEST-001"))
            .body("name", equalTo("Test Store"))
            .body("active", is(true))
            .body("id", notNullValue());
    }

    @Test
    void shouldRejectDuplicateCode() {
        String requestBody = """
            {
                "code": "EST-DUP",
                "name": "Duplicate Test"
            }
            """;

        // First creation
        given()
            .contentType(ContentType.JSON)
            .body(requestBody)
        .when()
            .post("/establishments")
        .then()
            .statusCode(201);

        // Second creation (should fail)
        given()
            .contentType(ContentType.JSON)
            .body(requestBody)
        .when()
            .post("/establishments")
        .then()
            .statusCode(500); // Exception handling will return 500
    }

    @Test
    void shouldGetAllEstablishments() {
        given()
        .when()
            .get("/establishments")
        .then()
            .statusCode(200)
            .body("size()", greaterThanOrEqualTo(0));
    }

    @Test
    void shouldGetEstablishmentByCode() {
        String code = "EST-FIND-001";
        String requestBody = String.format("""
            {
                "code": "%s",
                "name": "Findable Store"
            }
            """, code);

        given()
            .contentType(ContentType.JSON)
            .body(requestBody)
            .post("/establishments");

        given()
        .when()
            .get("/establishments/" + code)
        .then()
            .statusCode(200)
            .body("code", equalTo(code))
            .body("name", equalTo("Findable Store"));
    }
}
```

**✓ Checkpoint:** `./mvnw quarkus:dev` → Probar `POST /establishments`, `GET /establishments` manualmente. `./mvnw test` debe pasar.

---

## Fase 3: Órdenes con Establecimiento
**Duración estimada:** 2-3 horas  
**Validación:** Tests existentes + nuevos con `establishmentCode`

### 3.1 Modificar `CreateOrderRequest`
```java
package org.acme.infrastructure.rest.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class CreateOrderRequest {
    
    @NotBlank(message = "Customer name is required")
    private String customerName;
    
    @NotBlank(message = "Product code is required")
    private String productCode;
    
    @Min(value = 1, message = "Quantity must be at least 1")
    private int quantity;
    
    @NotBlank(message = "Establishment code is required")
    private String establishmentCode;

    // ...existing code...
    
    public String getEstablishmentCode() { return establishmentCode; }
    public void setEstablishmentCode(String establishmentCode) { 
        this.establishmentCode = establishmentCode; 
    }
}
```

### 3.2 Actualizar `OrderResponse`
```java
package org.acme.infrastructure.rest.dto;

import java.time.LocalDateTime;

public class OrderResponse {
    private Long id;
    private String customerName;
    private String productCode;
    private int quantity;
    private String status;
    private LocalDateTime createdAt;
    
    // Nuevos campos
    private Long establishmentId;
    private String establishmentCode;

    // ...existing code...
    
    public Long getEstablishmentId() { return establishmentId; }
    public void setEstablishmentId(Long establishmentId) { 
        this.establishmentId = establishmentId; 
    }
    
    public String getEstablishmentCode() { return establishmentCode; }
    public void setEstablishmentCode(String establishmentCode) { 
        this.establishmentCode = establishmentCode; 
    }
}
```

### 3.3 Actualizar `OrderMapper`
```java
package org.acme.application.mappers;

import jakarta.enterprise.context.ApplicationScoped;
import org.acme.domain.Order;
import org.acme.infrastructure.rest.dto.OrderResponse;

@ApplicationScoped
public class OrderMapper {

    public OrderResponse toResponse(Order order) {
        OrderResponse response = new OrderResponse();
        response.setId(order.getId());
        response.setCustomerName(order.getCustomerName());
        response.setProductCode(order.getProductCode());
        response.setQuantity(order.getQuantity());
        response.setStatus(order.getStatus());
        response.setCreatedAt(order.getCreatedAt());
        
        // Nuevos campos
        response.setEstablishmentId(order.getEstablishmentId());
        response.setEstablishmentCode(order.getEstablishmentCode());
        
        return response;
    }
}
```

### 3.4 Modificar `CreateOrderUseCase` para validar establecimiento
```java
package org.acme.application.usecases;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.acme.domain.Establishment;
import org.acme.domain.Order;
import org.acme.domain.repositories.EstablishmentRepository;
import org.acme.domain.repositories.OrderRepository;
import org.acme.infrastructure.messaging.OrderEventProducer;

import java.time.LocalDateTime;

@ApplicationScoped
public class CreateOrderUseCase {

    @Inject
    OrderRepository orderRepository;
    
    @Inject
    EstablishmentRepository establishmentRepository;

    @Inject
    OrderEventProducer eventProducer;

    @Transactional
    public Order execute(String customerName, String productCode, int quantity, String establishmentCode) {
        // Validate establishment exists and is active
        Establishment establishment = establishmentRepository.findByCode(establishmentCode)
            .orElseThrow(() -> new IllegalArgumentException("Establishment not found: " + establishmentCode));
        
        if (!establishment.isActive()) {
            throw new IllegalArgumentException("Establishment is not active: " + establishmentCode);
        }

        Order order = new Order();
        order.setCustomerName(customerName);
        order.setProductCode(productCode);
        order.setQuantity(quantity);
        order.setStatus("PENDING");
        order.setCreatedAt(LocalDateTime.now());
        order.setEstablishmentId(establishment.getId());
        order.setEstablishmentCode(establishment.getCode());

        Order savedOrder = orderRepository.save(order);
        eventProducer.sendOrderCreatedEvent(savedOrder);

        return savedOrder;
    }
}
```

### 3.5 Actualizar `OrderResource`
```java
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
        Order order = createOrderUseCase.execute(
            request.getCustomerName(), 
            request.getProductCode(), 
            request.getQuantity(),
            request.getEstablishmentCode()  // New parameter
        );
        OrderResponse response = orderMapper.toResponse(order);
        return Response.status(Response.Status.CREATED).entity(response).build();
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response getOrders(
        @QueryParam("status") String status,
        @QueryParam("customerName") String customerName,
        @QueryParam("establishmentCode") String establishmentCode,  // New filter
        @DefaultValue("0") @QueryParam("page") int page,
        @DefaultValue("10") @QueryParam("size") int size
    ) {
        PagedOrderResponse pagedResponse = getOrdersUseCase.execute(
            status, 
            customerName, 
            establishmentCode,
            page, 
            size
        );
        return Response.ok(pagedResponse).build();
    }
}
```

### 3.6 Actualizar `GetOrdersUseCase` con filtro de establecimiento
```java
package org.acme.application.usecases;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.acme.application.mappers.OrderMapper;
import org.acme.domain.Order;
import org.acme.domain.repositories.OrderRepository;
import org.acme.infrastructure.rest.dto.OrderResponse;
import org.acme.infrastructure.rest.dto.PagedOrderResponse;

import java.util.List;

@ApplicationScoped
public class GetOrdersUseCase {

    @Inject
    OrderRepository orderRepository;

    @Inject
    OrderMapper orderMapper;

    public PagedOrderResponse execute(String status, String customerName, String establishmentCode, int page, int size) {
        List<Order> orders = orderRepository.findAll(status, customerName, establishmentCode, page, size);
        long total = orderRepository.count(status, customerName, establishmentCode);

        List<OrderResponse> orderResponses = orders.stream()
            .map(orderMapper::toResponse)
            .toList();

        PagedOrderResponse response = new PagedOrderResponse();
        response.setContent(orderResponses);
        response.setTotalElements(total);
        response.setTotalPages((int) Math.ceil((double) total / size));
        response.setCurrentPage(page);
        response.setPageSize(size);

        return response;
    }
}
```

### 3.7 Actualizar interfaz `OrderRepository`
```java
package org.acme.domain.repositories;

import org.acme.domain.Order;
import java.util.List;
import java.util.Optional;

public interface OrderRepository {
    Order save(Order order);
    Optional<Order> findById(Long id);
    List<Order> findAll(String status, String customerName, String establishmentCode, int page, int size);
    long count(String status, String customerName, String establishmentCode);
}
```

### 3.8 Test con establecimiento
```java
package org.acme.infrastructure.rest;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.*;

@QuarkusTest
class OrderResourceWithEstablishmentTest {

    private String establishmentCode;

    @BeforeEach
    void setup() {
        // Create establishment first
        establishmentCode = "EST-ORDER-TEST";
        String estRequest = String.format("""
            {
                "code": "%s",
                "name": "Order Test Store"
            }
            """, establishmentCode);

        given()
            .contentType(ContentType.JSON)
            .body(estRequest)
            .post("/establishments");
    }

    @Test
    void shouldCreateOrderWithEstablishment() {
        String requestBody = String.format("""
            {
                "customerName": "John Doe",
                "productCode": "PROD-001",
                "quantity": 5,
                "establishmentCode": "%s"
            }
            """, establishmentCode);

        given()
            .contentType(ContentType.JSON)
            .body(requestBody)
        .when()
            .post("/orders")
        .then()
            .statusCode(201)
            .body("customerName", equalTo("John Doe"))
            .body("establishmentCode", equalTo(establishmentCode))
            .body("establishmentId", notNullValue());
    }

    @Test
    void shouldRejectOrderWithInvalidEstablishment() {
        String requestBody = """
            {
                "customerName": "Jane Doe",
                "productCode": "PROD-002",
                "quantity": 3,
                "establishmentCode": "INVALID-EST"
            }
            """;

        given()
            .contentType(ContentType.JSON)
            .body(requestBody)
        .when()
            .post("/orders")
        .then()
            .statusCode(500);
    }

    @Test
    void shouldFilterOrdersByEstablishment() {
        // Create another establishment
        String otherEstCode = "EST-OTHER";
        given()
            .contentType(ContentType.JSON)
            .body(String.format("{\"code\":\"%s\",\"name\":\"Other Store\"}", otherEstCode))
            .post("/establishments");

        // Create orders in both establishments
        createOrder("Customer1", establishmentCode);
        createOrder("Customer2", establishmentCode);
        createOrder("Customer3", otherEstCode);

        given()
            .queryParam("establishmentCode", establishmentCode)
        .when()
            .get("/orders")
        .then()
            .statusCode(200)
            .body("content.size()", equalTo(2))
            .body("content[0].establishmentCode", equalTo(establishmentCode));
    }

    private void createOrder(String customerName, String estCode) {
        String body = String.format("""
            {
                "customerName": "%s",
                "productCode": "PROD-X",
                "quantity": 1,
                "establishmentCode": "%s"
            }
            """, customerName, estCode);

        given()
            .contentType(ContentType.JSON)
            .body(body)
            .post("/orders");
    }
}
```

**✓ Checkpoint:** `./mvnw test` debe pasar. Los tests anteriores pueden fallar - actualizarlos para incluir `establishmentCode`.

---

## Fase 4: Registro Batch de Órdenes
**Duración estimada:** 4-5 horas  
**Validación:** Tests batch + dev mode manual

### 4.1 DTOs para batch
```java
package org.acme.infrastructure.rest.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public class BatchOrderRequest {
    
    @NotNull
    @Size(min = 1, max = 100, message = "Batch must contain between 1 and 100 orders")
    @Valid
    private List<CreateOrderRequest> orders;

    public List<CreateOrderRequest> getOrders() { return orders; }
    public void setOrders(List<CreateOrderRequest> orders) { this.orders = orders; }
}
```

```java
package org.acme.infrastructure.rest.dto;

import java.util.ArrayList;
import java.util.List;

public class BatchOrderResponse {
    private int totalCreated;
    private List<OrderResponse> orders = new ArrayList<>();
    private List<OrderError> errors = new ArrayList<>();

    public static class OrderError {
        private int index;
        private String customerName;
        private String message;

        public OrderError(int index, String customerName, String message) {
            this.index = index;
            this.customerName = customerName;
            this.message = message;
        }

        public int getIndex() { return index; }
        public String getCustomerName() { return customerName; }
        public String getMessage() { return message; }
    }

    public int getTotalCreated() { return totalCreated; }
    public void setTotalCreated(int totalCreated) { this.totalCreated = totalCreated; }
    
    public List<OrderResponse> getOrders() { return orders; }
    public void setOrders(List<OrderResponse> orders) { this.orders = orders; }
    
    public List<OrderError> getErrors() { return errors; }
    public void setErrors(List<OrderError> errors) { this.errors = errors; }
    
    public void addError(int index, String customerName, String message) {
        this.errors.add(new OrderError(index, customerName, message));
    }
}
```

### 4.2 Caso de uso batch
```java
package org.acme.application.usecases;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.acme.application.mappers.OrderMapper;
import org.acme.domain.Establishment;
import org.acme.domain.Order;
import org.acme.domain.repositories.EstablishmentRepository;
import org.acme.domain.repositories.OrderRepository;
import org.acme.infrastructure.messaging.OrderEventProducer;
import org.acme.infrastructure.rest.dto.BatchOrderResponse;
import org.acme.infrastructure.rest.dto.CreateOrderRequest;
import org.acme.infrastructure.rest.dto.OrderResponse;

import java.time.LocalDateTime;
import java.util.*;

@ApplicationScoped
public class CreateBatchOrdersUseCase {

    @Inject
    OrderRepository orderRepository;

    @Inject
    EstablishmentRepository establishmentRepository;

    @Inject
    OrderEventProducer eventProducer;

    @Inject
    OrderMapper orderMapper;

    @Transactional
    public BatchOrderResponse execute(List<CreateOrderRequest> requests) {
        BatchOrderResponse response = new BatchOrderResponse();
        
        // 1. Pre-validate all establishments exist
        Set<String> establishmentCodes = new HashSet<>();
        requests.forEach(req -> establishmentCodes.add(req.getEstablishmentCode()));
        
        Map<String, Establishment> establishments = new HashMap<>();
        for (String code : establishmentCodes) {
            Optional<Establishment> est = establishmentRepository.findByCode(code);
            if (est.isPresent() && est.get().isActive()) {
                establishments.put(code, est.get());
            }
        }

        // 2. Process each order
        int successCount = 0;
        for (int i = 0; i < requests.size(); i++) {
            CreateOrderRequest request = requests.get(i);
            try {
                Establishment establishment = establishments.get(request.getEstablishmentCode());
                if (establishment == null) {
                    response.addError(i, request.getCustomerName(), 
                        "Establishment not found or inactive: " + request.getEstablishmentCode());
                    continue;
                }

                Order order = new Order();
                order.setCustomerName(request.getCustomerName());
                order.setProductCode(request.getProductCode());
                order.setQuantity(request.getQuantity());
                order.setStatus("PENDING");
                order.setCreatedAt(LocalDateTime.now());
                order.setEstablishmentId(establishment.getId());
                order.setEstablishmentCode(establishment.getCode());

                Order savedOrder = orderRepository.save(order);
                OrderResponse orderResponse = orderMapper.toResponse(savedOrder);
                response.getOrders().add(orderResponse);
                
                successCount++;

            } catch (Exception e) {
                response.addError(i, request.getCustomerName(), 
                    "Failed to create order: " + e.getMessage());
            }
        }

        response.setTotalCreated(successCount);

        // 3. Send batch event if any orders created
        if (successCount > 0) {
            eventProducer.sendBatchOrderCreatedEvent(response.getOrders());
        }

        return response;
    }
}
```

### 4.3 Agregar endpoint batch a `OrderResource`
```java
package org.acme.infrastructure.rest;

import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.acme.infrastructure.rest.dto.BatchOrderRequest;
import org.acme.infrastructure.rest.dto.BatchOrderResponse;
import org.acme.infrastructure.rest.dto.CreateOrderRequest;
import org.acme.infrastructure.rest.dto.OrderResponse;
import org.acme.infrastructure.rest.dto.PagedOrderResponse;
import org.acme.domain.Order;
import org.acme.application.usecases.CreateOrderUseCase;
import org.acme.application.usecases.CreateBatchOrdersUseCase;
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
    CreateBatchOrdersUseCase createBatchOrdersUseCase;

    @Inject
    GetOrdersUseCase getOrdersUseCase;

    @Inject
    OrderMapper orderMapper;

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response createOrder(@Valid CreateOrderRequest request) {
        Order order = createOrderUseCase.execute(
            request.getCustomerName(), 
            request.getProductCode(), 
            request.getQuantity(),
            request.getEstablishmentCode()
        );
        OrderResponse response = orderMapper.toResponse(order);
        return Response.status(Response.Status.CREATED).entity(response).build();
    }

    @POST
    @Path("/batch")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response createBatchOrders(@Valid BatchOrderRequest request) {
        BatchOrderResponse response = createBatchOrdersUseCase.execute(request.getOrders());
        
        if (response.getTotalCreated() == 0) {
            return Response.status(Response.Status.BAD_REQUEST).entity(response).build();
        }
        
        return Response.status(Response.Status.CREATED).entity(response).build();
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response getOrders(
        @QueryParam("status") String status,
        @QueryParam("customerName") String customerName,
        @QueryParam("establishmentCode") String establishmentCode,
        @DefaultValue("0") @QueryParam("page") int page,
        @DefaultValue("10") @QueryParam("size") int size
    ) {
        PagedOrderResponse pagedResponse = getOrdersUseCase.execute(
            status, 
            customerName, 
            establishmentCode,
            page, 
            size
        );
        return Response.ok(pagedResponse).build();
    }
}
```

### 4.4 Actualizar `OrderEventProducer` para batch
```java
package org.acme.infrastructure.messaging;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.acme.domain.Order;
import org.acme.infrastructure.rest.dto.OrderResponse;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@ApplicationScoped
public class OrderEventProducer {

    @Inject
    @Channel("order-events")
    Emitter<String> emitter;

    public void sendOrderCreatedEvent(Order order) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", "OrderCreated");
        event.put("orderId", order.getId());
        event.put("customerName", order.getCustomerName());
        event.put("productCode", order.getProductCode());
        event.put("quantity", order.getQuantity());
        event.put("status", order.getStatus());
        event.put("establishmentCode", order.getEstablishmentCode());
        event.put("timestamp", LocalDateTime.now().toString());

        String json = toJson(event);
        emitter.send(json);
    }

    public void sendBatchOrderCreatedEvent(List<OrderResponse> orders) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", "BatchOrderCreated");
        event.put("totalOrders", orders.size());
        event.put("orderIds", orders.stream().map(OrderResponse::getId).collect(Collectors.toList()));
        event.put("establishmentCodes", orders.stream()
            .map(OrderResponse::getEstablishmentCode)
            .distinct()
            .collect(Collectors.toList()));
        event.put("timestamp", LocalDateTime.now().toString());

        String json = toJson(event);
        emitter.send(json);
    }

    private String toJson(Map<String, Object> map) {
        // Simple JSON serialization - consider using Jackson in production
        StringBuilder sb = new StringBuilder("{");
        map.forEach((key, value) -> {
            sb.append("\"").append(key).append("\":");
            if (value instanceof String) {
                sb.append("\"").append(value).append("\"");
            } else if (value instanceof List) {
                sb.append("[");
                List<?> list = (List<?>) value;
                for (int i = 0; i < list.size(); i++) {
                    if (list.get(i) instanceof String) {
                        sb.append("\"").append(list.get(i)).append("\"");
                    } else {
                        sb.append(list.get(i));
                    }
                    if (i < list.size() - 1) sb.append(",");
                }
                sb.append("]");
            } else {
                sb.append(value);
            }
            sb.append(",");
        });
        sb.setLength(sb.length() - 1); // Remove last comma
        sb.append("}");
        return sb.toString();
    }
}
```

### 4.5 Test de batch
```java
package org.acme.infrastructure.rest;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.*;

@QuarkusTest
class OrderBatchResourceTest {

    private String establishmentCode;

    @BeforeEach
    void setup() {
        establishmentCode = "EST-BATCH-TEST";
        String estRequest = String.format("""
            {
                "code": "%s",
                "name": "Batch Test Store"
            }
            """, establishmentCode);

        given()
            .contentType(ContentType.JSON)
            .body(estRequest)
            .post("/establishments");
    }

    @Test
    void shouldCreateBatchOrders() {
        String requestBody = String.format("""
            {
                "orders": [
                    {
                        "customerName": "Customer A",
                        "productCode": "PROD-001",
                        "quantity": 5,
                        "establishmentCode": "%s"
                    },
                    {
                        "customerName": "Customer B",
                        "productCode": "PROD-002",
                        "quantity": 3,
                        "establishmentCode": "%s"
                    }
                ]
            }
            """, establishmentCode, establishmentCode);

        given()
            .contentType(ContentType.JSON)
            .body(requestBody)
        .when()
            .post("/orders/batch")
        .then()
            .statusCode(201)
            .body("totalCreated", equalTo(2))
            .body("orders.size()", equalTo(2))
            .body("errors.size()", equalTo(0))
            .body("orders[0].customerName", notNullValue())
            .body("orders[0].establishmentCode", equalTo(establishmentCode));
    }

    @Test
    void shouldHandlePartialFailuresInBatch() {
        String requestBody = String.format("""
            {
                "orders": [
                    {
                        "customerName": "Valid Customer",
                        "productCode": "PROD-001",
                        "quantity": 5,
                        "establishmentCode": "%s"
                    },
                    {
                        "customerName": "Invalid Customer",
                        "productCode": "PROD-002",
                        "quantity": 3,
                        "establishmentCode": "INVALID-EST"
                    }
                ]
            }
            """, establishmentCode);

        given()
            .contentType(ContentType.JSON)
            .body(requestBody)
        .when()
            .post("/orders/batch")
        .then()
            .statusCode(201)
            .body("totalCreated", equalTo(1))
            .body("orders.size()", equalTo(1))
            .body("errors.size()", equalTo(1))
            .body("errors[0].index", equalTo(1))
            .body("errors[0].message", containsString("Establishment not found"));
    }

    @Test
    void shouldRejectEmptyBatch() {
        String requestBody = """
            {
                "orders": []
            }
            """;

        given()
            .contentType(ContentType.JSON)
            .body(requestBody)
        .when()
            .post("/orders/batch")
        .then()
            .statusCode(400);
    }

    @Test
    void shouldRejectBatchOver100Orders() {
        StringBuilder orders = new StringBuilder("[");
        for (int i = 0; i < 101; i++) {
            orders.append(String.format("""
                {
                    "customerName": "Customer%d",
                    "productCode": "PROD-001",
                    "quantity": 1,
                    "establishmentCode": "%s"
                }
                """, i, establishmentCode));
            if (i < 100) orders.append(",");
        }
        orders.append("]");

        String requestBody = String.format("{\"orders\": %s}", orders);

        given()
            .contentType(ContentType.JSON)
            .body(requestBody)
        .when()
            .post("/orders/batch")
        .then()
            .statusCode(400);
    }
}
```

**✓ Checkpoint:** `./mvnw test` debe pasar. `./mvnw quarkus:dev` → Probar `POST /orders/batch` con 2-3 órdenes.

---

## Fase 5: Configuración y Documentación
**Duración estimada:** 1-2 horas

### 5.1 Actualizar `application.properties`
```properties
# Orders batch configuration
orders.batch.max-size=100

# RabbitMQ configuration (if using real RabbitMQ)
# mp.messaging.outgoing.order-events.connector=smallrye-rabbitmq
# mp.messaging.outgoing.order-events.exchange.name=orders.events
# mp.messaging.outgoing.order-events.routing-key=order.created
# rabbitmq-host=localhost
# rabbitmq-port=5672
# rabbitmq-username=guest
# rabbitmq-password=guest

# Oracle DB configuration (when ready to implement)
# quarkus.datasource.db-kind=oracle
# quarkus.datasource.jdbc.url=jdbc:oracle:thin:@localhost:1521:XE
# quarkus.datasource.username=system
# quarkus.datasource.password=oracle
```

### 5.2 Actualizar `README.md`
```markdown
# ...existing code...

## New Features

### Establishments Management
Manage store establishments and associate orders with them.

**Endpoints:**
- `POST /establishments` - Create establishment
- `GET /establishments` - List all establishments
- `GET /establishments/{code}` - Get establishment by code

**Example:**
```bash
curl -X POST http://localhost:8080/establishments \
  -H "Content-Type: application/json" \
  -d '{"code":"EST-001","name":"Main Store","address":"123 Main St"}'
```

### Batch Order Creation
Create multiple orders in a single request (max 100 orders per batch).

**Endpoint:**
- `POST /orders/batch`

**Example:**
```bash
curl -X POST http://localhost:8080/orders/batch \
  -H "Content-Type: application/json" \
  -d '{
    "orders": [
      {"customerName":"John","productCode":"A1","quantity":5,"establishmentCode":"EST-001"},
      {"customerName":"Jane","productCode":"B2","quantity":3,"establishmentCode":"EST-001"}
    ]
  }'
```

### Orders by Establishment
Filter orders by establishment code:
```bash
curl "http://localhost:8080/orders?establishmentCode=EST-001"
```

## Running Tests

```bash
# All tests
./mvnw test

# Specific test class
./mvnw test -Dtest=OrderBatchResourceTest
```

## Configuration

See `src/main/resources/application.properties` for:
- Batch size limits
- RabbitMQ connection (when enabled)
- Oracle DB connection (when enabled)
```

---

## Resumen de Archivos a Crear/Modificar

### ✅ Nuevos archivos (22):
1. `Establishment.java` (domain)
2. `EstablishmentRepository.java` (interface)
3. `OracleEstablishmentRepository.java` (impl)
4. `CreateEstablishmentRequest.java` (DTO)
5. `EstablishmentResponse.java` (DTO)
6. `EstablishmentMapper.java` (mapper)
7. `CreateEstablishmentUseCase.java`
8. `GetEstablishmentsUseCase.java`
9. `EstablishmentResource.java` (REST)
10. `BatchOrderRequest.java` (DTO)
11. `BatchOrderResponse.java` (DTO)
12. `CreateBatchOrdersUseCase.java`
13-22. Tests (10 archivos)

### 🔄 Archivos a modificar (8):
1. `Order.java` - agregar `establishmentId`, `establishmentCode`
2. `CreateOrderRequest.java` - agregar `establishmentCode`
3. `OrderResponse.java` - agregar campos establecimiento
4. `OrderMapper.java` - mapear campos establecimiento
5. `CreateOrderUseCase.java` - validar establecimiento
6. `GetOrdersUseCase.java` - filtro establecimiento
7. `OrderResource.java` - endpoint batch + filtro
8. `OrderEventProducer.java` - evento batch

---

## Comandos de Validación por Fase

```bash
# Fase 1
./mvnw test -Dtest=OracleEstablishmentRepositoryTest

# Fase 2
./mvnw test -Dtest=EstablishmentResourceTest
./mvnw quarkus:dev  # Probar endpoints manualmente

# Fase 3
./mvnw test -Dtest=OrderResourceWithEstablishmentTest

# Fase 4
./mvnw test -Dtest=OrderBatchResourceTest

# Fase 5 - All tests
./mvnw clean test
```

---

## Notas Adicionales

### Consideraciones de Diseño
1. **Arquitectura Hexagonal**: Se mantiene la separación domain → application → infrastructure
2. **Transaccionalidad**: Batch operations son transaccionales, pero con manejo de errores parciales
3. **Validación**: Se valida que establecimientos existan y estén activos antes de crear órdenes
4. **Eventos**: Se publican eventos tanto para órdenes individuales como batch

### Próximos Pasos (Post-Implementación)
1. Migrar de in-memory a Oracle DB con JDBC
2. Implementar RabbitMQ real (actualmente mock)
3. Agregar paginación para establecimientos
4. Implementar soft-delete para establecimientos
5. Agregar índices de BD para optimizar queries por establishmentCode
6. Implementar cache para establecimientos (frecuentemente consultados)

### Scripts de Migración SQL (Flyway)
```sql
-- V2__Add_establishments.sql
CREATE TABLE ESTABLISHMENTS (
    ID NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    CODE VARCHAR2(50) NOT NULL UNIQUE,
    NAME VARCHAR2(200) NOT NULL,
    ADDRESS VARCHAR2(500),
    ACTIVE NUMBER(1) DEFAULT 1,
    CREATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UPDATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IDX_ESTABLISHMENTS_CODE ON ESTABLISHMENTS(CODE);
CREATE INDEX IDX_ESTABLISHMENTS_ACTIVE ON ESTABLISHMENTS(ACTIVE);

-- V3__Add_establishment_to_orders.sql
ALTER TABLE ORDERS ADD (
    ESTABLISHMENT_ID NUMBER,
    ESTABLISHMENT_CODE VARCHAR2(50)
);

ALTER TABLE ORDERS ADD CONSTRAINT FK_ORDERS_ESTABLISHMENT 
    FOREIGN KEY (ESTABLISHMENT_ID) REFERENCES ESTABLISHMENTS(ID);

CREATE INDEX IDX_ORDERS_ESTABLISHMENT_CODE ON ORDERS(ESTABLISHMENT_CODE);
```
