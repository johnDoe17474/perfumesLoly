package mx.perfumesloly.inventario;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoteRepository extends JpaRepository<Lote, Long> {

    @Query("select l from Lote l where (:productoId is null or l.producto.id = :productoId)")
    Page<Lote> buscar(@Param("productoId") Long productoId, Pageable pagina);
}
