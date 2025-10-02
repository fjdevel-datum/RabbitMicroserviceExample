-- Crear secuencia para orders empezando en 1000
CREATE SEQUENCE orders_SEQ START WITH 1000 INCREMENT BY 1;

-- Crear secuencia para order_events
CREATE SEQUENCE order_events_SEQ START WITH 1 INCREMENT BY 1;

-- Crear tabla orders
CREATE TABLE orders (
    id NUMBER PRIMARY KEY,
    customer_name VARCHAR2(255) NOT NULL,
    product_code VARCHAR2(255) NOT NULL,
    quantity NUMBER NOT NULL,
    status VARCHAR2(50) NOT NULL,
    created_at TIMESTAMP,
    processed_at TIMESTAMP
);

-- Crear tabla order_events
CREATE TABLE order_events (
    id NUMBER PRIMARY KEY,
    order_id NUMBER NOT NULL,
    event_type VARCHAR2(50) NOT NULL,
    event_time TIMESTAMP NOT NULL,
    details VARCHAR2(500),
    FOREIGN KEY (order_id) REFERENCES orders(id)
);