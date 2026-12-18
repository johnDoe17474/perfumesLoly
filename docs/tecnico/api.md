# API REST `/api/v1`

Contrato de alto nivel. El detalle exacto (campos de cada DTO) se genera con OpenAPI desde el código y debe
coincidir con este documento. Si un endpoint cambia, se actualiza aquí en el mismo PR.

## Convenciones

- Base: `/api/v1`. JSON en `camelCase`. Fechas en ISO-8601 (UTC).
- Montos como **string decimal** (`"1250.00"`) para no perder precisión.
- Rutas públicas bajo `/api/v1/publico/**`; todo lo demás requiere JWT (`Authorization: Bearer <token>`).
- Listas paginadas: `?pagina=0&tamano=20&orden=campo,asc`. Respuesta:
  `{ "contenido": [...], "pagina": 0, "tamano": 20, "totalElementos": 57, "totalPaginas": 3 }`.

### Formato de errores

```json
{
  "codigo": "STOCK_INSUFICIENTE",
  "mensaje": "No hay suficientes piezas de 'Perfume X' (disponibles: 2).",
  "detalles": [{ "campo": "items[0].cantidad", "mensaje": "debe ser menor o igual a 2" }],
  "fecha": "2026-12-11T17:00:00Z"
}
```

| HTTP | Cuándo |
|---|---|
| 400 | Datos inválidos (`VALIDACION`) |
| 401 | Sin token o token inválido |
| 403 | El rol no tiene permiso |
| 404 | No existe el recurso |
| 409 | Regla de negocio violada (`STOCK_INSUFICIENTE`, `ABONO_MAYOR_A_SALDO`, `TELEFONO_DUPLICADO`...) |
| 503 | Mercado Pago sin configurar o sin responder (`PAGO_NO_DISPONIBLE`) |

## Estado de implementación (backend v0.1)

Implementado: autenticación, usuarios, catálogo público e interno, lotes, ajustes, muestras, movimientos, clientes,
ventas presenciales, abonos, cancelaciones, deudores, alertas, solicitudes de prueba y compra en línea con
Mercado Pago (checkout, estado del pedido y webhook; ver [mercado-pago.md](mercado-pago.md)).
**Aún no implementado:** `POST /publico/quiz/recomendaciones` (preguntas pendientes de decidir).

Listas **paginadas**: `/publico/productos`, `/productos`, `/productos/{id}/movimientos`, `/lotes`, `/clientes`,
`/clientes/{id}/compras`, `/ventas`. Las demás listas devuelven un arreglo JSON simple.

## Endpoints

Rol mínimo: **P** = público, **V** = VENDEDOR, **A** = ADMIN (ADMIN puede todo lo de VENDEDOR).

### Autenticación
| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| POST | `/auth/login` | P | Correo + contraseña → JWT y datos del usuario. |
| GET | `/auth/yo` | V | Usuario actual. |

### Tienda pública
| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/publico/productos` | P | Catálogo activo. Filtros: `tipo`, `familia`, `ocasion`, `temporada`, `texto`. No incluye costos ni stock exacto (solo `disponible: true/false`). |
| GET | `/publico/productos/{id}` | P | Ficha olfativa completa. |
| GET | `/publico/productos/opciones-ficha` | P | Catálogo de familia, ocasión y temporada → `{ familias, ocasiones, temporadas }` (ADR-015). |
| POST | `/publico/quiz/recomendaciones` | P | Respuestas del quiz → productos recomendados. (Preguntas pendientes de decidir.) |
| POST | `/publico/checkout` | P | Carrito + nombre + teléfono → crea venta `WEB` `PENDIENTE_PAGO` y preferencia de Mercado Pago; devuelve `initPoint` para redirigir. |
| GET | `/publico/pedidos/{id}/estado` | P | Estado del pago para la página de regreso (no expone datos personales). Con `?pagoId=` verifica ese pago con la API de Mercado Pago y lo aplica (ADR-016). |
| POST | `/publico/solicitudes-prueba` | P | "Quiero olerlo": nombre, teléfono, ids de productos, notas. |
| POST | `/publico/webhooks/mercado-pago` | P | Notificación de Mercado Pago. Valida firma y consulta el pago en la API. |

> El carrito vive en el navegador (almacenamiento local) hasta el checkout; no hay endpoint de carrito.

### Catálogo e inventario
| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/productos` | V | Lista interna con stock. |
| GET | `/productos/{id}` | V | Detalle interno. |
| POST | `/productos` | A | Crear producto. |
| PUT | `/productos/{id}` | A | Editar producto y precio. |
| PATCH | `/productos/{id}/activo` | A | Activar/desactivar. |
| GET | `/productos/{id}/movimientos` | V | Historial de inventario del producto. |
| POST | `/lotes` | A | Registrar entrada de lote (genera movimiento `ENTRADA`). |
| GET | `/lotes` | A | Lista de lotes. |
| POST | `/inventario/ajustes` | A | Ajuste con motivo (genera movimiento `AJUSTE`). |
| POST | `/inventario/muestras` | V | Registrar uso como muestra (movimiento `MUESTRA`). |

### Clientes
| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/clientes` | V | Búsqueda por nombre o teléfono. |
| POST | `/clientes` | V | Crear cliente. |
| PUT | `/clientes/{id}` | V | Editar. |
| GET | `/clientes/{id}` | V | Detalle con saldo total. |
| GET | `/clientes/{id}/compras` | V | Historial de compras. |

### Ventas y cobranza
| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| POST | `/ventas` | V | Venta presencial: cliente, items, `tipoPago`, y si es contado el método de pago. |
| GET | `/ventas` | V | Filtros: `estado`, `canal`, `clienteId`, rango de fechas. |
| GET | `/ventas/{id}` | V | Detalle con abonos. |
| POST | `/ventas/{id}/cancelar` | A | Cancela con motivo; devuelve stock. Solo si no tiene abonos vigentes. |
| POST | `/ventas/{id}/abonos` | V | Registrar abono (monto, método, referencia). |
| POST | `/abonos/{id}/cancelar` | A | Cancela un abono con motivo. |
| GET | `/cobranza/deudores` | V | Clientes con saldo > 0, total adeudado y fecha del último abono. |

### Solicitudes de prueba
| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/solicitudes-prueba` | V | Filtro por estado. |
| PATCH | `/solicitudes-prueba/{id}` | V | Cambiar estado, fecha de visita, notas. |

### Alertas
| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/alertas` | V | Stock bajo y deudores atrasados, calculados al momento. |

### Usuarios
| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/usuarios` | A | Lista. |
| POST | `/usuarios` | A | Crear usuario interno. |
| PUT | `/usuarios/{id}` | A | Editar nombre, rol, activo. |
| PUT | `/usuarios/yo/password` | V | Cambiar mi contraseña. |

## Campos de petición y respuesta

Montos (`$`) viajan como string decimal. `?` = opcional. Las respuestas pueden traer campos extra; el frontend
debe ignorar los que no use.

### Autenticación y usuarios
- `POST /auth/login` ← `{ email, password }` → `{ token, usuario }`. Error 401 `CREDENCIALES_INVALIDAS`.
- `Usuario` → `{ id, nombre, email, rol, activo }`.
- `POST /usuarios` ← `{ nombre, email, password (8–72), rol }`. `PUT /usuarios/{id}` ← `{ nombre, rol, activo }`.
- `PUT /usuarios/yo/password` ← `{ passwordActual, passwordNueva }` → 204.
- El JWT dura `JWT_DURACION_HORAS` (12 por defecto) y trae `sub` (id), `rol` y `nombre`. No hay *refresh token*.

### Productos
- `POST|PUT /productos` ← `{ nombre, marca, tipo, presentacionMl, precio$, stockMinimo? (por defecto 5),
  familiaOlfativa?, ocasion?, temporada?, descripcion?,
  imagenes? (lista de URLs en orden, máx. 10; la primera es la principal), imagenUrl? (compatibilidad: si no llega
  `imagenes`, se usa como única foto), productoOriginalId? (solo DECANT, debe apuntar a un ORIGINAL) }`.
  El stock no se envía. `familiaOlfativa` es una opción del catálogo; `ocasion` y `temporada` aceptan varias
  separadas por coma. Se aceptan sin importar mayúsculas y se guardan como en el catálogo y en su orden
  (`"noche, día"` → `"Día, Noche"`); un valor fuera del catálogo responde 400 `VALIDACION`.
- `PATCH /productos/{id}/activo` ← `{ activo }`.
- `ProductoPublico` → `{ id, nombre, marca, tipo, presentacionMl, precio$, familiaOlfativa, ocasion,
  temporada, descripcion, imagenUrl, imagenes, disponible }`.
  `imagenUrl` es la foto principal (= `imagenes[0]`, o `null` si no hay fotos).
- `Producto` (interno) → lo mismo sin `disponible`, más `{ stock, stockMinimo, activo, productoOriginalId }`.
- `GET /productos` filtros: `texto?`, `activo?`. Filtros públicos: `tipo`, `familia`, `ocasion`, `temporada`, `texto`
  (búsqueda parcial sin distinguir mayúsculas).

### Inventario
- `POST /lotes` ← `{ productoId, cantidad, costoUnitario$, fechaIngreso (AAAA-MM-DD), notas? }` →
  `{ id, productoId, productoNombre, cantidad, costoUnitario$, fechaIngreso, notas, creadoEn }`.
  `GET /lotes` filtro `productoId?`.
- `POST /inventario/ajustes` ← `{ productoId, cantidad (≠ 0; negativa resta), motivo }`.
- `POST /inventario/muestras` ← `{ productoId, cantidad (> 0), motivo }`.
- `Movimiento` → `{ id, tipo, cantidad, loteId, ventaId, motivo, usuarioId, creadoEn }`.

### Clientes
- `POST|PUT /clientes` ← `{ nombre, telefono, notas? }`. El teléfono se guarda solo con dígitos y debe tener 10
  (400 `VALIDACION` si no). Duplicado → 409 `TELEFONO_DUPLICADO`.
- `GET /clientes?texto=` busca por nombre o teléfono → `{ id, nombre, telefono, notas }`.
- `GET /clientes/{id}` → `{ id, nombre, telefono, notas, saldo$ }`.

### Ventas y cobranza
- `POST /ventas` ← `{ clienteId, tipoPago, items: [{ productoId, cantidad }], metodoPago?, referencia?,
  abonoInicial$? }`. `metodoPago` (`EFECTIVO` o `TRANSFERENCIA`) es obligatorio en `CONTADO` y cuando hay
  `abonoInicial` en `CREDITO`.
- `Venta` → `{ id, clienteId, clienteNombre, clienteTelefono, canal, tipoPago, estado, total$, saldo$,
  motivoCancelacion, usuarioId, creadoEn, detalles: [{ productoId, productoNombre, cantidad, precioUnitario$,
  subtotal$ }], abonos: [Abono] }`.
- `GET /ventas` filtros: `estado?`, `canal?`, `clienteId?`, `desde?`, `hasta?` (AAAA-MM-DD, inclusivas, hora de CDMX).
- `POST /ventas/{id}/abonos` ← `{ monto$, metodo (EFECTIVO|TRANSFERENCIA), referencia? }` → `Abono`.
- `Abono` → `{ id, ventaId, monto$, metodo, referencia, cancelado, motivoCancelacion, usuarioId, creadoEn }`.
- `POST /ventas/{id}/cancelar` y `POST /abonos/{id}/cancelar` ← `{ motivo }`. Errores 409: `VENTA_CON_ABONOS`,
  `VENTA_YA_CANCELADA`, `ABONO_YA_CANCELADO`, `VENTA_CANCELADA`.
- `GET /cobranza/deudores` → `[{ clienteId, nombre, telefono, totalAdeudado$, ventasPendientes, ultimoAbono?,
  diasSinPagar }]`, del que más debe al que menos. Solo cuentan ventas `PRESENCIAL` con saldo.

### Alertas
- `GET /alertas` → `[{ tipo: STOCK_BAJO | DEUDOR_ATRASADO | PEDIDO_SIN_STOCK, mensaje, referenciaId }]`
  (`referenciaId` = productoId, clienteId o id del pedido).

### Compra en línea (Mercado Pago)
- `POST /publico/checkout` ← `{ nombre, telefono, items: [{ productoId, cantidad }] }` (máx. 50 renglones; si un
  producto se repite se suman) → 201 `{ pedidoId, initPoint }`. Los precios los pone el backend. Errores:
  409 `STOCK_INSUFICIENTE` / `PRODUCTO_INACTIVO`, 503 `PAGO_NO_DISPONIBLE`.
- `GET /publico/pedidos/{id}/estado?pagoId=` → `{ pedidoId, estado, total$, estadoPago }`. `estadoPago` es el último
  estado reportado por Mercado Pago (`approved`, `pending`, `in_process`, `rejected`...) o `null`. Solo pedidos `WEB`.
- `POST /publico/webhooks/mercado-pago?data.id=&type=payment` con encabezados `x-signature` y `x-request-id`.
  Firma inválida → 401 (si `MP_WEBHOOK_SECRET` está definido). Avisos que no son de pagos → 200 sin hacer nada.
  Si Mercado Pago no responde a la consulta → 503 (Mercado Pago reintenta).

### Solicitudes de prueba
- `POST /publico/solicitudes-prueba` ← `{ nombre, telefono, productoIds: [..], notas? }` → `{ id, estado }`.
  Reutiliza al cliente si el teléfono ya existe (sin cambiar su nombre).
- `GET /solicitudes-prueba?estado=` → `[{ id, clienteId, clienteNombre, clienteTelefono, estado, fechaVisita, notas,
  creadoEn, productos: [{ id, nombre }] }]`.
- `PATCH /solicitudes-prueba/{id}` ← `{ estado?, fechaVisita?, notas? }` (lo que no se envía no cambia).
