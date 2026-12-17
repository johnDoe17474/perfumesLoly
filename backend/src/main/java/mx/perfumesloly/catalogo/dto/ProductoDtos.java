package mx.perfumesloly.catalogo.dto;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.constraints.*;
import mx.perfumesloly.catalogo.Producto;
import mx.perfumesloly.catalogo.TipoProducto;

public final class ProductoDtos {

    /** Máximo de fotos por producto: suficiente para una galería y evita listas enormes. */
    public static final int MAX_IMAGENES = 10;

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
            /** Familia, ocasión y temporada se validan contra el catálogo fijo (OpcionesFicha, ADR-015). */
            @Size(max = 50) String familiaOlfativa,
            /** Una o varias ocasiones separadas por coma: "Día, Noche". */
            @Size(max = 100) String ocasion,
            /** Una o varias temporadas separadas por coma. */
            @Size(max = 100) String temporada,
            String descripcion,
            /** Solo por compatibilidad: si no llegan {@code imagenes}, esta URL se usa como única foto. */
            @Size(max = 500) String imagenUrl,
            /** Galería en orden (la primera es la principal). Si llega, reemplaza a {@code imagenUrl}. */
            @Size(max = ProductoDtos.MAX_IMAGENES) List<@NotBlank @Size(max = 500) String> imagenes,
            Long productoOriginalId) {}

    public record ActivoRequest(@NotNull Boolean activo) {}

    /**
     * Vista pública: sin stock exacto (solo "disponible") y sin costos.
     * Los campos de la ficha olfativa van "planos" (no anidados) para que el frontend los lea directo.
     */
    public record ProductoPublicoResponse(Long id, String nombre, String marca, TipoProducto tipo,
                                          int presentacionMl, BigDecimal precio, String familiaOlfativa,
                                          String ocasion, String temporada, String descripcion,
                                          String imagenUrl, List<String> imagenes, boolean disponible) {
        public static ProductoPublicoResponse de(Producto p) {
            return new ProductoPublicoResponse(p.getId(), p.getNombre(), p.getMarca(), p.getTipo(),
                    p.getPresentacionMl(), p.getPrecio(), p.getFamiliaOlfativa(), p.getOcasion(), p.getTemporada(),
                    p.getDescripcion(), p.getImagenUrl(), p.getImagenes(), p.isDisponible());
        }
    }

    /** Vista interna (VENDEDOR / ADMIN): la ficha más stock, mínimo, activo y el original (si es decant). */
    public record ProductoResponse(Long id, String nombre, String marca, TipoProducto tipo, int presentacionMl,
                                   BigDecimal precio, String familiaOlfativa, String ocasion,
                                   String temporada, String descripcion, String imagenUrl,
                                   List<String> imagenes, int stock,
                                   int stockMinimo, boolean activo, Long productoOriginalId) {
        public static ProductoResponse de(Producto p) {
            Long originalId = p.getProductoOriginal() == null ? null : p.getProductoOriginal().getId();
            return new ProductoResponse(p.getId(), p.getNombre(), p.getMarca(), p.getTipo(), p.getPresentacionMl(),
                    p.getPrecio(), p.getFamiliaOlfativa(), p.getOcasion(), p.getTemporada(), p.getDescripcion(),
                    p.getImagenUrl(), p.getImagenes(), p.getStock(), p.getStockMinimo(), p.isActivo(), originalId);
        }
    }
}
