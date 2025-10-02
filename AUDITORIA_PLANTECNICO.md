# Auditoría del Plan Técnico de Implementación

**Fecha:** 2 de octubre, 2025  
**Documento auditado:** PLANTECNICO.md  
**Auditor:** GitHub Copilot  

---

## 🔴 PROBLEMAS CRÍTICOS IDENTIFICADOS

### 1. **VIOLACIÓN DE CLEAN ARCHITECTURE EXISTENTE**

**Problema:** El plan técnico propone una estructura que **NO COINCIDE** con la arquitectura actual del proyecto.

**Arquitectura Actual (según CLEAN_ARCHITECTURE.md):**
```
domain/
  ├── Order.java (PanacheEntity)
  └── OrderEvent.java
application/
  ├── ports/                    # ← INTERFACES (Dependency Inversion)
  │   ├── OrderRepositoryPort.java
  │   ├── OrderEventRepositoryPort.java
  │   └── MessagePublisherPort.java
  ├── usecases/
  └── mappers/
infrastructure/
  ├── adapters/                 # ← IMPLEMENTACIONES de ports
  │   ├── OrderRepositoryAdapter.java
  │   ├── OrderEventRepositoryAdapter.java
  │   └── RabbitMQMessagePublisherAdapter.java
  └── rest/
```

**Lo que propone el plan (INCORRECTO):**
```
domain/
  └── repositories/             # ❌ INTERFACES en domain (viola clean arch)
      └── EstablishmentRepository.java
infrastructure/
  └── persistence/oracle/       # ❌ No existe esta estructura
      └── OracleEstablishmentRepository.java
```

**Corrección necesaria:**
```
application/
  └── ports/                    # ✅ INTERFACES aquí
      └── EstablishmentRepositoryPort.java
infrastructure/
  └── adapters/                 # ✅ IMPLEMENTACIONES aquí
      └── EstablishmentRepositoryAdapter.java
```

---

### 2. **USO DE MOCKS EN LUGAR DE PANACHE (VIOLACIÓN GRAVE)**

**Problema:** El plan propone usar in-memory mock con ConcurrentHashMap cuando el proyecto usa **Panache + Oracle DB + Flyway**.

**Código propuesto (INCORRECTO):**
```java
@ApplicationScoped
public class OracleEstablishmentRepository implements EstablishmentRepository {
    
    // ❌ In-memory mock - will be replaced with JDBC
    private final Map<Long, Establishment> storage = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);
    // ...
}
```

**Lo que DEBE ser (siguiendo patrón actual):**
```java
// domain/Establishment.java
@Entity
@Table(name = "establishments")
public class Establishment extends PanacheEntity {
    
    @SequenceGenerator(name = "establishment_seq", 
                      sequenceName = "establishments_SEQ", 
                      allocationSize = 1)
    @GeneratedValue(strategy = GenerationType.SEQUENCE, 
                   generator = "establishment_seq")
    public Long id;
    
    @Column(name = "code", nullable = false, unique = true)
    public String code;
    
    @Column(name = "name", nullable = false)
    public String name;
    
    @Column(name = "address")
    public String address;
    
    @Column(nullable = false)
    public boolean active = true;
    
    @Column(name = "created_at")
    public LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    public LocalDateTime updatedAt;
}

// application/ports/EstablishmentRepositoryPort.java
public interface EstablishmentRepositoryPort {
    Establishment save(Establishment establishment);
    Establishment findById(Long id);
    Establishment findByCode(String code);
    List<Establishment> findAll();
    List<Establishment> findAllActive();
    boolean existsByCode(String code);
}

// infrastructure/adapters/EstablishmentRepositoryAdapter.java
@ApplicationScoped
public class EstablishmentRepositoryAdapter implements EstablishmentRepositoryPort {
    
    @Override
    public Establishment save(Establishment establishment) {
        establishment.persist();
        return establishment;
    }

    @Override
    public Establishment findByCode(String code) {
        return Establishment.find("code", code).firstResult();
    }

    @Override
    public List<Establishment> findAllActive() {
        return Establishment.list("active = true");
    }
    
    @Override
    public boolean existsByCode(String code) {
        return Establishment.count("code", code) > 0;
    }
    
    // ... más métodos
}
```

---

### 3. **FALTA MIGRACIÓN FLYWAY**

**Problema:** El plan menciona scripts SQL al final pero NO los integra en la secuencia de implementación.

**Dónde debe estar:**
- `src/main/resources/db/migration/V2__Add_establishments.sql`
- `src/main/resources/db/migration/V3__Add_establishment_to_orders.sql`

**Debe ejecutarse ANTES de la Fase 1**, no al final.

---

### 4. **INCONSISTENCIA EN NOMBRADO DE ENTIDADES**

**Problema:** El plan usa `Order.java` con getters/setters cuando la entidad actual usa **campos públicos** (patrón Panache).

**Actual (Order.java):**
```java
@Entity
@Table(name = "orders")
public class Order extends PanacheEntity {
    public Long id;              // ✅ Público
    public String customerName;  // ✅ Público
    public String productCode;
    public Integer quantity;
    public String status;
    // ...
}
```

**Propuesta del plan (INCONSISTENTE):**
```java
public class Establishment {
    private Long id;             // ❌ Privado
    private String code;
    // ... con getters/setters
}
```

**Corrección:** Debe usar campos públicos para mantener consistencia con Panache.

---

### 5. **FALTA DE REFERENCIA A ARQUITECTURA EXISTENTE**

**Problema:** El plan NO menciona:
- Ports pattern (usado en el proyecto actual)
- MessagePublisherPort (existente para eventos)
- OrderEventRepositoryPort (para auditoría)
- Patrón de constructor en Use Cases (inyección vía constructor, no @Inject)

**Ejemplo actual:**
```java
@ApplicationScoped
public class CreateOrderUseCase {
    private final OrderRepositoryPort orderRepository;
    private final MessagePublisherPort messagePublisher;

    public CreateOrderUseCase(OrderRepositoryPort orderRepository, 
                             MessagePublisherPort messagePublisher) {
        this.orderRepository = orderRepository;
        this.messagePublisher = messagePublisher;
    }
}
```

**El plan propone (INCONSISTENTE):**
```java
@ApplicationScoped
public class CreateEstablishmentUseCase {
    @Inject
    EstablishmentRepository repository;  // ❌ Field injection
}
```

---

### 6. **INCONSISTENCIA EN DTOs Y VALIDACIONES**

**Problema:** Los DTOs actuales NO usan validaciones Jakarta en el código existente, pero el plan las agrega.

**Verificar si el proyecto tiene:**
- `quarkus-hibernate-validator` en pom.xml
- Si no está, agregar dependencia primero

---

### 7. **FALTA DE INTEGRACIÓN CON OrderEventRepositoryPort**

**Problema:** El plan crea eventos de batch pero NO aprovecha el sistema de auditoría existente (`OrderEvent`).

**Lo que existe:**
```java
@Entity
@Table(name = "order_events")
public class OrderEvent extends PanacheEntity {
    public Long orderId;
    public String eventType;
    public LocalDateTime eventTime;
    public String details;
}
```

**Lo que debería hacer el batch:**
```java
// Guardar eventos de auditoría para cada orden creada
orderEventRepository.save(new OrderEvent(
    savedOrder.id, 
    "ORDER_CREATED_BATCH", 
    LocalDateTime.now(), 
    "Order created in batch #" + batchId
));
```

---

### 8. **TESTS PROPUESTOS NO CONSIDERAN ESTADO DE BD**

**Problema:** Los tests propuestos usan `@BeforeEach` pero NO limpian la BD entre tests.

**Necesario agregar:**
```java
@TestTransaction
@QuarkusTest
class EstablishmentResourceTest {

    @BeforeEach
    @Transactional
    void cleanup() {
        Establishment.deleteAll();  // Limpiar BD entre tests
        Order.deleteAll();
    }
    
    @Test
    void shouldCreateEstablishment() {
        // ...
    }
}
```

---

## 🟡 PROBLEMAS MEDIOS

### 9. **Falta de manejo de errores consistente**

El proyecto actual no tiene ExceptionMappers. Si se van a manejar excepciones:

```java
@Provider
public class IllegalArgumentExceptionMapper 
    implements ExceptionMapper<IllegalArgumentException> {
    
    @Override
    public Response toResponse(IllegalArgumentException exception) {
        return Response.status(Response.Status.BAD_REQUEST)
            .entity(Map.of("error", exception.getMessage()))
            .build();
    }
}
```

### 10. **OrderMapper actual vs propuesto**

**Actual:** Solo tiene `toResponse(Order order)`  
**Propuesto:** Agrega establecimiento pero NO actualiza el mapper existente correctamente

---

## 🟢 COSAS QUE ESTÁN BIEN

1. ✅ Estructura de fases iterativas
2. ✅ Checkpoints de validación por fase
3. ✅ Tests de integración por funcionalidad
4. ✅ Idea de batch con manejo de errores parciales
5. ✅ Paginación propuesta

---

## 📋 PLAN DE CORRECCIÓN PROPUESTO

### **Pre-Fase 0: Preparación de Base de Datos**
**Duración:** 30 minutos

**Tareas:**
1. Crear `V2__Add_establishments.sql` con secuencia + tabla
2. Crear `V3__Add_establishment_to_orders.sql` para FK
3. Ejecutar Flyway: `./mvnw flyway:migrate`
4. Validar esquema en BD

### **Fase 1 CORREGIDA: Modelo de Dominio Establishment**
**Duración:** 1-2 horas

**Archivos a crear:**

1. **domain/Establishment.java** (PanacheEntity con campos públicos)
2. **application/ports/EstablishmentRepositoryPort.java** (interfaz)
3. **infrastructure/adapters/EstablishmentRepositoryAdapter.java** (implementación Panache)
4. **Test:** EstablishmentRepositoryAdapterTest.java

**Validación:**
```bash
./mvnw test -Dtest=EstablishmentRepositoryAdapterTest
```

### **Fase 2 CORREGIDA: CRUD de Establecimientos**
**Duración:** 2-3 horas

**Archivos:**
1. DTOs (CreateEstablishmentRequest, EstablishmentResponse)
2. EstablishmentMapper
3. CreateEstablishmentUseCase (con constructor injection)
4. GetEstablishmentsUseCase
5. EstablishmentResource
6. Tests de integración

**Validación:**
```bash
./mvnw test -Dtest=EstablishmentResourceTest
./mvnw quarkus:dev  # Probar manualmente
```

### **Fase 3 CORREGIDA: Modificar Order para soportar Establishment**
**Duración:** 2-3 horas

**Modificaciones:**
1. `Order.java` - agregar campos establishment (públicos)
2. `CreateOrderRequest.java` - agregar establishmentCode
3. `OrderResponse.java` - agregar campos establishment
4. `OrderMapper.java` - mapear nuevos campos
5. `CreateOrderUseCase.java` - validar establishment + inyectar port
6. `GetOrdersUseCase.java` - filtro establishment
7. `OrderRepositoryAdapter.java` - query con filtro
8. `OrderResource.java` - parámetro establishmentCode
9. Tests actualizados

**Importante:** Actualizar TODOS los tests existentes para incluir establishmentCode obligatorio.

### **Fase 4 CORREGIDA: Batch de Órdenes**
**Duración:** 3-4 horas

**Archivos:**
1. BatchOrderRequest/Response DTOs
2. CreateBatchOrdersUseCase
3. OrderResource - endpoint /batch
4. Integrar con OrderEventRepositoryPort para auditoría
5. Actualizar MessagePublisherPort para eventos batch
6. Tests

### **Fase 5: Documentación y Configuración**
**Duración:** 1 hora

1. Actualizar README.md
2. Actualizar CLEAN_ARCHITECTURE.md con Establishment
3. Documentar endpoints nuevos
4. application.properties (configuraciones batch)

---

## 📊 RESUMEN DE CAMBIOS NECESARIOS AL PLAN

| # | Problema | Severidad | Acción |
|---|----------|-----------|--------|
| 1 | Violación Clean Architecture | 🔴 Crítico | Rediseñar estructura ports/adapters |
| 2 | Uso de mocks en lugar de Panache | 🔴 Crítico | Reescribir con PanacheEntity |
| 3 | Falta Flyway migrations | 🔴 Crítico | Crear Pre-Fase 0 con SQL |
| 4 | Inconsistencia en campos (public vs private) | 🔴 Crítico | Usar campos públicos |
| 5 | No usa constructor injection | 🟡 Medio | Cambiar a constructor DI |
| 6 | Tests sin cleanup de BD | 🟡 Medio | Agregar @TestTransaction |
| 7 | No integra OrderEvent | 🟡 Medio | Agregar auditoría batch |
| 8 | Falta ExceptionMapper | 🟢 Menor | Agregar manejo global |

---

## 🎯 RECOMENDACIONES FINALES

### 1. **ANTES de empezar cualquier fase:**
   - Leer CLEAN_ARCHITECTURE.md completamente
   - Analizar el código actual de Order/OrderRepositoryAdapter
   - Entender el patrón Ports & Adapters usado

### 2. **Durante la implementación:**
   - Mantener consistencia con estilos existentes
   - Usar Panache, NO mocks
   - Usar constructor injection, NO field injection
   - Seguir convención de campos públicos en entities

### 3. **Validación continua:**
   - Ejecutar `./mvnw compile` después de cada clase
   - Ejecutar tests frecuentemente
   - Validar con `./mvnw quarkus:dev` en cada checkpoint

### 4. **Referencias clave durante implementación:**
   - `CLEAN_ARCHITECTURE.md` - Estructura y patrones
   - `Order.java` - Patrón de entity con Panache
   - `OrderRepositoryAdapter.java` - Patrón de adapter
   - `CreateOrderUseCase.java` - Patrón de use case
   - `V1__Create_tables_and_sequence.sql` - Patrón de migrations

---

## ✅ CONCLUSIÓN

El plan técnico tiene **buenas intenciones** pero requiere **correcciones significativas** para alinearse con:
- La arquitectura Clean existente del proyecto
- El uso de Panache + Oracle + Flyway
- Los patrones establecidos (Ports & Adapters)
- Las convenciones de código del proyecto

**Riesgo si se implementa tal cual está:** Alto - Generaría inconsistencias arquitectónicas y código que no funciona con la BD real.

**Recomendación:** Crear un **PLANTECNICO_V2.md** corregido antes de comenzar la implementación.

---

**Siguiente paso sugerido:**  
¿Quieres que genere el **PLANTECNICO_V2.md** corregido con todos los ajustes necesarios?
