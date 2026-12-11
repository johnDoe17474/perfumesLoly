package mx.perfumesloly.clientes;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import mx.perfumesloly.clientes.dto.ClienteDtos.*;
import mx.perfumesloly.comun.Pagina;
import mx.perfumesloly.ventas.VentaService;
import mx.perfumesloly.ventas.dto.VentaDtos.VentaResponse;

/** Clientes (VENDEDOR y ADMIN). El saldo y las compras vienen del módulo de ventas. */
@RestController
@RequestMapping("/api/v1/clientes")
public class ClienteController {

    private final ClienteService clientes;
    private final VentaService ventas;

    public ClienteController(ClienteService clientes, VentaService ventas) {
        this.clientes = clientes;
        this.ventas = ventas;
    }

    /** Búsqueda por nombre o teléfono con el parámetro "texto". */
    @GetMapping
    public Pagina<ClienteResponse> buscar(@RequestParam(required = false) String texto,
                                          @PageableDefault(sort = "nombre") Pageable pagina) {
        return clientes.buscar(texto, pagina);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteResponse crear(@Valid @RequestBody ClienteRequest datos) {
        return clientes.crear(datos);
    }

    @PutMapping("/{id}")
    public ClienteResponse editar(@PathVariable Long id, @Valid @RequestBody ClienteRequest datos) {
        return clientes.editar(id, datos);
    }

    @GetMapping("/{id}")
    public ClienteDetalleResponse detalle(@PathVariable Long id) {
        Cliente c = clientes.buscar(id);
        return new ClienteDetalleResponse(c.getId(), c.getNombre(), c.getTelefono(), c.getNotas(),
                ventas.saldoDe(id));
    }

    @GetMapping("/{id}/compras")
    public Pagina<VentaResponse> compras(@PathVariable Long id,
                                         @PageableDefault(sort = "creadoEn", direction = Sort.Direction.DESC)
                                         Pageable pagina) {
        return ventas.comprasDe(id, pagina);
    }
}
