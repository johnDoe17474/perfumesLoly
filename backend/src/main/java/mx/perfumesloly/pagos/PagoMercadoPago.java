package mx.perfumesloly.pagos;

import java.time.Instant;

import jakarta.persistence.*;
import mx.perfumesloly.ventas.Venta;

/**
 * Rastro de la integración (tabla pago_mercado_pago): qué preferencia se creó para cada venta y qué pagos
 * llegaron con qué estado. Se crea una fila al iniciar el pago (solo con preference_id) y se completa
 * cuando Mercado Pago avisa del pago. Si el cliente reintenta con otra tarjeta llega otro payment_id y se
 * agrega otra fila.
 */
@Entity
@Table(name = "pago_mercado_pago")
public class PagoMercadoPago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id")
    private Venta venta;

    @Column(name = "preference_id")
    private String preferenceId;

    /** Único en la base de datos: es lo que evita procesar dos veces el mismo pago. */
    @Column(name = "payment_id")
    private String paymentId;

    private String estado;

    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn = Instant.now();

    protected PagoMercadoPago() {
    }

    PagoMercadoPago(Venta venta, String preferenceId) {
        this.venta = venta;
        this.preferenceId = preferenceId;
    }

    /** Guarda el último estado que reportó la API para este pago. */
    void actualizar(String paymentId, String estado) {
        this.paymentId = paymentId;
        this.estado = estado;
        this.actualizadoEn = Instant.now();
    }

    boolean estaAprobado() {
        return "approved".equals(estado);
    }

    public Long getId() { return id; }
    public Venta getVenta() { return venta; }
    public String getPreferenceId() { return preferenceId; }
    public String getPaymentId() { return paymentId; }
    public String getEstado() { return estado; }
    public Instant getActualizadoEn() { return actualizadoEn; }
}
