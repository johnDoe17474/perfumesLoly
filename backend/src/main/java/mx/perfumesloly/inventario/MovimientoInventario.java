package mx.perfumesloly.inventario;

import java.time.Instant;

import jakarta.persistence.*;
import mx.perfumesloly.catalogo.Producto;

/**
 * Bitácora de cada cambio de existencias: producto.stock = suma de sus movimientos.
 * venta_id y usuario_id se guardan como ids simples para no acoplar este módulo con ventas y usuarios.
 */
@Entity
@Table(name = "movimiento_inventario")
public class MovimientoInventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @Enumerated(EnumType.STRING)
    private TipoMovimiento tipo;

    /** Positiva suma, negativa resta. */
    private int cantidad;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lote_id")
    private Lote lote;

    @Column(name = "venta_id")
    private Long ventaId;

    private String motivo;

    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn = Instant.now();

    protected MovimientoInventario() {
    }

    public MovimientoInventario(Producto producto, TipoMovimiento tipo, int cantidad, Lote lote, Long ventaId,
                                String motivo, Long usuarioId) {
        this.producto = producto;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.lote = lote;
        this.ventaId = ventaId;
        this.motivo = motivo;
        this.usuarioId = usuarioId;
    }

    public Long getId() { return id; }
    public TipoMovimiento getTipo() { return tipo; }
    public int getCantidad() { return cantidad; }
    public Lote getLote() { return lote; }
    public Long getVentaId() { return ventaId; }
    public String getMotivo() { return motivo; }
    public Long getUsuarioId() { return usuarioId; }
    public Instant getCreadoEn() { return creadoEn; }
}
