package mx.perfumesloly.ventas;

import java.time.LocalDate;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import mx.perfumesloly.comun.Pagina;
import mx.perfumesloly.seguridad.UsuarioActual;
import mx.perfumesloly.ventas.dto.VentaDtos.*;

@RestController
@RequestMapping("/api/v1")
public class VentaController {

    private final VentaService servicio;

    public VentaController(VentaService servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/ventas")
    @ResponseStatus(HttpStatus.CREATED)
    public VentaResponse registrar(@Valid @RequestBody VentaRequest datos) {
        return servicio.registrarPresencial(datos, UsuarioActual.id());
    }

    /** Fechas desde/hasta en formato AAAA-MM-DD (ambas inclusivas, hora de Ciudad de México). */
    @GetMapping("/ventas")
    public Pagina<VentaResponse> buscar(@RequestParam(required = false) EstadoVenta estado,
                                        @RequestParam(required = false) CanalVenta canal,
                                        @RequestParam(required = false) Long clienteId,
                                        @RequestParam(required = false) LocalDate desde,
                                        @RequestParam(required = false) LocalDate hasta,
                                        @PageableDefault(sort = "creadoEn", direction = Sort.Direction.DESC)
                                        Pageable pagina) {
        return servicio.buscar(estado, canal, clienteId, desde, hasta, pagina);
    }

    @GetMapping("/ventas/{id}")
    public VentaResponse obtener(@PathVariable Long id) {
        return servicio.obtener(id);
    }

    @PostMapping("/ventas/{id}/cancelar")
    @PreAuthorize("hasRole('ADMIN')")
    public VentaResponse cancelar(@PathVariable Long id, @Valid @RequestBody CancelacionRequest datos) {
        return servicio.cancelar(id, datos.motivo(), UsuarioActual.id());
    }

    @PostMapping("/ventas/{id}/abonos")
    @ResponseStatus(HttpStatus.CREATED)
    public AbonoResponse registrarAbono(@PathVariable Long id, @Valid @RequestBody AbonoRequest datos) {
        return servicio.registrarAbono(id, datos, UsuarioActual.id());
    }

    @PostMapping("/abonos/{id}/cancelar")
    @PreAuthorize("hasRole('ADMIN')")
    public AbonoResponse cancelarAbono(@PathVariable Long id, @Valid @RequestBody CancelacionRequest datos) {
        return servicio.cancelarAbono(id, datos.motivo());
    }
}
