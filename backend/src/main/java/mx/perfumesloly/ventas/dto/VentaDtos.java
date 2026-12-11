package mx.perfumesloly.ventas.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import mx.perfumesloly.ventas.*;

public final class VentaDtos {

    private VentaDtos() {
    }

    public record ItemRequest(@NotNull Long productoId, @NotNull @Positive Integer cantidad) {}

    /**
     * Venta presencial.
     * - CONTADO: metodoPago obligatorio (EFECTIVO o TRANSFERENCIA); se registra un abono por el total.
     * - CREDITO: abonoInicial opcional; si viene, metodoPago también es obligatorio.
     */
    public record VentaRequest(
            @NotNull Long clienteId,
            @NotEmpty List<@Valid ItemRequest> items,
            @NotNull TipoPago tipoPago,
            MetodoPago metodoPago,
            @Size(max = 100) String referencia,
            @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal abonoInicial) {}

    public record AbonoRequest(
            @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal monto,
            @NotNull MetodoPago metodo,
            @Size(max = 100) String referencia) {}

    public record CancelacionRequest(@NotBlank @Size(max = 300) String motivo) {}

    public record DetalleResponse(Long productoId, String productoNombre, int cantidad,
                                  BigDecimal precioUnitario, BigDecimal subtotal) {}

    public record AbonoResponse(Long id, Long ventaId, BigDecimal monto, MetodoPago metodo, String referencia,
                                boolean cancelado, String motivoCancelacion, Long usuarioId, Instant creadoEn) {
        public static AbonoResponse de(Abono a) {
            return new AbonoResponse(a.getId(), a.getVenta().getId(), a.getMonto(), a.getMetodo(), a.getReferencia(),
                    a.isCancelado(), a.getMotivoCancelacion(), a.getUsuarioId(), a.getCreadoEn());
        }
    }

    public record VentaResponse(Long id, Long clienteId, String clienteNombre, String clienteTelefono, CanalVenta canal, TipoPago tipoPago,
                                EstadoVenta estado, BigDecimal total, BigDecimal saldo, String motivoCancelacion,
                                Long usuarioId, Instant creadoEn, List<DetalleResponse> detalles,
                                List<AbonoResponse> abonos) {
        public static VentaResponse de(Venta v) {
            var c = v.getCliente();
            return new VentaResponse(v.getId(), c.getId(), c.getNombre(), c.getTelefono(),
                    v.getCanal(), v.getTipoPago(), v.getEstado(), v.getTotal(), v.getSaldo(),
                    v.getMotivoCancelacion(), v.getUsuarioId(), v.getCreadoEn(),
                    v.getDetalles().stream().map(d -> new DetalleResponse(d.getProducto().getId(),
                            d.getProducto().getNombre(), d.getCantidad(), d.getPrecioUnitario(),
                            d.getSubtotal())).toList(),
                    v.getAbonos().stream().map(AbonoResponse::de).toList());
        }
    }
}
