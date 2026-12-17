package mx.perfumesloly.catalogo;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import mx.perfumesloly.catalogo.dto.ProductoDtos.ProductoPublicoResponse;
import mx.perfumesloly.comun.Pagina;

/** Catálogo para clientes, sin iniciar sesión. */
@RestController
@RequestMapping("/api/v1/publico/productos")
public class CatalogoPublicoController {

    private final ProductoService servicio;

    public CatalogoPublicoController(ProductoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public Pagina<ProductoPublicoResponse> catalogo(@RequestParam(required = false) TipoProducto tipo,
                                                   @RequestParam(required = false) String familia,
                                                   @RequestParam(required = false) String ocasion,
                                                   @RequestParam(required = false) String temporada,
                                                   @RequestParam(required = false) String texto,
                                                   @PageableDefault(sort = "nombre") Pageable pagina) {
        return servicio.catalogoPublico(tipo, familia, ocasion, temporada, texto, pagina);
    }

    /** Opciones de familia, ocasión y temporada para los selectores del panel y los filtros. */
    @GetMapping("/opciones-ficha")
    public OpcionesFicha.OpcionesFichaResponse opcionesFicha() {
        return OpcionesFicha.OpcionesFichaResponse.actuales();
    }

    @GetMapping("/{id}")
    public ProductoPublicoResponse ficha(@PathVariable Long id) {
        return servicio.fichaPublica(id);
    }
}
