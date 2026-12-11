package mx.perfumesloly.pruebas;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SolicitudPruebaRepository extends JpaRepository<SolicitudPrueba, Long> {

    @Query("""
            select s from SolicitudPrueba s join fetch s.cliente
            where :estado is null or s.estado = :estado
            order by s.creadoEn desc
            """)
    List<SolicitudPrueba> buscar(@Param("estado") EstadoSolicitud estado);
}
