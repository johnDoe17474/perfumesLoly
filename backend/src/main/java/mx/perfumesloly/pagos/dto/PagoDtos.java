package mx.perfumesloly.pagos.dto;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import mx.perfumesloly.ventas.EstadoVenta;
import mx.perfumesloly.ventas.dto.VentaDtos.ItemRequest;

public final class PagoDtos {

    private PagoDtos() {
    }

    /** Lo que manda la tienda al pulsar "Pagar con Mercado Pago". Los precios NO vienen del navegador. */
    public record CheckoutRequest(
            @NotBlank @Size(max = 100) String nombre,
            @NotBlank @Size(max = 20) String telefono,
            @NotEmpty @Size(max = 50) List<@Valid ItemRequest> items) {}

    /** pedidoId = id de la venta WEB; initPoint = página de pago de Mercado Pago. */
    public record CheckoutResponse(Long pedidoId, String initPoint) {}

    /**
     * Para la página de regreso. No incluye nombre ni teléfono (es público).
     * estadoPago: último estado que reportó Mercado Pago (approved, pending, rejected...), o null si aún no hay.
     */
    public record EstadoPedidoResponse(Long pedidoId, EstadoVenta estado, BigDecimal total, String estadoPago) {}
}
