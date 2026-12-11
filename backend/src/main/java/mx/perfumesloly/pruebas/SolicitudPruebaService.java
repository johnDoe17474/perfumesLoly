package mx.perfumesloly.pruebas;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import mx.perfumesloly.catalogo.Producto;
import mx.perfumesloly.catalogo.ProductoService;
import mx.perfumesloly.clientes.ClienteService;
import mx.perfumesloly.comun.NoEncontradoException;
import mx.perfumesloly.pruebas.dto.SolicitudDtos.*;

/** Flujo "quiero olerlo" (docs/tecnico/flujos.md §7). */
@Service
public class SolicitudPruebaService {

    private final SolicitudPruebaRepository solicitudes;
    private final ClienteService clientes;
    private final ProductoService productos;

    public SolicitudPruebaService(SolicitudPruebaRepository solicitudes, ClienteService clientes,
                                  ProductoService productos) {
        this.solicitudes = solicitudes;
        this.clientes = clientes;
        this.productos = productos;
    }

    @Transactional
    public SolicitudCreadaResponse crear(SolicitudRequest datos) {
        Set<Producto> pedidos = new LinkedHashSet<>();
        for (Long id : datos.productoIds()) {
            Producto p = productos.buscar(id);
            if (!p.isActivo()) {
                throw new NoEncontradoException("Producto", id);
            }
            pedidos.add(p);
        }
        var cliente = clientes.buscarOCrear(datos.nombre(), datos.telefono());
        SolicitudPrueba solicitud = solicitudes.save(new SolicitudPrueba(cliente, pedidos, datos.notas()));
        return new SolicitudCreadaResponse(solicitud.getId(), solicitud.getEstado());
    }

    @Transactional(readOnly = true)
    public List<SolicitudResponse> listar(EstadoSolicitud estado) {
        return solicitudes.buscar(estado).stream().map(SolicitudResponse::de).toList();
    }

    @Transactional
    public SolicitudResponse actualizar(Long id, ActualizarSolicitudRequest datos) {
        SolicitudPrueba s = solicitudes.findById(id).orElseThrow(() -> new NoEncontradoException("Solicitud", id));
        if (datos.estado() != null) s.setEstado(datos.estado());
        if (datos.fechaVisita() != null) s.setFechaVisita(datos.fechaVisita());
        if (datos.notas() != null) s.setNotas(datos.notas());
        return SolicitudResponse.de(s);
    }
}
