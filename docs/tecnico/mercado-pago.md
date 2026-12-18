# Mercado Pago: cómo funciona y cómo probarlo en local

Integración de **Checkout Pro** (ADR-003, ADR-016). El flujo de negocio está en [flujos §1](flujos.md#1-compra-en-línea-cliente)
y los endpoints en [api.md](api.md).

## Cómo funciona (en una imagen)

```
Tienda (Angular)          Backend (Spring Boot)                    Mercado Pago
  /carrito  ── POST /publico/checkout ──► crea venta WEB PENDIENTE_PAGO
                                          crea preferencia ───────────► devuelve initPoint
  redirige a initPoint ─────────────────────────────────────────────► el cliente paga
                                          ◄── webhook (aviso firmado) ─ "hubo un pago"
                                          consulta el pago en la API ──► "approved"
                                          abono MERCADO_PAGO, venta PAGADA, baja el stock
  /pedido/{id}?payment_id=… ◄──────────────────────────────────────── regresa al cliente
  GET /publico/pedidos/{id}/estado?pagoId=…  (también verifica el pago con la API)
```

Código: `backend/.../pagos/` (`CheckoutService` tiene las reglas; `PasarelaMercadoPago` es lo único que usa el SDK)
y `frontend/.../tienda/carrito.ts` y `pedido.ts`.

## Variables de entorno

| Variable | Obligatoria | Para qué |
|---|---|---|
| `MP_ACCESS_TOKEN` | Sí, para cobrar | Access Token de la aplicación. Sin ella el checkout responde 503 `PAGO_NO_DISPONIBLE` y lo demás funciona. |
| `MP_WEBHOOK_SECRET` | Recomendada (obligatoria en producción) | Clave secreta de webhooks; con ella se rechaza (401) cualquier aviso sin firma válida. |
| `FRONTEND_URL` | No (local: `http://localhost:4200`) | A dónde regresa el cliente: `{FRONTEND_URL}/pedido/{id}`. Con `https` se activa el regreso automático. |
| `MP_URL_NOTIFICACIONES` | No | URL pública del webhook: `https://<tu-dominio>/api/v1/publico/webhooks/mercado-pago`. |

**Nunca** pongas estos valores en el código ni en `application*.yml`: el repositorio es público.

## Probar en local (paso a paso)

1. **Credenciales de prueba.** En [Tus integraciones](https://www.mercadopago.com.mx/developers/panel/app) crea (o abre)
   tu aplicación de tipo Checkout Pro. En *Cuentas de prueba* verás un **vendedor** de prueba (se crea solo) y puedes
   crear un **comprador** de prueba (país México). Copia el **Access Token de prueba** de la aplicación.
2. **Arranca el backend con el token** (sin subirlo a git):
   ```bash
   cd backend
   export MP_ACCESS_TOKEN='APP_USR-...'      # o TEST-..., el que te muestre el panel de prueba
   ./mvnw spring-boot:run
   ```
   En Spring Tool Suite: *Run Configurations → Environment* y agrega `MP_ACCESS_TOKEN`.
3. **Frontend contra el backend real:** en `frontend/src/environments/environment.development.ts` pon
   `usarMock: false` (no subas ese cambio) y corre `npm start`.
4. **Compra de prueba:** abre `http://localhost:4200` en una **ventana de incógnito**, agrega un perfume con stock,
   ve al carrito, escribe nombre y teléfono y pulsa *Pagar con Mercado Pago*. Inicia sesión con el **comprador de
   prueba** y paga con una tarjeta de prueba:

   | Tarjeta | Número | CVV | Vence |
   |---|---|---|---|
   | Mastercard crédito | 5474 9254 3267 0366 | 123 | 11/30 |
   | Visa crédito | 4075 5957 1648 3764 | 123 | 11/30 |

   El **nombre del titular** decide el resultado: `APRO` aprobado, `CONT` pendiente, `OTHE` rechazado.
   (Valores de la [documentación oficial](https://www.mercadopago.com.mx/developers/es/docs/checkout-pro/integration-test/test-purchases); si cambian, manda la documentación.)
5. **Regresar a la tienda:** en local Mercado Pago no regresa solo (necesita https); pulsa **"Volver al sitio"**.
   La página `/pedido/{id}` verifica el pago con la API y muestra "¡Gracias por tu compra!". En el panel la venta
   aparece `PAGADA`, con un abono `MERCADO_PAGO`, y el stock bajó.

Sin túnel no hay webhook en local, y no hace falta: el paso 5 confirma el pago. Si quieres probar el webhook,
expón el backend con un túnel (por ejemplo `ngrok http 8080`), pon `MP_URL_NOTIFICACIONES=https://<tu-túnel>/api/v1/publico/webhooks/mercado-pago`,
configura esa misma URL en *Tus integraciones → Webhooks* (evento *Pagos*) y copia la clave secreta a `MP_WEBHOOK_SECRET`.

## Qué revisar si algo falla

- **503 `PAGO_NO_DISPONIBLE` al pagar:** falta `MP_ACCESS_TOKEN` o Mercado Pago rechazó la preferencia. El log del
  backend dice el motivo.
- **El pedido sigue "Aún no recibimos tu pago":** el cliente cerró la página sin volver al sitio y no hay webhook.
  El pago queda en Mercado Pago; al configurar el webhook llega solo.
- **Pago aprobado pero el pedido no se marcó pagado:** el log dice por qué (monto distinto al total, pedido cancelado…).
  Se revisa a mano y, si aplica, se reembolsa desde Mercado Pago.
- **Alerta "PEDIDO_SIN_STOCK":** dos personas pagaron la última pieza. Se resuelve con el cliente (esperar el siguiente
  lote o reembolsar: cancelar el abono, la venta y devolver el dinero en Mercado Pago).
