package mx.perfumesloly.inventario.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.validation.constraints.*;
import mx.perfumesloly.inventario.Lote;
import mx.perfumesloly.inventario.MovimientoInventario;
import mx.perfumesloly.inventario.TipoMovimiento;

public final class InventarioDtos {

    private InventarioDtos() {
    }

    public record LoteRequest(
            @NotNull Long productoId,
            @NotNull @Positive Integer cantidad,
            @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal costoUnitario,
            @NotNull LocalDate fechaIngreso,
            @Size(max = 300) String notas) {}

    /** Incluye el costo: solo lo ve ADMIN. */
    public record LoteResponse(Long id, Long productoId, String productoNombre, int cantidad,
                               BigDecimal costoUnitario, LocalDate fechaIngreso, String notas, Instant creadoEn) {
        public static LoteResponse de(Lote l) {
            return new LoteResponse(l.getId(), l.getProducto().getId(), l.getProducto().getNombre(),
                    l.getCantidad(), l.getCostoUnitario(), l.getFechaIngreso(), l.getNotas(), l.getCreadoEn());
        }
    }

    /** Ajuste (merma, rotura, conteo físico). cantidad positiva suma, negativa resta. */
    public record AjusteRequest(@NotNull Long productoId, @NotNull Integer cantidad,
                                @NotBlank @Size(max = 300) String motivo) {}

    /** Piezas usadas como muestra (se restan del stock). */
    public record MuestraRequest(@NotNull Long productoId, @NotNull @Positive Integer cantidad,
                                 @NotBlank @Size(max = 300) String motivo) {}

    public record MovimientoResponse(Long id, TipoMovimiento tipo, int cantidad, Long loteId, Long ventaId,
                                     String motivo, Long usuarioId, Instant creadoEn) {
        public static MovimientoResponse de(MovimientoInventario m) {
            Long loteId = m.getLote() == null ? null : m.getLote().getId();
            return new MovimientoResponse(m.getId(), m.getTipo(), m.getCantidad(), loteId, m.getVentaId(),
                    m.getMotivo(), m.getUsuarioId(), m.getCreadoEn());
        }
    }
}
