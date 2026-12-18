# Flujos principales

Cada flujo describe el camino feliz y los casos de error importantes. Los estados y campos vienen del
[modelo de datos](modelo-de-datos.md).

## 1. Compra en línea (cliente)

1. El cliente navega el catálogo, revisa fichas olfativas o hace el quiz.
2. Agrega productos al carrito (guardado en el navegador).
3. En checkout escribe **nombre y teléfono**.
4. El backend (`POST /publico/checkout`), en una transacción:
   - Busca el cliente por teléfono o lo crea.
   - Valida que haya stock de cada producto.
   - Crea la venta `WEB`, `CONTADO`, `PENDIENTE_PAGO`, con precios actuales.
   - Crea la preferencia en Mercado Pago (con `external_reference` = id de la venta) y la guarda en
     `pago_mercado_pago`.
5. El frontend redirige al `initPoint` de Mercado Pago.
6. Mercado Pago envía el webhook. El backend valida la firma (`x-signature`), **consulta el pago en la API** y:
   - `approved` → registra abono `MERCADO_PAGO` por el total, venta `PAGADA`, descuenta stock (movimiento `VENTA`).
   - Cualquier otro estado (`pending`, `in_process`, `rejected`...) → solo se guarda en `pago_mercado_pago`; la
     venta sigue `PENDIENTE_PAGO` porque el cliente puede reintentar el pago.
   - Si el `payment_id` ya fue procesado, no hace nada (idempotencia). La venta se bloquea mientras se procesa, así
     dos avisos simultáneos del mismo pago no lo aplican dos veces.
   - Un pago `approved` solo se aplica si su `external_reference` es el id del pedido, el pedido es `WEB` en
     `PENDIENTE_PAGO` y el monto es exactamente el saldo en `MXN`. Si no, se guarda el rastro y se registra en el log
     para revisión manual (posible reembolso).
7. La página de regreso consulta `GET /publico/pedidos/{id}/estado?pagoId={payment_id}` y muestra el resultado. Con
   `pagoId` el backend hace la misma verificación del paso 6 (sirve cuando el webhook aún no llega o, en local, no
   existe). El `status` que trae la URL nunca se usa para decidir nada.
8. La vendedora ve el pedido pagado en el panel y coordina la entrega en persona.

**Momento de descontar stock:** al confirmar el pago (paso 6). En el checkout solo se valida que haya stock. Si al
confirmarse ya no hay stock, la venta queda `PAGADA`, ese producto no se descuenta y aparece la alerta
`PEDIDO_SIN_STOCK` para resolverla manualmente. Al cancelar una venta solo se devuelve el stock que se descontó.

**Pendiente de decidir:** si se permite "pagar en persona" en pedidos web; cuánto tiempo vive una venta
`PENDIENTE_PAGO` antes de cancelarse sola.

## 2. Venta presencial de contado

1. La vendedora busca o crea al cliente (nombre + teléfono).
2. Agrega productos y cantidades; elige `CONTADO` y método (`EFECTIVO` o `TRANSFERENCIA`).
3. El backend, en una transacción: valida stock, crea venta `PRESENCIAL`, detalles, movimientos `VENTA`, y un abono
   por el total. Venta `PAGADA`.

## 3. Venta presencial a crédito

1. Igual que el flujo 2, pero con `CREDITO`.
2. Puede registrar un abono inicial opcional.
3. Se descuenta stock al momento (el producto se entrega).
4. Venta `PENDIENTE_PAGO` con `saldo` = total − abono inicial.

## 4. Registrar un abono

1. La vendedora abre la venta (o el cliente en la lista de deudores) y registra monto, método y referencia.
2. El backend valida `0 < monto ≤ saldo`, crea el abono y recalcula saldo. Si el saldo llega a 0, venta `PAGADA`.
3. Error `ABONO_MAYOR_A_SALDO` si se excede.

**Cancelar un abono (ADMIN):** se marca `cancelado` con motivo; el saldo se recalcula y, si era `PAGADA`,
vuelve a `PENDIENTE_PAGO`.

## 5. Cancelar una venta (ADMIN)

Solo si no tiene abonos vigentes. Pasa a `CANCELADA` y se devuelve el stock con un movimiento
`CANCELACION_VENTA`. Requiere motivo.

## 6. Entrada de lote (ADMIN)

1. Selecciona producto, cantidad, costo unitario y fecha.
2. El backend crea el `lote`, un movimiento `ENTRADA` y suma al stock.

## 7. "Quiero olerlo"

1. El cliente elige uno o varios perfumes y pulsa "Quiero olerlo"; escribe nombre, teléfono y notas.
2. Se crea (o reutiliza) el cliente y una `solicitud_prueba` `PENDIENTE`.
3. La vendedora ve la lista, agrupa por cliente o zona, y la pasa a `AGENDADA` con fecha de visita.
4. Tras la visita la marca `ATENDIDA`. Si hubo venta, se registra con el flujo 2 o 3.
5. Si usó un decant como muestra, registra un movimiento `MUESTRA`.

## 8. Alertas

`GET /alertas` calcula al momento:
- **Stock bajo:** productos activos con `stock ≤ stock_minimo`.
- **Deudores atrasados:** clientes con saldo > 0 cuyo último abono (o venta) supera el plazo
  (**pendiente de decidir**, propuesta 30 días).

El panel muestra un contador de alertas en la pantalla principal. El envío por otros canales está pendiente de decidir.

## 9. Inicio de sesión

1. Usuario interno envía correo y contraseña.
2. El backend valida con BCrypt y que esté `activo`; devuelve JWT con id y rol.
3. El frontend guarda el token y lo envía en cada petición; al recibir 401 regresa al login.
