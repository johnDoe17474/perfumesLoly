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
| POST | `/publico/quiz/recomendaciones` | P | Respuestas del quiz → productos recomendados. (Preguntas pendientes de decidir.) |
| POST | `/publico/checkout` | P | Carrito + nombre + teléfono → crea venta `WEB` `PENDIENTE_PAGO` y preferencia de Mercado Pago; devuelve `initPoint` para redirigir. |
| GET | `/publico/pedidos/{id}/estado` | P | Estado del pago para la página de regreso (no expone datos personales). |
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
