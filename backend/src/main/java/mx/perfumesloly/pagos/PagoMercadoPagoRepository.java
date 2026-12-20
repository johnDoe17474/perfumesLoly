package mx.perfumesloly.pagos;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PagoMercadoPagoRepository extends JpaRepository<PagoMercadoPago, Long> {

    Optional<PagoMercadoPago> findByPaymentId(String paymentId);

    /** La fila creada al iniciar el pago, que aún espera su primer aviso. */
    Optional<PagoMercadoPago> findFirstByVentaIdAndPaymentIdIsNullOrderByIdDesc(Long ventaId);

    /** El aviso más reciente de una venta (para mostrar al cliente si su pago quedó pendiente o rechazado). */
    Optional<PagoMercadoPago> findFirstByVentaIdAndPaymentIdIsNotNullOrderByActualizadoEnDesc(Long ventaId);
}
