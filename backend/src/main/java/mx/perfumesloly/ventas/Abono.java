package mx.perfumesloly.ventas;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

/** Cualquier pago aplicado a una venta. Nunca se borra: se cancela con motivo. */
@Entity
@Table(name = "abono")
public class Abono {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id")
    private Venta venta;

    private BigDecimal monto;

    @Enumerated(EnumType.STRING)
    private MetodoPago metodo;

    private String referencia;
    private boolean cancelado;

    @Column(name = "motivo_cancelacion")
    private String motivoCancelacion;

    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn = Instant.now();

    protected Abono() {
    }

    Abono(Venta venta, BigDecimal monto, MetodoPago metodo, String referencia, Long usuarioId) {
        this.venta = venta;
        this.monto = monto;
        this.metodo = metodo;
        this.referencia = referencia;
        this.usuarioId = usuarioId;
    }

    void cancelar(String motivo) {
        this.cancelado = true;
        this.motivoCancelacion = motivo;
    }

    public boolean isVigente() {
        return !cancelado;
    }

    public Long getId() { return id; }
    public Venta getVenta() { return venta; }
    public BigDecimal getMonto() { return monto; }
    public MetodoPago getMetodo() { return metodo; }
    public String getReferencia() { return referencia; }
    public boolean isCancelado() { return cancelado; }
    public String getMotivoCancelacion() { return motivoCancelacion; }
    public Long getUsuarioId() { return usuarioId; }
    public Instant getCreadoEn() { return creadoEn; }
}
