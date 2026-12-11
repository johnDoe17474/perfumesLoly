package mx.perfumesloly.alertas;

/** Una alerta del panel. referenciaId es el productoId (STOCK_BAJO) o el clienteId (DEUDOR_ATRASADO). */
public record Alerta(TipoAlerta tipo, String mensaje, Long referenciaId) {

    public enum TipoAlerta {
        STOCK_BAJO,
        DEUDOR_ATRASADO
    }
}
