package mx.perfumesloly.pagos;

/**
 * Mercado Pago no está configurado (falta MP_ACCESS_TOKEN) o su API no respondió bien.
 * Se responde con HTTP 503 y código PAGO_NO_DISPONIBLE.
 */
public class PasarelaNoDisponibleException extends RuntimeException {

    public PasarelaNoDisponibleException(String mensaje) {
        super(mensaje);
    }

    public PasarelaNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
