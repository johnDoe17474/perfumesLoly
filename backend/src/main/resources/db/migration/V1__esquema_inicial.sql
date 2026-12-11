-- Esquema inicial de Perfumes Loly. Ver docs/tecnico/modelo-de-datos.md.
-- Regla: una migración ya fusionada NUNCA se edita; los cambios van en V2, V3...

CREATE TABLE usuario (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre         VARCHAR(100) NOT NULL,
    email          VARCHAR(150) NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,
    rol            ENUM('VENDEDOR','ADMIN') NOT NULL,
    activo         BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en      DATETIME(6) NOT NULL,
    actualizado_en DATETIME(6) NOT NULL,
    CONSTRAINT uk_usuario_email UNIQUE (email)
);

CREATE TABLE cliente (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre         VARCHAR(100) NOT NULL,
    telefono       VARCHAR(20) NOT NULL,
    notas          VARCHAR(500),
    creado_en      DATETIME(6) NOT NULL,
    actualizado_en DATETIME(6) NOT NULL,
    CONSTRAINT uk_cliente_telefono UNIQUE (telefono)
);

CREATE TABLE producto (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre               VARCHAR(150) NOT NULL,
    marca                VARCHAR(100) NOT NULL,
    tipo                 ENUM('ORIGINAL','DECANT') NOT NULL,
    presentacion_ml      INT NOT NULL,
    precio               DECIMAL(10,2) NOT NULL,
    stock                INT NOT NULL DEFAULT 0,
    stock_minimo         INT NOT NULL DEFAULT 5,
    familia_olfativa     VARCHAR(50),
    notas_salida         VARCHAR(300),
    notas_corazon        VARCHAR(300),
    notas_fondo          VARCHAR(300),
    similar_a            VARCHAR(300),
    ocasion              VARCHAR(100),
    temporada            VARCHAR(100),
    descripcion          TEXT,
    imagen_url           VARCHAR(500),
    producto_original_id BIGINT,
    activo               BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en            DATETIME(6) NOT NULL,
    actualizado_en       DATETIME(6) NOT NULL,
    CONSTRAINT fk_producto_original FOREIGN KEY (producto_original_id) REFERENCES producto (id),
    CONSTRAINT ck_producto_stock CHECK (stock >= 0)
);

CREATE TABLE lote (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    producto_id    BIGINT NOT NULL,
    cantidad       INT NOT NULL,
    costo_unitario DECIMAL(10,2) NOT NULL,
    fecha_ingreso  DATE NOT NULL,
    notas          VARCHAR(300),
    creado_en      DATETIME(6) NOT NULL,
    CONSTRAINT fk_lote_producto FOREIGN KEY (producto_id) REFERENCES producto (id)
);

CREATE TABLE venta (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    cliente_id BIGINT NOT NULL,
    canal      ENUM('WEB','PRESENCIAL') NOT NULL,
    tipo_pago  ENUM('CONTADO','CREDITO') NOT NULL,
    estado     ENUM('PENDIENTE_PAGO','PAGADA','CANCELADA') NOT NULL,
    total      DECIMAL(10,2) NOT NULL,
    saldo      DECIMAL(10,2) NOT NULL,
    motivo_cancelacion VARCHAR(300),
    usuario_id BIGINT,
    creado_en  DATETIME(6) NOT NULL,
    CONSTRAINT fk_venta_cliente FOREIGN KEY (cliente_id) REFERENCES cliente (id),
    CONSTRAINT fk_venta_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
);

CREATE TABLE venta_detalle (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    venta_id        BIGINT NOT NULL,
    producto_id     BIGINT NOT NULL,
    cantidad        INT NOT NULL,
    precio_unitario DECIMAL(10,2) NOT NULL,
    subtotal        DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_detalle_venta FOREIGN KEY (venta_id) REFERENCES venta (id),
    CONSTRAINT fk_detalle_producto FOREIGN KEY (producto_id) REFERENCES producto (id)
);

CREATE TABLE abono (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    venta_id           BIGINT NOT NULL,
    monto              DECIMAL(10,2) NOT NULL,
    metodo             ENUM('EFECTIVO','TRANSFERENCIA','MERCADO_PAGO') NOT NULL,
    referencia         VARCHAR(100),
    cancelado          BOOLEAN NOT NULL DEFAULT FALSE,
    motivo_cancelacion VARCHAR(300),
    usuario_id         BIGINT,
    creado_en          DATETIME(6) NOT NULL,
    CONSTRAINT fk_abono_venta FOREIGN KEY (venta_id) REFERENCES venta (id),
    CONSTRAINT fk_abono_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
);

CREATE TABLE movimiento_inventario (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    producto_id BIGINT NOT NULL,
    tipo        ENUM('ENTRADA','VENTA','MUESTRA','AJUSTE','CANCELACION_VENTA') NOT NULL,
    cantidad    INT NOT NULL,
    lote_id     BIGINT,
    venta_id    BIGINT,
    motivo      VARCHAR(300),
    usuario_id  BIGINT,
    creado_en   DATETIME(6) NOT NULL,
    CONSTRAINT fk_mov_producto FOREIGN KEY (producto_id) REFERENCES producto (id),
    CONSTRAINT fk_mov_lote FOREIGN KEY (lote_id) REFERENCES lote (id),
    CONSTRAINT fk_mov_venta FOREIGN KEY (venta_id) REFERENCES venta (id),
    CONSTRAINT fk_mov_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
);

CREATE TABLE pago_mercado_pago (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    venta_id       BIGINT NOT NULL,
    preference_id  VARCHAR(100),
    payment_id     VARCHAR(100),
    estado         VARCHAR(30),
    actualizado_en DATETIME(6) NOT NULL,
    CONSTRAINT fk_pmp_venta FOREIGN KEY (venta_id) REFERENCES venta (id),
    CONSTRAINT uk_pmp_payment UNIQUE (payment_id)
);

CREATE TABLE solicitud_prueba (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    cliente_id   BIGINT NOT NULL,
    estado       ENUM('PENDIENTE','AGENDADA','ATENDIDA','CANCELADA') NOT NULL,
    fecha_visita DATE,
    notas        VARCHAR(500),
    creado_en    DATETIME(6) NOT NULL,
    CONSTRAINT fk_solicitud_cliente FOREIGN KEY (cliente_id) REFERENCES cliente (id)
);

CREATE TABLE solicitud_prueba_producto (
    solicitud_prueba_id BIGINT NOT NULL,
    producto_id         BIGINT NOT NULL,
    PRIMARY KEY (solicitud_prueba_id, producto_id),
    CONSTRAINT fk_spp_solicitud FOREIGN KEY (solicitud_prueba_id) REFERENCES solicitud_prueba (id),
    CONSTRAINT fk_spp_producto FOREIGN KEY (producto_id) REFERENCES producto (id)
);
