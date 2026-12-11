package mx.perfumesloly.clientes;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import mx.perfumesloly.clientes.dto.ClienteDtos.ClienteRequest;
import mx.perfumesloly.clientes.dto.ClienteDtos.ClienteResponse;
import mx.perfumesloly.comun.NoEncontradoException;
import mx.perfumesloly.comun.Pagina;
import mx.perfumesloly.comun.ReglaNegocioException;
import mx.perfumesloly.comun.Telefonos;

@Service
public class ClienteService {

    private final ClienteRepository clientes;

    public ClienteService(ClienteRepository clientes) {
        this.clientes = clientes;
    }

    @Transactional(readOnly = true)
    public Pagina<ClienteResponse> buscar(String texto, Pageable pagina) {
        String filtro = StringUtils.hasText(texto) ? texto.trim() : null;
        return Pagina.de(clientes.buscar(filtro, pagina), ClienteResponse::de);
    }

    @Transactional
    public ClienteResponse crear(ClienteRequest datos) {
        String telefono = Telefonos.normalizar(datos.telefono());
        validarTelefonoLibre(telefono, null);
        return ClienteResponse.de(clientes.save(new Cliente(datos.nombre().trim(), telefono, datos.notas())));
    }

    @Transactional
    public ClienteResponse editar(Long id, ClienteRequest datos) {
        Cliente cliente = buscar(id);
        String telefono = Telefonos.normalizar(datos.telefono());
        validarTelefonoLibre(telefono, id);
        cliente.setNombre(datos.nombre().trim());
        cliente.setTelefono(telefono);
        cliente.setNotas(datos.notas());
        return ClienteResponse.de(cliente);
    }

    /**
     * Para el flujo público ("quiero olerlo", checkout): si el teléfono ya existe se reutiliza el cliente
     * (sin cambiar su nombre); si no, se crea.
     */
    @Transactional
    public Cliente buscarOCrear(String nombre, String telefonoCrudo) {
        String telefono = Telefonos.normalizar(telefonoCrudo);
        return clientes.findByTelefono(telefono)
                .orElseGet(() -> clientes.save(new Cliente(nombre.trim(), telefono, null)));
    }

    public Cliente buscar(Long id) {
        return clientes.findById(id).orElseThrow(() -> new NoEncontradoException("Cliente", id));
    }

    private void validarTelefonoLibre(String telefono, Long idActual) {
        clientes.findByTelefono(telefono)
                .filter(otro -> !otro.getId().equals(idActual))
                .ifPresent(otro -> {
                    throw new ReglaNegocioException("TELEFONO_DUPLICADO",
                            "Ya existe un cliente con ese teléfono: " + otro.getNombre() + ".");
                });
    }
}
