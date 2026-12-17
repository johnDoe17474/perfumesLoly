# Modelo de datos

Base de datos: **MySQL 8**. El esquema se crea y cambia **solo** con migraciones Flyway
(`backend/src/main/resources/db/migration/V{n}__descripcion.sql`). Una migración ya fusionada nunca se edita:
se crea otra nueva.

Convenciones: tablas en singular y `snake_case`; clave primaria `id BIGINT AUTO_INCREMENT`; montos `DECIMAL(10,2)`;
fechas en UTC; columnas `creado_en` y `actualizado_en` en tablas principales.

## Diagrama

```mermaid
erDiagram
    USUARIO ||--o{ VENTA : registra
    USUARIO ||--o{ ABONO : registra
    USUARIO ||--o{ MOVIMIENTO_INVENTARIO : registra
    CLIENTE ||--o{ VENTA : compra
    CLIENTE ||--o{ SOLICITUD_PRUEBA : pide
    PRODUCTO ||--o{ LOTE : tiene
    PRODUCTO ||--o{ MOVIMIENTO_INVENTARIO : afecta
    PRODUCTO ||--o{ VENTA_DETALLE : aparece_en
    PRODUCTO ||--o{ SOLICITUD_PRUEBA_PRODUCTO : se_pide
    VENTA ||--|{ VENTA_DETALLE : contiene
    VENTA ||--o{ ABONO : recibe
    VENTA ||--o{ PAGO_MERCADO_PAGO : se_paga_con
    SOLICITUD_PRUEBA ||--|{ SOLICITUD_PRUEBA_PRODUCTO : incluye
```

## Entidades

### usuario
Usuarios internos que inician sesión.

| Campo | Tipo | Reglas |
|---|---|---|
| id | BIGINT | PK |
| nombre | VARCHAR(100) | obligatorio |
| email | VARCHAR(150) | obligatorio, único |
| password_hash | VARCHAR(100) | BCrypt |
| rol | ENUM(`VENDEDOR`,`ADMIN`) | obligatorio |
| activo | BOOLEAN | por defecto `true`; los usuarios no se borran, se desactivan |

### cliente
| Campo | Tipo | Reglas |
|---|---|---|
| id | BIGINT | PK |
| nombre | VARCHAR(100) | obligatorio |
| telefono | VARCHAR(20) | obligatorio, **único**, se guarda normalizado (solo dígitos, 10 dígitos MX) |
| notas | VARCHAR(500) | opcional, uso interno |

### producto
| Campo | Tipo | Reglas |
|---|---|---|
| id | BIGINT | PK |
| nombre | VARCHAR(150) | obligatorio |
| marca | VARCHAR(100) | obligatorio |
| tipo | ENUM(`ORIGINAL`,`DECANT`) | obligatorio |
| presentacion_ml | INT | obligatorio, > 0 |
| precio | DECIMAL(10,2) | obligatorio, > 0 |
| stock | INT | ≥ 0; solo cambia mediante movimientos de inventario |
| stock_minimo | INT | ≥ 0; umbral para alerta de stock bajo |
| familia_olfativa | VARCHAR(50) | opcional; una opción del catálogo de familias (ADR-015) |
| ocasion | VARCHAR(100) | opcional; una o varias opciones del catálogo, separadas por coma ("Día, Noche") |
| temporada | VARCHAR(100) | opcional; una o varias opciones del catálogo, separadas por coma |
| descripcion | TEXT | opcional |
| imagen_url | VARCHAR(500) | opcional; siempre es la foto principal (la primera de `producto_imagen`), ADR-014 |
| producto_original_id | BIGINT | FK opcional a `producto`; solo para `DECANT` |
| activo | BOOLEAN | los productos no se borran, se desactivan |

**Catálogo de la ficha olfativa (ADR-015).** Fijo en código (`OpcionesFicha.java`), expuesto en
`GET /publico/productos/opciones-ficha`:

- Familia: Amaderada, Floral, Oriental, Cítrica, Fresca, Frutal, Gourmand, Aromática.
- Ocasión: Día, Noche, Oficina, Fiesta, Cita, Casual.
- Temporada: Primavera-verano, Otoño-invierno, Todo el año.

Las notas de salida/corazón/fondo y "similar a" se quitaron en la migración V3.

**Pendiente de decidir:** si los decants descuentan stock del original; dónde se guardan los archivos de las imágenes (hoy se guardan
solo sus URLs).

### producto_imagen
Galería de fotos de un producto, en orden (ADR-014).

| Campo | Tipo | Reglas |
|---|---|---|
| producto_id | BIGINT | FK a `producto` (se borra con el producto); PK junto con `orden` |
| orden | INT | posición desde 0; la 0 es la foto principal |
| url | VARCHAR(500) | obligatorio |

### lote
Entrada de mercancía.

| Campo | Tipo | Reglas |
|---|---|---|
| id | BIGINT | PK |
| producto_id | BIGINT | FK |
| cantidad | INT | > 0 |
| costo_unitario | DECIMAL(10,2) | ≥ 0 (dato interno, nunca se muestra al cliente) |
| fecha_ingreso | DATE | obligatorio |
| notas | VARCHAR(300) | opcional |

### movimiento_inventario
Bitácora de todo cambio de existencias. `producto.stock` = suma de movimientos.

| Campo | Tipo | Reglas |
|---|---|---|
| id | BIGINT | PK |
| producto_id | BIGINT | FK |
| tipo | ENUM(`ENTRADA`,`VENTA`,`MUESTRA`,`AJUSTE`,`CANCELACION_VENTA`) | obligatorio |
| cantidad | INT | positiva suma, negativa resta |
| lote_id | BIGINT | FK opcional (en `ENTRADA`) |
| venta_id | BIGINT | FK opcional (en `VENTA` / `CANCELACION_VENTA`) |
| motivo | VARCHAR(300) | obligatorio en `AJUSTE` y `MUESTRA` |
| usuario_id | BIGINT | FK opcional (nulo si lo generó una compra web) |
| creado_en | DATETIME | |

### venta
| Campo | Tipo | Reglas |
|---|---|---|
| id | BIGINT | PK |
| cliente_id | BIGINT | FK obligatorio |
| canal | ENUM(`WEB`,`PRESENCIAL`) | |
| tipo_pago | ENUM(`CONTADO`,`CREDITO`) | `WEB` siempre `CONTADO` |
| estado | ENUM(`PENDIENTE_PAGO`,`PAGADA`,`CANCELADA`) | ver [flujos](flujos.md) |
| total | DECIMAL(10,2) | suma de detalles |
| saldo | DECIMAL(10,2) | total − abonos vigentes; se recalcula en cada abono |
| motivo_cancelacion | VARCHAR(300) | obligatorio si `CANCELADA` |
| usuario_id | BIGINT | FK; quien la registró (nulo en `WEB`) |
| creado_en | DATETIME | |

### venta_detalle
| Campo | Tipo | Reglas |
|---|---|---|
| id | BIGINT | PK |
| venta_id | BIGINT | FK |
| producto_id | BIGINT | FK |
| cantidad | INT | > 0 |
| precio_unitario | DECIMAL(10,2) | copia del precio al momento de la venta |
| subtotal | DECIMAL(10,2) | cantidad × precio_unitario |

### abono
Cualquier pago aplicado a una venta (incluye el pago completo de contado y los pagos de Mercado Pago).

| Campo | Tipo | Reglas |
|---|---|---|
| id | BIGINT | PK |
| venta_id | BIGINT | FK |
| monto | DECIMAL(10,2) | > 0 y ≤ saldo de la venta |
| metodo | ENUM(`EFECTIVO`,`TRANSFERENCIA`,`MERCADO_PAGO`) | |
| referencia | VARCHAR(100) | opcional (folio de transferencia, id de pago MP) |
| cancelado | BOOLEAN | por defecto `false` |
| motivo_cancelacion | VARCHAR(300) | obligatorio si `cancelado` |
| usuario_id | BIGINT | FK; nulo si lo generó Mercado Pago |
| creado_en | DATETIME | |

### pago_mercado_pago
Rastro de la integración con Mercado Pago.

| Campo | Tipo | Reglas |
|---|---|---|
| id | BIGINT | PK |
| venta_id | BIGINT | FK |
| preference_id | VARCHAR(100) | id de la preferencia creada |
| payment_id | VARCHAR(100) | único cuando existe (evita procesar dos veces el mismo pago) |
| estado | VARCHAR(30) | estado reportado por MP (`approved`, `pending`, `rejected`...) |
| actualizado_en | DATETIME | |

### solicitud_prueba / solicitud_prueba_producto
"Quiero olerlo".

| Campo (solicitud_prueba) | Tipo | Reglas |
|---|---|---|
| id | BIGINT | PK |
| cliente_id | BIGINT | FK (se crea o reutiliza el cliente por teléfono) |
| estado | ENUM(`PENDIENTE`,`AGENDADA`,`ATENDIDA`,`CANCELADA`) | |
| fecha_visita | DATE | opcional |
| notas | VARCHAR(500) | opcional |
| creado_en | DATETIME | |

`solicitud_prueba_producto`: (`solicitud_prueba_id`, `producto_id`), clave compuesta.

## Reglas de integridad clave

- Registrar una venta, sus detalles y los movimientos de inventario ocurre en **una sola transacción**.
- El stock no puede quedar negativo (validación en servicio + verificación al guardar).
- `venta.saldo` y `venta.estado` se recalculan dentro de la misma transacción que crea o cancela un abono.
- No hay borrado físico de ventas, abonos, movimientos ni lotes; se cancelan con motivo.
