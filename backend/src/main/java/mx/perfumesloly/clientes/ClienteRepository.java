package mx.perfumesloly.clientes;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    Optional<Cliente> findByTelefono(String telefono);

    @Query("""
            select c from Cliente c
            where :texto is null or lower(c.nombre) like lower(concat('%', :texto, '%'))
               or c.telefono like concat('%', :texto, '%')
            """)
    Page<Cliente> buscar(@Param("texto") String texto, Pageable pagina);
}
