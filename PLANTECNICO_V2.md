# PLANTECNICO_V2 — Plan de Implementación Técnico (Alineado con auditoría)

Fecha: 2025-10-02
Origen: PLANTECNICO.md (v1) + AUDITORIA_PLANTECNICO.md

Resumen: esta versión corrige las discrepancias detectadas en la auditoría y adapta el plan a la arquitectura real del proyecto (Clean Architecture, Ports & Adapters, Panache, Flyway).

---

## Objetivos principales
- Asociar órdenes a establecimientos (persistidos en BD) usando Panache
- Permitir creación batch de órdenes en una única petición
- Mantener la separación Application (ports/usecases) vs Infrastructure (adapters) y constructor injection
- Registrar eventos de auditoría en `order_events` para cada orden creada (individual/batch)

---

## Pre-Fase 0: Preparación de la Base de Datos (Flyway)
Duración: 30-45 min

Archivos a crear en `src/main/resources/db/migration/`:

- `V2__Add_establishments.sql`
- `V3__Add_establishment_to_orders.sql`

Contenido (resumen):

V2__Add_establishments.sql
```sql
-- Create establishments table and sequence
CREATE SEQUENCE establishments_SEQ START WITH 1 INCREMENT BY 1;

CREATE TABLE establishments (
  id NUMBER PRIMARY KEY,
  code VARCHAR2(50) NOT NULL UNIQUE,
  name VARCHAR2(200) NOT NULL,
  address VARCHAR2(500),
  active NUMBER(1) DEFAULT 1,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IDX_ESTABLISHMENTS_CODE ON establishments(code);
CREATE INDEX IDX_ESTABLISHMENTS_ACTIVE ON establishments(active);
```

V3__Add_establishment_to_orders.sql
```sql
ALTER TABLE orders ADD (
  establishment_id NUMBER,
  establishment_code VARCHAR2(50)
);

ALTER TABLE orders ADD CONSTRAINT FK_ORDERS_ESTABLISHMENT 
  FOREIGN KEY (establishment_id) REFERENCES establishments(id);

CREATE INDEX IDX_ORDERS_ESTABLISHMENT_CODE ON orders(establishment_code);
```

Verificación:
- Ejecutar `./mvnw flyway:migrate` contra el entorno local configurado en `application.properties`

---

## Fase 1 (corregida): Modelo de Dominio (Establishment)
Duración: 1-2 horas

1. Crear `src/main/java/org/acme/domain/Establishment.java` como PanacheEntity (campos públicos) para mantener consistencia con `Order.java`.

2. Crear port en `src/main/java/org/acme/application/ports/EstablishmentRepositoryPort.java` (interfaz) siguiendo el patrón existente: `save`, `findById`, `findByCode`, `findAll`, `findAllActive`, `existsByCode`.

3. Implementar adapter `src/main/java/org/acme/infrastructure/adapters/EstablishmentRepositoryAdapter.java` que use Panache API (persist(), find(), list(), count()).

4. Tests unitarios/integración:
- `EstablishmentRepositoryAdapterTest` (usar @QuarkusTest, limpiar BD en @BeforeEach con Panache deleteAll())

Verificación:
- `./mvnw test -Dtest=EstablishmentRepositoryAdapterTest`

---

## Fase 2 (corregida): CRUD REST para Establecimientos
Duración: 2-3 horas

1. DTOs: `CreateEstablishmentRequest`, `EstablishmentResponse` (ubicados en infra/rest/dto)
2. Mapper: `EstablishmentMapper` en `application/mappers`
3. Use cases: `CreateEstablishmentUseCase`, `GetEstablishmentsUseCase` — usar constructor injection (seguir ejemplo `CreateOrderUseCase` existente)
4. Resource: `EstablishmentResource` (REST).
5. Tests de integración: `EstablishmentResourceTest` (limpiar BD entre tests con Panache deleteAll()).

Notas:
- Añadir validaciones solo si `quarkus-hibernate-validator` está presente; si no, agregar dependencia antes.

---

## Fase 3 (corregida): Integración de Establishment en Orders
Duración: 2-3 horas

1. Modificar `Order.java`: agregar campos públicos `public Long establishmentId; public String establishmentCode;` y mapear columnas con @Column.
2. Actualizar `OrderRepositoryAdapter` para soportar consultas filtradas por `establishmentCode`, `status`, `customerName`, con JPQL o PanacheQuery.
3. Actualizar `CreateOrderUseCase`:
   - Cambiar a constructor injection (si no lo está ya)
   - Validar existencia y estado del establecimiento usando `EstablishmentRepositoryPort`
   - Asignar `establishmentId` y `establishmentCode` antes de persistir
   - Guardar evento en `OrderEventRepositoryPort` para auditoría (usar existing OrderEvent entity)
4. Actualizar DTOs/mapper/Resource (`CreateOrderRequest`, `OrderResponse`, `OrderMapper`, `OrderResource`) para incluir `establishmentCode` en create y filtro en GET
5. Tests: actualizar tests existentes y añadir `OrderResourceWithEstablishmentTest`; limpiar BD entre tests

---

## Fase 4 (corregida): Batch Orders
Duración: 3-4 horas

1. DTOs: `BatchOrderRequest`, `BatchOrderResponse`
2. Use case: `CreateBatchOrdersUseCase` con constructor injection, que:
   - Pre-valida códigos de establecimientos (un query por cada código o un single query con IN)
   - Crea órdenes iterando el batch, captura errores parciales
   - Persiste events en `OrderEventRepositoryPort` por cada orden creada
   - Publica evento batch via `MessagePublisherPort` (adaptador RabbitMQ existente)
3. Endpoint: `/orders/batch` en `OrderResource` (usa @Valid para las restricciones)
4. Tests: `OrderBatchResourceTest` con cleanup de BD y verificación de eventos (si es posible mockear `MessagePublisherPort` en tests unitarios)

---

## Fase 5: Tests, errores y QA
Duración: 1-2 horas

- Añadir `ExceptionMapper` global para `IllegalArgumentException` y otros errores de validación
- Asegurar que todos los tests limpian la BD (@Transactional o Panache deleteAll())
- Ejecutar `./mvnw clean test` y corregir fallos

---

## Fase 6: Documentación y despliegue
Duración: 1 hora

- Actualizar `CLEAN_ARCHITECTURE.md` con Establishment y ports/adapters nuevos
- Actualizar `README.md` con ejemplos de uso
- Actualizar `application.properties` con `orders.batch.max-size` y propiedades RabbitMQ si se usarán

---

## Contrato mínimo para los cambios (inputs/outputs)

- Inputs: CreateOrderRequest (customerName, productCode, quantity, establishmentCode)
- Outputs: OrderResponse con establishmentId y establishmentCode
- Error modes: establishment not found, establishment inactive, validation errors, batch limit exceeded

---

## Edge cases y decisiones de diseño

- Batch size: 100 (configurable via property `orders.batch.max-size`)
- Transaccionalidad: `CreateBatchOrdersUseCase` debe permitir errores parciales. Cada orden se persiste en la DB individualmente dentro de la transacción del use case (si quiere rollback total, cambiar la estrategia)
- Duplicados: definir criterio (por ejemplo: no deduplicar por ahora)
- Auditoría: guardar `OrderEvent` por cada orden (individual y batch)

---

## Archivos a crear/editar (resumen)

- Crear: domain/Establishment.java
- Crear: application/ports/EstablishmentRepositoryPort.java
- Crear: infrastructure/adapters/EstablishmentRepositoryAdapter.java
- Crear: db/migration/V2__Add_establishments.sql
- Crear: db/migration/V3__Add_establishment_to_orders.sql
- Crear: application/mappers/EstablishmentMapper.java
- Crear: infrastructure/rest/dto/CreateEstablishmentRequest.java
- Crear: infrastructure/rest/dto/EstablishmentResponse.java
- Crear: application/usecases/CreateEstablishmentUseCase.java
- Crear: infrastructure/rest/EstablishmentResource.java
- Modificar: domain/Order.java (agregar campos)
- Modificar: application/usecases/CreateOrderUseCase.java (validar establishment)
- Modificar: infrastructure/adapters/OrderRepositoryAdapter.java (queries)
- Modificar: infrastructure/rest/OrderResource.java (batch endpoint + filter)
- Crear: application/usecases/CreateBatchOrdersUseCase.java
- Crear: infrastructure/rest/dto/BatchOrderRequest.java
- Crear: infrastructure/rest/dto/BatchOrderResponse.java
- Tests: varios (ver plan detallado)

---

## Comandos clave

```powershell
# Ejecutar migraciones
./mvnw flyway:migrate

# Ejecutar tests (por fase)
./mvnw test -Dtest=EstablishmentRepositoryAdapterTest
./mvnw test -Dtest=EstablishmentResourceTest
./mvnw test -Dtest=OrderResourceWithEstablishmentTest
./mvnw test -Dtest=OrderBatchResourceTest

# Ejecutar todo
./mvnw clean test
```