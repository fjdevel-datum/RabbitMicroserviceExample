# Clean Architecture Structure - Order Processing Microservice

## Overview
This microservice follows Clean Architecture principles with proper separation of concerns across layers.

## Layer Structure

```
src/main/java/org/acme/
│
├── domain/                          # Domain Layer (Entities)
│   ├── Order.java                   # Order entity with business rules
│   └── OrderEvent.java              # Event entity for audit trail
│
├── application/                     # Application Layer (Business Logic)
│   ├── ports/                       # Interfaces (dependency inversion)
│   │   ├── OrderRepositoryPort.java
│   │   ├── OrderEventRepositoryPort.java
│   │   └── MessagePublisherPort.java
│   │
│   ├── usecases/                    # Business use cases
│   │   ├── CreateOrderUseCase.java  # Create new order + publish to RabbitMQ
│   │   ├── ProcessOrderUseCase.java # Process pending order
│   │   └── GetOrdersUseCase.java    # Query orders with pagination
│   │
│   └── mappers/                     # Domain <-> DTO mapping
│       └── OrderMapper.java
│
└── infrastructure/                  # Infrastructure Layer (External concerns)
    ├── adapters/                    # Port implementations
    │   ├── OrderRepositoryAdapter.java
    │   ├── OrderEventRepositoryAdapter.java
    │   ├── RabbitMQMessagePublisherAdapter.java
    │   └── RabbitMQMessageConsumerAdapter.java
    │
    └── rest/                        # REST API layer
        ├── OrderResource.java       # REST endpoints
        │
        └── dto/                     # REST API contracts (DTOs)
            ├── CreateOrderRequest.java
            ├── OrderResponse.java
            └── PagedOrderResponse.java

```

## Dependency Flow

```
┌────────────────────────────────────────────────────────────────┐
│                         Domain Layer                           │
│  Pure business entities with no external dependencies          │
│  • Order, OrderEvent                                           │
└────────────────────────────────────────────────────────────────┘
                              ▲
                              │ (depends on)
┌────────────────────────────────────────────────────────────────┐
│                      Application Layer                         │
│  Business logic and use cases                                  │
│  • Ports (interfaces)                                          │
│  • Use Cases                                                   │
│  • Mappers                                                     │
└────────────────────────────────────────────────────────────────┘
                              ▲
                              │ (implements/depends on)
┌────────────────────────────────────────────────────────────────┐
│                    Infrastructure Layer                        │
│  External concerns and technical details                       │
│  • REST Controllers (infrastructure/rest)                      │
│  • Repository Adapters (infrastructure/adapters)               │
│  • Messaging Adapters (infrastructure/adapters)                │
└────────────────────────────────────────────────────────────────┘
```

## Request Flow Example

### Create Order Flow:
```
1. HTTP POST /orders
   ↓
2. OrderResource (REST Adapter)
   ↓
3. CreateOrderUseCase
   ↓
4. OrderRepositoryPort.save()
   ↓
5. OrderRepositoryAdapter (uses Panache)
   ↓
6. Database (Oracle)

And in parallel:

3. CreateOrderUseCase
   ↓
4. MessagePublisherPort.publishOrderCreated()
   ↓
5. RabbitMQMessagePublisherAdapter
   ↓
6. RabbitMQ
```

### Process Order Flow:
```
1. RabbitMQ Message
   ↓
2. RabbitMQMessageConsumerAdapter
   ↓
3. ProcessOrderUseCase
   ↓
4. OrderRepositoryPort.findById() + save()
   ↓
5. OrderRepositoryAdapter
   ↓
6. Database (Oracle)
```

## Clean Architecture Principles Applied

### 1. Dependency Rule
- **Domain** has NO dependencies (pure Java)
- **Application** depends only on Domain
- **Infrastructure** depends on Application (via ports)

### 2. Separation of Concerns
- **Domain**: Business entities and rules
- **Application**: Business logic orchestration
- **Infrastructure**: Technical implementation details

### 3. Dependency Inversion
- Application defines **ports** (interfaces)
- Infrastructure implements **adapters**
- High-level modules don't depend on low-level modules

### 4. Testability
- Use cases can be tested with mocked ports
- Domain entities can be tested in isolation
- Infrastructure can be tested independently

## Key Benefits

✅ **Maintainability**: Clear separation makes changes easier
✅ **Testability**: Each layer can be tested independently
✅ **Flexibility**: Easy to swap implementations (e.g., replace RabbitMQ with Kafka)
✅ **Scalability**: Business logic is independent of frameworks
✅ **Framework Independence**: Core business logic doesn't depend on Quarkus/JPA

## Technologies Used

- **Framework**: Quarkus 3.28.1
- **Persistence**: Hibernate ORM with Panache
- **Database**: Oracle DB
- **Messaging**: RabbitMQ (via SmallRye Reactive Messaging)
- **REST**: Jakarta REST (RESTEasy Reactive)
- **DI**: CDI (Contexts and Dependency Injection)

## Notes

- All REST controllers are in `infrastructure/rest` package
- All REST DTOs are in `infrastructure/rest/dto` package (REST API contracts)
- All adapters (DB, messaging) are in `infrastructure/adapters` package
- Use cases are the entry points for all business operations
- DTOs are used only at infrastructure boundaries (REST API layer)
- OrderMapper translates between domain entities and REST DTOs
