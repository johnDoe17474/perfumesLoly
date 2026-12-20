package mx.perfumesloly.pagos;

import java.math.BigDecimal;
import java.util.List;

/**
 * Lo único que el sistema necesita de Mercado Pago, escrito con nuestras propias palabras.
 * Así el resto del código no depende del SDK, y las pruebas automáticas usan una pasarela falsa
 * sin salir a internet. La implementación real es {@link PasarelaMercadoPago}.
 */
public interface PasarelaPagos {

    /** Crea la preferencia de Checkout Pro (el "carrito" del lado de Mercado Pago). */
    Preferencia crearPreferencia(SolicitudPreferencia solicitud);

    /** Consulta un pago directamente en la API. Es la ÚNICA fuente confiable de su estado. */
    PagoConsultado consultarPago(String paymentId);

    /** Lo que se le manda a Mercado Pago para cobrar un pedido. */
    record SolicitudPreferencia(Long pedidoId, List<Articulo> articulos) {}

    record Articulo(String productoId, String titulo, int cantidad, BigDecimal precioUnitario) {}

    /** initPoint es la página de pago de Mercado Pago a la que se redirige al cliente. */
    record Preferencia(String id, String initPoint) {}

    /**
     * Pago tal como lo reporta la API.
     * estado: approved, pending, in_process, rejected, cancelled, refunded, charged_back...
     * referenciaExterna: el id de nuestra venta (lo mandamos como external_reference).
     */
    record PagoConsultado(String id, String estado, String referenciaExterna, BigDecimal monto, String moneda) {

        public boolean aprobado() {
            return "approved".equals(estado);
        }
    }
}
