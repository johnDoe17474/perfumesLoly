# 4. Cobros y Mercado Pago

## Formas de cobro (Decidido)

Efectivo, transferencia bancaria y Mercado Pago (Checkout Pro en la tienda en línea).
Los cobros en efectivo y por transferencia se registran a mano en el sistema como **abonos**.

## Cuenta de negocio en Mercado Pago

- Abrir (o convertir) una **cuenta de negocio** a nombre de la titular fiscal (la mamá), no de
  otro familiar: el dinero que entra debe coincidir con quien declara.
- Registrar en la cuenta el **RFC** y los datos fiscales. Mercado Pago indica que tener el RFC
  actualizado evita las retenciones más altas.
- Para usar Checkout Pro desde nuestro sistema se crean **credenciales** (claves de prueba y de
  producción). Esas claves **nunca** se guardan en el repositorio: van en variables de entorno.

## Retenciones de impuestos por plataformas (2026)

Las plataformas digitales que intermedian ventas retienen ISR e IVA a los vendedores.
Para personas físicas que venden bienes en 2026, las fuentes especializadas reportan:

| | Con RFC registrado | Sin RFC |
|---|---|---|
| ISR retenido | 2.5 % | 20 % |
| IVA retenido | 50 % del IVA (8 de los 16 puntos) | 100 % del IVA |

En general la retención es un **pago provisional** que se acredita en la declaración.

⚖️ No está claro en las fuentes si Mercado Pago retiene cuando solo procesa el pago de **nuestra
propia tienda** (no es un marketplace como Mercado Libre). Confirmar con contador y revisar los
reportes de Mercado Pago del primer mes: si aparecen retenciones, el sistema debe registrarlas
para restarlas en la declaración.

## Comisiones

Mercado Pago cobra una comisión por cada venta, que depende de cuándo se quiere el dinero
disponible y del medio de pago (más IVA sobre la comisión). Antes de fijar precios, revisar la
tarifa vigente en la página oficial de Checkout Pro y meterla en la fórmula de precio del
[documento 1](01-modelo-de-negocio.md). Efectivo y transferencia no tienen esa comisión.

## Ventas a crédito y abonos

- Cada abono debe quedar registrado con fecha, monto, forma de pago y saldo restante.
  En RESICO el impuesto se paga sobre lo **cobrado**, así que el abono es el evento fiscal.
- Entregar a la clienta un comprobante de cada abono (puede ser digital desde el sistema).
- Facturación: con ventas a crédito se puede facturar al cobrar cada parte. ⚖️ El contador debe
  definir el método (pago en una exhibición o en parcialidades con complementos de pago).

## Fuentes

- Mercado Pago, "Cómo dar de alta tu RFC en tu cuenta negocio para evitar retenciones":
  https://www.mercadopago.com.mx/blog/dar-de-alta-rfc-cuenta-negocio
- Mercado Pago, "Requisitos para abrir una cuenta para negocios":
  https://www.mercadopago.com.mx/blog/requisitos-cuenta-empresa-mercado-pago
- Mercado Pago, Checkout Pro (tarifas): https://www.mercadopago.com.mx/landing/herramientas-para-vender/check-outs
- Praxium Consultores, "Retenciones de plataformas digitales 2026: tabla" (12 sep 2026):
  https://praxiumconsultores.com/blog/retenciones-de-plataformas-digitales-2026-tabla
- El Contribuyente, "En 2026 vender en plataformas digitales será más caro" (19 nov 2025):
  https://www.elcontribuyente.mx/2025/11/en-2026-vender-en-plataformas-digitales-sera-mas-caro-habra-nuevas-retenciones/
- Ley del ISR arts. 113-A a 113-C y Ley del IVA art. 18-J (régimen de plataformas digitales).

Nota: las páginas de Mercado Pago no se pudieron leer de forma automática al preparar esta guía;
revisar sus requisitos y tarifas directamente al abrir la cuenta.
