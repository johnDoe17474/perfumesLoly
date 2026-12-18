package mx.perfumesloly.ventas;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    @Query("""
            select v from Venta v
            where (:estado is null or v.estado = :estado)
              and (:canal is null or v.canal = :canal)
              and (:clienteId is null or v.cliente.id = :clienteId)
              and (:desde is null or v.creadoEn >= :desde)
              and (:hasta is null or v.creadoEn < :hasta)
            """)
    Page<Venta> buscar(@Param("estado") EstadoVenta estado, @Param("canal") CanalVenta canal,
                       @Param("clienteId") Long clienteId, @Param("desde") Instant desde,
                       @Param("hasta") Instant hasta, Pageable pagina);

    /**
     * Ventas presenciales con saldo pendiente (las cuentas por cobrar).
     * Las ventas WEB pendientes no cuentan: son pagos en línea no concluidos, no créditos.
     */
    @Query("""
            select v from Venta v join fetch v.cliente
            where v.canal = mx.perfumesloly.ventas.CanalVenta.PRESENCIAL
              and v.estado = mx.perfumesloly.ventas.EstadoVenta.PENDIENTE_PAGO
              and v.saldo > 0
            """)
    List<Venta> conSaldoPendiente();

    @Query("""
            select coalesce(sum(v.saldo), 0) from Venta v
            where v.cliente.id = :clienteId
              and v.canal = mx.perfumesloly.ventas.CanalVenta.PRESENCIAL
              and v.estado = mx.perfumesloly.ventas.EstadoVenta.PENDIENTE_PAGO
            """)
    BigDecimal saldoDeCliente(@Param("clienteId") Long clienteId);

    /**
     * Lee la venta y la bloquea (SELECT ... FOR UPDATE) hasta que termine la transacción.
     * Mercado Pago puede mandar dos avisos del mismo pago casi al mismo tiempo: con el bloqueo se procesan
     * uno detrás del otro y el segundo ve que el pago ya se aplicó.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Venta v where v.id = :id")
    Optional<Venta> bloquear(@Param("id") Long id);

    /** Ventas web pagadas con algún producto que no se pudo descontar del inventario (alerta PEDIDO_SIN_STOCK). */
    @Query("""
            select distinct v from Venta v join v.detalles d
            where v.canal = mx.perfumesloly.ventas.CanalVenta.WEB
              and v.estado = mx.perfumesloly.ventas.EstadoVenta.PAGADA
              and not exists (select m.id from MovimientoInventario m
                              where m.ventaId = v.id and m.producto = d.producto
                                and m.tipo = mx.perfumesloly.inventario.TipoMovimiento.VENTA)
            """)
    List<Venta> webPagadasSinStock();
}
