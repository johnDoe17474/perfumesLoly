# Reglas de negocio

Fuente: entrevista con los dueños (2026-12-11). Todo lo que no aparece aquí **no está decidido**.

## 1. El negocio

- Una sola tienda: **Perfumes Loly**, negocio familiar.
- Vende **perfumes originales importados** y **decants** (porciones de un perfume original en frascos pequeños).
- Opera en **México**; todos los montos son en **pesos mexicanos (MXN)**.
- Los clientes hoy son **conocidos**; la vendedora principal entrega **en persona**.
- El envío a domicilio **no** está en la primera versión (se agregará después).
- Aún no hay marca ni logotipo definidos.

## 2. Clientes

- Un cliente se registra con **nombre y teléfono**. No tiene cuenta ni contraseña (por ahora).
- El teléfono identifica al cliente: no puede haber dos clientes con el mismo teléfono.
- Se guarda el **historial de compras** de cada cliente para poder ofrecer recompra.
- Los datos de clientes son personales: solo los ven usuarios internos (VENDEDOR y ADMIN).

## 3. Productos y fichas olfativas

El principal obstáculo de venta es que **el cliente no puede oler el perfume**. Por eso cada producto tiene una
**ficha olfativa**:

- Familia olfativa (ej. floral, amaderada, oriental, cítrica...).
- Ocasión (día, noche, oficina, fiesta...) y temporada (primavera-verano, otoño-invierno...).
- Descripción breve y fotos.

Familia, ocasión y temporada se **eligen de un catálogo** en vez de escribirse, para que capturar sea rápido y los
filtros de la tienda queden limpios. Las notas (salida, corazón, fondo) y "similar a" se quitaron porque el dueño
no les ve utilidad (ADR-015).

Un producto puede ser:
- **ORIGINAL**: frasco completo, con su presentación en ml.
- **DECANT**: porción de un original, con su presentación en ml. Los decants baratos sirven también como **muestra**.

### Precios
- **Precio único** por producto. **No hay descuentos** ni precios por cliente.
- Solo ADMIN puede cambiar precios. El precio de una venta se guarda en la venta (un cambio de precio posterior no
  modifica ventas pasadas).

## 4. Ventas y cobro

Formas de venta:
1. **En línea (web/PWA)**: el cliente arma un carrito y paga con **Mercado Pago (Checkout Pro)**.
2. **Presencial**: la vendedora registra la venta en la app, **de contado o a crédito**.

Medios de pago aceptados:
- **Efectivo** (registro manual).
- **Transferencia bancaria** (registro manual; es el medio más usado).
- **Mercado Pago** (automático, confirmado por el sistema).

Una venta solo se considera pagada por Mercado Pago cuando el sistema **verifica el pago directamente con la API de
Mercado Pago**; nunca solo porque el navegador regresó a la página de éxito.

## 5. Crédito y abonos

La cuenta por cobrar es una función **central** del sistema.

- Una venta a crédito queda con **saldo pendiente**.
- El cliente paga con **abonos** (pagos parciales) en efectivo o transferencia; la vendedora los registra a mano.
- Un abono no puede ser mayor que el saldo pendiente de la venta.
- Saldo de la venta = total − suma de abonos. Cuando llega a 0, la venta queda **PAGADA**.
- Se puede consultar el **saldo total por cliente** y la lista de quién debe y cuánto.
- Los abonos no se borran: si hay un error se registra una **cancelación** del abono con motivo (para tener rastro).

**Pendiente de decidir:**
- ¿Cuántos días sin pagar convierten a un deudor en "atrasado"? (Propuesta: 30 días desde la venta o el último
  abono, configurable.)
- ¿Se acuerda una fecha de pago por venta?
- ¿Hay límite de crédito por cliente?

## 6. Inventario

- La mercancía llega en **lotes** (aprox. 70 piezas por lote). Cada entrada se registra como lote con su cantidad y
  costo unitario.
- Cada cambio de existencias queda registrado como **movimiento** (entrada, venta, muestra, ajuste) con quién lo hizo
  y cuándo. El stock nunca se edita "a mano" sin un movimiento.
- No se puede vender más de lo que hay en existencia.
- Los ajustes (merma, rotura, conteo físico) requieren motivo y los hace solo ADMIN.

**Pendiente de decidir:**
- Umbral de stock bajo por defecto (propuesta: configurable por producto, valor inicial 5).
- Si al hacer decants se descuenta automáticamente del frasco original, y cómo.
- Si se guarda el proveedor de cada lote.

## 7. Alertas

- **Stock bajo**: cuando un producto queda en su mínimo o por debajo.
- **Deudores atrasados**: clientes con saldo pendiente y sin abonos dentro del plazo (ver §5).
- **Pedido en línea sin stock**: un cliente pagó con Mercado Pago, pero cuando se confirmó el pago ya no había
  piezas (por ejemplo, dos personas pagaron la última). Se resuelve hablando con el cliente.
- **Recompra** (posterior): clientes que compraron hace tiempo y podrían volver a comprar.

**Pendiente de decidir:** canal de aviso (solo dentro de la app, correo, WhatsApp, notificación push).

## 8. "Quiero olerlo" y quiz

- **Quiz de 3 preguntas** que recomienda perfumes según la ficha olfativa. Las preguntas exactas están
  **pendientes de decidir**.
- Botón **"Quiero olerlo"**: el cliente deja nombre, teléfono y los perfumes que quiere probar. Se crea una
  **solicitud de prueba** que la vendedora usa para planear sus visitas.
- En la visita, el cliente puede comprar (contado o crédito); la venta se registra de forma presencial.

## 9. Usuarios internos

- Los dueños (dos personas) empiezan como **ADMIN**.
- Puede haber usuarios **VENDEDOR** en el futuro. Ver [roles y permisos](../tecnico/roles-y-permisos.md).

## 10. Glosario

| Término | Significado |
|---|---|
| Original | Frasco completo del perfume, tal como lo vende la marca. |
| Decant | Porción de un perfume original trasvasada a un frasco pequeño. |
| Lote | Grupo de piezas que entra al inventario en una misma compra. |
| Abono | Pago parcial de una venta a crédito. |
| Saldo | Lo que falta por pagar de una venta (o la suma de un cliente). |
| Ficha olfativa | Descripción de cómo huele un perfume (familia, ocasión, temporada, descripción). |
| Solicitud de prueba | Petición de un cliente para oler uno o varios perfumes en persona. |
