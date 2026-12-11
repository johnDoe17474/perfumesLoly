package mx.perfumesloly.cobranza;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cobranza")
public class CobranzaController {

    private final CobranzaService servicio;

    public CobranzaController(CobranzaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/deudores")
    public List<Deudor> deudores() {
        return servicio.deudores();
    }
}
