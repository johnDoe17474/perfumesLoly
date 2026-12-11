package mx.perfumesloly.catalogo.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;
import mx.perfumesloly.catalogo.Producto;
import mx.perfumesloly.catalogo.TipoProducto;

public final class ProductoDtos {

    private ProductoDtos() {
    }

    /** Crear o editar producto (ADMIN). El stock no se recibe aquí: cambia con lotes y ajustes. */
    public record ProductoRequest(
            @NotBlank @Size(max = 150) String nombre,
            @NotBlank @Size(max = 100) String marca,
            @NotNull TipoProducto tipo,
            @NotNull @Positive Integer presentacionMl,
            @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal precio,
            @PositiveOrZero Integer stockMinimo,
            @Size(max = 50) String familiaOlfativa,
            @Size(max = 300) String notasSalida,
            @Size(max = 300) String notasCorazon,
            @Size(max = 300) String notasFondo,
            @Size(max = 300) String similarA,
            @Size(max = 100) String ocasion,
            @Size(max = 100) String temporada,
            String descripcion,
            @Size(max = 500) String imagenUrl,
            Long productoOriginalId) {}

    public record ActivoRequest(@NotNull Boolean activo) {}

    /**
     * Vista pública: sin stock exacto (solo "disponible") y sin costos.
     * Los campos de la ficha olfativa van "planos" (no anidados) para que el frontend los lea directo.
     */
    public record ProductoPublicoResponse(Long id, String nombre, String marca, TipoProducto tipo,
                                          int presentacionMl, BigDecimal precio, String familiaOlfativa,
                                          String notasSalida, String notasCorazon, String notasFondo,
                                          String similarA, String ocasion, String temporada, String descripcion,
                                          String imagenUrl, boolean disponible) {
        public static ProductoPublicoResponse de(Producto p) {
            return new ProductoPublicoResponse(p.getId(), p.getNombre(), p.getMarca(), p.getTipo(),
                    p.getPresentacionMl(), p.getPrecio(), p.getFamiliaOlfativa(), p.getNotasSalida(),
                    p.getNotasCorazon(), p.getNotasFondo(), p.getSimilarA(), p.getOcasion(), p.getTemporada(),
                    p.getDescripcion(), p.getImagenUrl(), p.isDisponible());
        }
    }

    /** Vista interna (VENDEDOR / ADMIN): la ficha más stock, mínimo, activo y el original (si es decant). */
    public record ProductoResponse(Long id, String nombre, String marca, TipoProducto tipo, int presentacionMl,
                                   BigDecimal precio, String familiaOlfativa, String notasSalida,
                                   String notasCorazon, String notasFondo, String similarA, String ocasion,
                                   String temporada, String descripcion, String imagenUrl, int stock,
                                   int stockMinimo, boolean activo, Long productoOriginalId) {
        public static ProductoResponse de(Producto p) {
            Long originalId = p.getProductoOriginal() == null ? null : p.getProductoOriginal().getId();
            return new ProductoResponse(p.getId(), p.getNombre(), p.getMarca(), p.getTipo(), p.getPresentacionMl(),
                    p.getPrecio(), p.getFamiliaOlfativa(), p.getNotasSalida(), p.getNotasCorazon(),
                    p.getNotasFondo(), p.getSimilarA(), p.getOcasion(), p.getTemporada(), p.getDescripcion(),
                    p.getImagenUrl(), p.getStock(), p.getStockMinimo(), p.isActivo(), originalId);
        }
    }
}
