# Roles y permisos

El control de acceso se hace **en el backend**. El frontend solo oculta lo que el rol no puede usar.

## Roles

| Rol | Quién | Inicia sesión |
|---|---|---|
| **CLIENTE** | Cualquier visitante. Se identifica con nombre y teléfono al comprar o pedir una prueba. | No |
| **VENDEDOR** | Persona que vende, cobra y atiende pruebas. | Sí |
| **ADMIN** | Dueños del negocio. Todo lo del VENDEDOR más inventario, precios, lotes y usuarios. | Sí |

Al iniciar, los dos dueños son **ADMIN**. CLIENTE no es un rol guardado en la tabla `usuario`: representa el acceso
público sin sesión.

## Matriz de permisos

| Acción | CLIENTE | VENDEDOR | ADMIN |
|---|:-:|:-:|:-:|
| Ver catálogo y fichas | ✅ | ✅ | ✅ |
| Hacer quiz | ✅ | ✅ | ✅ |
| Comprar en línea (Mercado Pago) | ✅ | — | — |
| Pedir "quiero olerlo" | ✅ | — | — |
| Ver stock exacto | ❌ | ✅ | ✅ |
| Ver costos de lote | ❌ | ❌ | ✅ |
| Registrar venta presencial (contado o crédito) | ❌ | ✅ | ✅ |
| Registrar abono | ❌ | ✅ | ✅ |
| Cancelar venta o abono | ❌ | ❌ | ✅ |
| Ver deudores y saldos | ❌ | ✅ | ✅ |
| Gestionar clientes | ❌ | ✅ | ✅ |
| Gestionar solicitudes de prueba | ❌ | ✅ | ✅ |
| Registrar muestra usada | ❌ | ✅ | ✅ |
| Crear/editar productos y precios | ❌ | ❌ | ✅ |
| Registrar lotes y ajustes de inventario | ❌ | ❌ | ✅ |
| Gestionar usuarios | ❌ | ❌ | ✅ |
| Ver alertas | ❌ | ✅ | ✅ |

Cualquier permiso nuevo se agrega primero a esta tabla y a [api.md](api.md).
