package mx.perfumesloly.ventas;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;
import mx.perfumesloly.catalogo.Producto;
import mx.perfumesloly.clientes.Cliente;
import mx.perfumesloly.comun.ReglaNegocioException;

/**
 * Venta con sus detalles y abonos. Las reglas de saldo viven aquí para que no se puedan saltar:
 * saldo = total − abonos vigentes; si el saldo llega a 0 la venta queda PAGADA.
 */
@Entity
@Table(name = "venta")
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @Enumerated(EnumType.STRING)
    private CanalVenta canal;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_pago")
    private TipoPago tipoPago;

    @Enumerated(EnumType.STRING)
    private EstadoVenta estado = EstadoVenta.PENDIENTE_PAGO;

    private BigDecimal total = BigDecimal.ZERO;
    private BigDecimal saldo = BigDecimal.ZERO;

    @Column(name = "motivo_cancelacion")
    private String motivoCancelacion;

    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn = Instant.now();

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<VentaDetalle> detalles = new ArrayList<>();

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<Abono> abonos = new ArrayList<>();

    protected Venta() {
    }

    public Venta(Cliente cliente, CanalVenta canal, TipoPago tipoPago, Long usuarioId) {
        this.cliente = cliente;
        this.canal = canal;
        this.tipoPago = tipoPago;
        this.usuarioId = usuarioId;
    }

    void agregarDetalle(Producto producto, int cantidad) {
        VentaDetalle detalle = new VentaDetalle(this, producto, cantidad);
        detalles.add(detalle);
        total = total.add(detalle.getSubtotal());
        recalcularSaldo();
    }

    Abono registrarAbono(BigDecimal monto, MetodoPago metodo, String referencia, Long usuarioId) {
        if (estado == EstadoVenta.CANCELADA) {
            throw new ReglaNegocioException("VENTA_CANCELADA", "No se pueden registrar abonos a una venta cancelada.");
        }
        if (monto.compareTo(saldo) > 0) {
            throw new ReglaNegocioException("ABONO_MAYOR_A_SALDO",
                    "El abono (" + monto + ") es mayor que el saldo pendiente (" + saldo + ").");
        }
        Abono abono = new Abono(this, monto, metodo, referencia, usuarioId);
        abonos.add(abono);
        recalcularSaldo();
        return abono;
    }

    void cancelarAbono(Abono abono, String motivo) {
        if (abono.isCancelado()) {
            throw new ReglaNegocioException("ABONO_YA_CANCELADO", "El abono ya estaba cancelado.");
        }
        abono.cancelar(motivo);
        recalcularSaldo(); // si estaba PAGADA vuelve a PENDIENTE_PAGO
    }

    void cancelar(String motivo) {
        if (estado == EstadoVenta.CANCELADA) {
            throw new ReglaNegocioException("VENTA_YA_CANCELADA", "La venta ya estaba cancelada.");
        }
        if (abonos.stream().anyMatch(Abono::isVigente)) {
            throw new ReglaNegocioException("VENTA_CON_ABONOS",
                    "La venta tiene abonos vigentes; cancélalos primero.");
        }
        estado = EstadoVenta.CANCELADA;
        motivoCancelacion = motivo;
    }

    private void recalcularSaldo() {
        BigDecimal pagado = abonos.stream().filter(Abono::isVigente)
                .map(Abono::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
        saldo = total.subtract(pagado);
        if (estado != EstadoVenta.CANCELADA) {
            estado = saldo.signum() == 0 && total.signum() > 0 ? EstadoVenta.PAGADA : EstadoVenta.PENDIENTE_PAGO;
        }
    }

    public Long getId() { return id; }
    public Cliente getCliente() { return cliente; }
    public CanalVenta getCanal() { return canal; }
    public TipoPago getTipoPago() { return tipoPago; }
    public EstadoVenta getEstado() { return estado; }
    public BigDecimal getTotal() { return total; }
    public BigDecimal getSaldo() { return saldo; }
    public String getMotivoCancelacion() { return motivoCancelacion; }
    public Long getUsuarioId() { return usuarioId; }
    public Instant getCreadoEn() { return creadoEn; }
    public List<VentaDetalle> getDetalles() { return detalles; }
    public List<Abono> getAbonos() { return abonos; }
}
