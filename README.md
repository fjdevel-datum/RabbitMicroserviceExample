Roadmap: API REST de Órdenes con Quarkus, RabbitMQ y Oracle DB
Este roadmap te guiará paso a paso en la creación de una aplicación Quarkus que gestiona órdenes de salida. La API permitirá crear una orden en estado "pendiente" a través de un endpoint POST. Un mensaje se enviará a una cola de RabbitMQ, y un listener en la misma aplicación procesará este mensaje para cambiar el estado de la orden a "procesado", todo conectado a una base de datos Oracle.

Fases del Proyecto:

Creación del Proyecto Quarkus: Inicialización del proyecto con las dependencias correctas. faltan depencias

Modelo de Datos y Persistencia: Creación de la entidad y configuración de la base de datos.

Desarrollo del Endpoint REST: Creación del servicio para recibir las órdenes.

Integración con RabbitMQ: Configuración y creación del productor y consumidor de mensajes.

Lógica de Negocio: Implementación del cambio de estado.

Pruebas: Verificación del funcionamiento correcto de la aplicación.

Paso 1: Configuración del Ambiente de Desarrollo 

Levanta los Contenedores de Docker:
Crea un archivo docker-compose.yml en la raíz de tu proyecto para gestionar los servicios de Oracle y RabbitMQ.

YAML

version: '3.8'
services:
  oracle-db:
    image: gvenzl/oracle-free:latest
    ports:
      - "1521:1521"
    environment:
      - ORACLE_PASSWORD=admin
    volumes:
      - oracle-data:/opt/oracle/oradata

  rabbitmq:
    image: rabbitmq:3.9-management
    ports:
      - "5672:5672" # Puerto para la aplicación
      - "15672:15672" # Interfaz de administración web
    environment:
      - RABBITMQ_DEFAULT_USER=user
      - RABBITMQ_DEFAULT_PASS=password

volumes:
  oracle-data:
Abre una terminal en la ubicación del archivo y ejecuta:

Bash

docker-compose up -d
Oracle DB estará disponible en localhost:1521.

RabbitMQ estará en localhost:5672 y la interfaz de gestión en http://localhost:15672 (usuario: user, contraseña: password).

Paso 2: Creación del Proyecto Quarkus 🚀
Usa el generador de proyectos de Quarkus para crear la estructura base.

Abre una terminal y ejecuta el siguiente comando Maven:

Bash

mvn io.quarkus.platform:quarkus-maven-plugin:3.2.0.Final:create \
    -DprojectGroupId=com.example \
    -DprojectArtifactId=quarkus-order-api \
    -DclassName="com.example.OrdenResource" \
    -Dpath="/ordenes" \
    -Dextensions="resteasy-reactive-jackson, hibernate-orm-panache, jdbc-oracle, quarkus-smallrye-reactive-messaging-rabbitmq"
Esto crea un proyecto con las extensiones necesarias:

resteasy-reactive-jackson: Para crear el endpoint REST.

hibernate-orm-panache: Para facilitar la interacción con la base de datos.

jdbc-oracle: El driver para conectarse a Oracle.

quarkus-smallrye-reactive-messaging-rabbitmq: Para la integración con RabbitMQ.

Paso 3: Modelo de Datos y Configuración de Persistencia 💾
Crear la Entidad Orden:
Crea un archivo Orden.java en src/main/java/com/example/. Esta clase representará la tabla en la base de datos.

Java

package com.example;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import javax.persistence.Entity;
import javax.persistence.Table;

@Entity
@Table(name = "ORDENES")
public class Orden extends PanacheEntity {

    public String producto;
    public int cantidad;
    public String estado; // "pendiente", "procesado"
}
Configurar la Conexión a la Base de Datos:
Abre el archivo src/main/resources/application.properties y añade la configuración para conectar Quarkus con el contenedor de Oracle.

Properties

# Oracle DB Configuration
quarkus.datasource.db-kind=oracle
quarkus.datasource.username=system
quarkus.datasource.password=admin
quarkus.datasource.jdbc.url=jdbc:oracle:thin:@localhost:1521/FREEPDB1

# Hibernate Configuration
quarkus.hibernate-orm.database.generation=drop-and-create # Para desarrollo, crea el schema automáticamente
Paso 4: Desarrollo del Endpoint REST 🌐
Ahora, modifica la clase OrdenResource que se generó para crear las órdenes.

Implementar el Endpoint POST:
Edita el archivo src/main/java/com/example/OrdenResource.java.

Java

package com.example;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;

@Path("/ordenes")
@ApplicationScoped
public class OrdenResource {

    @Inject
    @Channel("ordenes-out")
    Emitter<Long> ordenEmitter;

    @POST
    @Transactional
    @Produces(MediaType.APPLICATION_JSON)
    public Response crearOrden(Orden orden) {
        orden.estado = "pendiente";
        orden.persist();

        // Emitir el ID de la orden a RabbitMQ
        ordenEmitter.send(orden.id);

        return Response.status(Response.Status.CREATED).entity(orden).build();
    }
}
Paso 5: Integración con RabbitMQ 🐇
Vamos a configurar Quarkus para que se comunique con RabbitMQ.

Configurar Conectores de Mensajería:
Añade la siguiente configuración en application.properties.

Properties

# RabbitMQ connection
rabbitmq-host=localhost
rabbitmq-port=5672
rabbitmq-username=user
rabbitmq-password=password

# Reactive Messaging - Canal de salida (productor)
mp.messaging.outgoing.ordenes-out.connector=smallrye-rabbitmq
mp.messaging.outgoing.ordenes-out.exchange.name=ordenes-exchange
mp.messaging.outgoing.ordenes-out.routing.key=nueva-orden

# Reactive Messaging - Canal de entrada (consumidor)
mp.messaging.incoming.ordenes-in.connector=smallrye-rabbitmq
mp.messaging.incoming.ordenes-in.queue.name=ordenes-queue
mp.messaging.incoming.ordenes-in.exchange.name=ordenes-exchange
mp.messaging.incoming.ordenes-in.routing.key=nueva-orden
Crear el Listener (Consumidor):
Crea una nueva clase ProcesadorOrden que escuchará los mensajes de la cola y actualizará el estado de la orden.

Crea el archivo ProcesadorOrden.java en src/main/java/com/example/.

Java

package com.example;

import javax.enterprise.context.ApplicationScoped;
import javax.transaction.Transactional;

import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.jboss.logging.Logger;

@ApplicationScoped
public class ProcesadorOrden {

    private static final Logger LOG = Logger.getLogger(ProcesadorOrden.class);

    @Incoming("ordenes-in")
    @Transactional
    public void procesarOrden(Long ordenId) {
        LOG.infof("Recibido mensaje para la orden ID: %d", ordenId);

        Orden orden = Orden.findById(ordenId);
        if (orden != null) {
            orden.estado = "procesado";
            orden.persist();
            LOG.infof("Orden ID: %d actualizada a estado 'procesado'", ordenId);
        } else {
            LOG.warnf("No se encontró la orden con ID: %d", ordenId);
        }
    }
}
Paso 6: Ejecución y Pruebas Manuales 🧪
¡Es hora de ver si todo funciona!

Inicia la Aplicación Quarkus:
En tu terminal, ejecuta el modo de desarrollo:

Bash

./mvnw quarkus:dev
Prueba el Endpoint POST:
Usa una herramienta como curl o Postman para enviar una solicitud POST a http://localhost:8080/ordenes.

Con curl:

Bash

curl -X POST -H "Content-Type: application/json" -d '{
  "producto": "Laptop Gamer",
  "cantidad": 1
}' http://localhost:8080/ordenes
Verifica los Resultados:

Respuesta de la API: Deberías recibir una respuesta 201 Created con el JSON de la orden creada y su estado en "pendiente".

Logs de la Aplicación: En la consola donde ejecutas quarkus:dev, verás los logs. Primero, la orden se crea. Unos momentos después, el ProcesadorOrden debería imprimir que recibió el mensaje y actualizó la orden a "procesado".

Interfaz de RabbitMQ: Ve a http://localhost:15672. En la pestaña "Queues", deberías ver la cola ordenes-queue. Puedes observar el flujo de mensajes.

Base de Datos (Opcional): Si tienes un cliente de base de datos, puedes conectarte a Oracle y verificar que la orden se actualizó correctamente en la tabla ORDENES.

Paso 7: Pruebas Unitarias (Básico) ✅
Quarkus facilita la creación de pruebas. Aquí un ejemplo simple para tu endpoint.

Crea un archivo de prueba:
En src/test/java/com/example/, edita el archivo OrdenResourceTest.java.

Java

package com.example;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;

import javax.ws.rs.core.MediaType;

@QuarkusTest
public class OrdenResourceTest {

    @Test
    public void testCrearOrdenEndpoint() {
        String ordenJson = "{\"producto\":\"Teclado Mecanico\", \"cantidad\":2}";

        given()
          .contentType(MediaType.APPLICATION_JSON)
          .body(ordenJson)
          .when().post("/ordenes")
          .then()
             .statusCode(201)
             .body("id", notNullValue())
             .body("producto", is("Teclado Mecanico"))
             .body("estado", is("pendiente"));
    }
}
Ejecuta las pruebas:
Puedes ejecutarlas desde tu IDE o usando Maven:

Bash

./mvnw test