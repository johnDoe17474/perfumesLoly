# 1. Modelo de negocio y rentabilidad

## Lo que sabemos del negocio (Decidido)

- Una sola tienda, atendida por la mamá con ayuda de su hijo. Ambos administran.
- Productos: perfumes originales importados (frasco completo) y **decants** (perfume original
  pasado a un atomizador pequeño, p. ej. 5 o 10 ml).
- Se compra por **lotes** de alrededor de 70 piezas.
- Clientes: conocidos, en México, precios en pesos (MXN). La mamá entrega en persona; envíos después.
- Cobro: efectivo, transferencia y Mercado Pago. Hay **ventas a crédito con abonos**.
- Un solo precio por producto, sin descuentos.
- La barrera de venta es el olor: la clienta quiere oler antes de comprar.

## Cómo saber si un lote deja dinero

### 1. Costo real del lote ("costo puesto en casa")

No basta con el precio que se pagó por los perfumes. El costo real de un lote es:

```
Costo del lote = precio de compra (convertido a MXN al tipo de cambio pagado)
               + envío internacional y nacional
               + impuestos y gastos de importación (IVA de importación, arancel, agente aduanal, si aplica)
               + comisiones bancarias o de tarjeta al comprar
               + mermas (frascos rotos, perfumes que se usan como probador)
```

Costo unitario = costo del lote ÷ piezas vendibles del lote. Por eso el sistema guarda el
costo **por lote**: dos lotes del mismo perfume pueden costar distinto (tipo de cambio, envío).

### 2. Precio de venta

Fórmula sencilla para que el precio cubra todo:

```
Precio = (costo unitario + empaque) ÷ (1 − margen deseado − comisión de cobro)
```

y después sumar el IVA si el negocio lo cobra (ver [documento 2](02-formalizacion-fiscal.md)).

⚖️ **Ojo con el IVA.** Al formalizarse, los perfumes pagan IVA del 16 %. Si hoy el precio no
incluye IVA, al darse de alta el margen se reduce de golpe. Hay que decidir si los precios
publicados ya incluyen IVA (la ley de protección al consumidor pide mostrar el precio total).

### 3. Decants: cómo calcular su costo

Ejemplo **ilustrativo** (los números no son del negocio, solo muestran el cálculo):

| Concepto | Ejemplo |
|----------|---------|
| Frasco de 100 ml, costo puesto en casa | $2,000 |
| Merma al trasvasar (lo que se queda en el frasco o se derrama) | 5 ml |
| ml vendibles | 95 ml |
| Costo por ml | $2,000 ÷ 95 = $21.05 |
| Decant de 10 ml: perfume | $210.50 |
| Atomizador, etiqueta, bolsita | $25 |
| **Costo del decant de 10 ml** | **$235.50** |

Con eso se aplica la fórmula del precio. Los decants suelen tener mejor margen por ml que el
frasco completo, pero llevan más trabajo y requisitos de etiqueta
(ver [documento 3](03-regulacion-del-producto.md)).

**Regla para el sistema:** un frasco que se abre para decants deja de ser inventario de
"frasco completo" y pasa a ser inventario en ml. Así no se vende dos veces el mismo perfume.

### 4. Ventas a crédito

Vender a crédito tiene costo aunque no se cobre interés: el dinero tarda en regresar y algunas
deudas no se cobran. Recomendaciones:

- Fijar un **límite de crédito** por clienta y un **plazo máximo** (p. ej. 4 a 8 semanas).
- No dar crédito nuevo a quien tiene saldo vencido.
- Revisar cada mes cuánto dinero está "en la calle" contra el dinero en caja.
- Ver [documento 5](05-clientes-privacidad-y-consumidor.md) sobre cobrar intereses.

### 5. Números que el sistema debe mostrar cada mes

- Ventas cobradas vs. ventas a crédito.
- Utilidad bruta por lote (ventas del lote − costo del lote).
- Rotación: cuántos días tarda en venderse un lote.
- Cuentas por cobrar y antigüedad (al corriente, 1–30 días vencido, más de 30).
- Productos que más y menos se venden (para el siguiente lote).

## Cómo crecer sin perder el control

1. **Probadores y decants como muestra.** Ya que el olor es la barrera, un decant barato
   funciona como muestra pagada: la clienta prueba y luego compra el frasco.
2. **Recompra.** Registrar qué compró cada clienta permite avisarle cuando probablemente se le
   está acabando.
3. **Reinvertir con reglas.** Separar del dinero de cada lote: costo del siguiente lote,
   impuestos, y lo que es ganancia. No mezclar con el gasto de la casa.
4. **Cuenta bancaria separada** para el negocio desde el primer día.

## Fuentes

- Los cálculos de este documento son fórmulas estándar de costeo; no dependen de una ley.
- IVA del 16 % a la venta de bienes: Ley del IVA, art. 1.
