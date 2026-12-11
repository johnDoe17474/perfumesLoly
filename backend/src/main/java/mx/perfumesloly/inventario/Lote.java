package mx.perfumesloly.inventario;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.*;
import mx.perfumesloly.catalogo.Producto;

/** Entrada de mercancía. Nunca se borra. */
@Entity
@Table(name = "lote")
public class Lote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    private int cantidad;

    @Column(name = "costo_unitario")
    private BigDecimal costoUnitario;

    @Column(name = "fecha_ingreso")
    private LocalDate fechaIngreso;

    private String notas;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn = Instant.now();

    protected Lote() {
    }

    public Lote(Producto producto, int cantidad, BigDecimal costoUnitario, LocalDate fechaIngreso, String notas) {
        this.producto = producto;
        this.cantidad = cantidad;
        this.costoUnitario = costoUnitario;
        this.fechaIngreso = fechaIngreso;
        this.notas = notas;
    }

    public Long getId() { return id; }
    public Producto getProducto() { return producto; }
    public int getCantidad() { return cantidad; }
    public BigDecimal getCostoUnitario() { return costoUnitario; }
    public LocalDate getFechaIngreso() { return fechaIngreso; }
    public String getNotas() { return notas; }
    public Instant getCreadoEn() { return creadoEn; }
}
