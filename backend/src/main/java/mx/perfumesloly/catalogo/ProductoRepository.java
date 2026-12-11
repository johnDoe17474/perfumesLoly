package mx.perfumesloly.catalogo;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    /** Catálogo público: solo activos. Cada filtro se ignora si llega vacío (null). */
    @Query("""
            select p from Producto p
            where p.activo = true
              and (:tipo is null or p.tipo = :tipo)
              and (:familia is null or lower(p.familiaOlfativa) like lower(concat('%', :familia, '%')))
              and (:ocasion is null or lower(p.ocasion) like lower(concat('%', :ocasion, '%')))
              and (:temporada is null or lower(p.temporada) like lower(concat('%', :temporada, '%')))
              and (:texto is null or lower(p.nombre) like lower(concat('%', :texto, '%'))
                   or lower(p.marca) like lower(concat('%', :texto, '%'))
                   or lower(p.similarA) like lower(concat('%', :texto, '%')))
            """)
    Page<Producto> buscarPublico(@Param("tipo") TipoProducto tipo, @Param("familia") String familia,
                                 @Param("ocasion") String ocasion, @Param("temporada") String temporada,
                                 @Param("texto") String texto, Pageable pagina);

    /** Lista interna (incluye inactivos). */
    @Query("""
            select p from Producto p
            where (:activo is null or p.activo = :activo)
              and (:texto is null or lower(p.nombre) like lower(concat('%', :texto, '%'))
                   or lower(p.marca) like lower(concat('%', :texto, '%')))
            """)
    Page<Producto> buscarInterno(@Param("texto") String texto, @Param("activo") Boolean activo, Pageable pagina);

    /** Productos activos en su mínimo o por debajo (alerta de stock bajo). */
    @Query("select p from Producto p where p.activo = true and p.stock <= p.stockMinimo order by p.stock")
    List<Producto> conStockBajo();
}
