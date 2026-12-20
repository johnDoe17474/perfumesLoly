package mx.perfumesloly.inventario;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {

    Page<MovimientoInventario> findByProductoId(Long productoId, Pageable pagina);

    boolean existsByVentaIdAndProductoIdAndTipo(Long ventaId, Long productoId, TipoMovimiento tipo);
}
