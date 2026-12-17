package mx.perfumesloly.catalogo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.BatchSize;

import jakarta.persistence.*;
import mx.perfumesloly.comun.EntidadBase;
import mx.perfumesloly.comun.ReglaNegocioException;

/**
 * Producto con su ficha olfativa.
 * El stock NO se edita directamente: solo cambia con {@link #moverStock(int)}, que llama el módulo de inventario
 * al registrar un movimiento (ver docs/tecnico/decisiones.md, ADR-006).
 */
@Entity
@Table(name = "producto")
public class Producto extends EntidadBase {

    private String nombre;
    private String marca;

    @Enumerated(EnumType.STRING)
    private TipoProducto tipo;

    @Column(name = "presentacion_ml")
    private int presentacionMl;

    private BigDecimal precio;
    private int stock;

    @Column(name = "stock_minimo")
    private int stockMinimo;

    // Ficha olfativa
    @Column(name = "familia_olfativa")
    private String familiaOlfativa;
    @Column(name = "notas_salida")
    private String notasSalida;
    @Column(name = "notas_corazon")
    private String notasCorazon;
    @Column(name = "notas_fondo")
    private String notasFondo;
    @Column(name = "similar_a")
    private String similarA;
    private String ocasion;
    private String temporada;
    private String descripcion;
    /** Foto principal: siempre es la primera de {@link #imagenes} (se guarda aparte por compatibilidad, ADR-014). */
    @Column(name = "imagen_url")
    private String imagenUrl;

    /**
     * Galería de fotos en orden (tabla producto_imagen). @OrderColumn guarda la posición de cada URL.
     * @BatchSize carga las galerías de varios productos en una sola consulta al listar el catálogo (evita N+1).
     */
    @ElementCollection
    @CollectionTable(name = "producto_imagen", joinColumns = @JoinColumn(name = "producto_id"))
    @OrderColumn(name = "orden")
    @Column(name = "url")
    @BatchSize(size = 50)
    private List<String> imagenes = new ArrayList<>();

    /** Solo para DECANT: el perfume original del que sale. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "producto_original_id")
    private Producto productoOriginal;

    private boolean activo = true;

    /** Suma (positivo) o resta (negativo) existencias. Nunca permite stock negativo. */
    public void moverStock(int cantidad) {
        if (stock + cantidad < 0) {
            throw new ReglaNegocioException("STOCK_INSUFICIENTE",
                    "No hay suficientes piezas de '" + nombre + "' (disponibles: " + stock + ").");
        }
        stock += cantidad;
    }

    public boolean isDisponible() {
        return activo && stock > 0;
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public TipoProducto getTipo() { return tipo; }
    public void setTipo(TipoProducto tipo) { this.tipo = tipo; }
    public int getPresentacionMl() { return presentacionMl; }
    public void setPresentacionMl(int presentacionMl) { this.presentacionMl = presentacionMl; }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public int getStock() { return stock; }
    public int getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(int stockMinimo) { this.stockMinimo = stockMinimo; }
    public String getFamiliaOlfativa() { return familiaOlfativa; }
    public void setFamiliaOlfativa(String familiaOlfativa) { this.familiaOlfativa = familiaOlfativa; }
    public String getNotasSalida() { return notasSalida; }
    public void setNotasSalida(String notasSalida) { this.notasSalida = notasSalida; }
    public String getNotasCorazon() { return notasCorazon; }
    public void setNotasCorazon(String notasCorazon) { this.notasCorazon = notasCorazon; }
    public String getNotasFondo() { return notasFondo; }
    public void setNotasFondo(String notasFondo) { this.notasFondo = notasFondo; }
    public String getSimilarA() { return similarA; }
    public void setSimilarA(String similarA) { this.similarA = similarA; }
    public String getOcasion() { return ocasion; }
    public void setOcasion(String ocasion) { this.ocasion = ocasion; }
    public String getTemporada() { return temporada; }
    public void setTemporada(String temporada) { this.temporada = temporada; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getImagenUrl() { return imagenUrl; }
    public List<String> getImagenes() { return List.copyOf(imagenes); }

    /** Reemplaza la galería completa; la primera foto queda como principal. */
    public void cambiarImagenes(List<String> nuevas) {
        imagenes.clear();
        imagenes.addAll(nuevas);
        imagenUrl = nuevas.isEmpty() ? null : nuevas.get(0);
    }
    public Producto getProductoOriginal() { return productoOriginal; }
    public void setProductoOriginal(Producto productoOriginal) { this.productoOriginal = productoOriginal; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
