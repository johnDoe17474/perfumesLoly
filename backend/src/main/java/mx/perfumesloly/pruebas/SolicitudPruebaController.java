package mx.perfumesloly.pruebas;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import mx.perfumesloly.pruebas.dto.SolicitudDtos.*;

@RestController
@RequestMapping("/api/v1")
public class SolicitudPruebaController {

    private final SolicitudPruebaService servicio;

    public SolicitudPruebaController(SolicitudPruebaService servicio) {
        this.servicio = servicio;
    }

    /** Público: el cliente pide oler perfumes. */
    @PostMapping("/publico/solicitudes-prueba")
    @ResponseStatus(HttpStatus.CREATED)
    public SolicitudCreadaResponse crear(@Valid @RequestBody SolicitudRequest datos) {
        return servicio.crear(datos);
    }

    @GetMapping("/solicitudes-prueba")
    public List<SolicitudResponse> listar(@RequestParam(required = false) EstadoSolicitud estado) {
        return servicio.listar(estado);
    }

    @PatchMapping("/solicitudes-prueba/{id}")
    public SolicitudResponse actualizar(@PathVariable Long id, @Valid @RequestBody ActualizarSolicitudRequest datos) {
        return servicio.actualizar(id, datos);
    }
}
