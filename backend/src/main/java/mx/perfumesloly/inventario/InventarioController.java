package mx.perfumesloly.inventario;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import mx.perfumesloly.comun.Pagina;
import mx.perfumesloly.inventario.dto.InventarioDtos.*;
import mx.perfumesloly.seguridad.UsuarioActual;

@RestController
@RequestMapping("/api/v1")
public class InventarioController {

    private final InventarioService servicio;

    public InventarioController(InventarioService servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/lotes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public LoteResponse registrarLote(@Valid @RequestBody LoteRequest datos) {
        return servicio.registrarLote(datos, UsuarioActual.id());
    }

    @GetMapping("/lotes")
    @PreAuthorize("hasRole('ADMIN')")
    public Pagina<LoteResponse> listarLotes(@RequestParam(required = false) Long productoId,
                                            @PageableDefault(sort = "fechaIngreso", direction = Sort.Direction.DESC)
                                            Pageable pagina) {
        return servicio.listarLotes(productoId, pagina);
    }

    @PostMapping("/inventario/ajustes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public MovimientoResponse ajustar(@Valid @RequestBody AjusteRequest datos) {
        return servicio.ajustar(datos, UsuarioActual.id());
    }

    @PostMapping("/inventario/muestras")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoResponse registrarMuestra(@Valid @RequestBody MuestraRequest datos) {
        return servicio.registrarMuestra(datos, UsuarioActual.id());
    }

    @GetMapping("/productos/{id}/movimientos")
    public Pagina<MovimientoResponse> movimientos(@PathVariable Long id,
                                                  @PageableDefault(sort = "creadoEn", direction = Sort.Direction.DESC)
                                                  Pageable pagina) {
        return servicio.movimientosDe(id, pagina);
    }
}
