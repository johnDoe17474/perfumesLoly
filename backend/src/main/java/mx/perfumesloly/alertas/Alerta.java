package mx.perfumesloly.alertas;

/**
 * Una alerta del panel. referenciaId es el productoId (STOCK_BAJO), el clienteId (DEUDOR_ATRASADO)
 * o el id de la venta (PEDIDO_SIN_STOCK).
 */
public record Alerta(TipoAlerta tipo, String mensaje, Long referenciaId) {

    public enum TipoAlerta {
        STOCK_BAJO,
        DEUDOR_ATRASADO,
        /** Pedido web pagado con Mercado Pago cuando ya no había piezas: hay que resolverlo a mano. */
        PEDIDO_SIN_STOCK
    }
}
