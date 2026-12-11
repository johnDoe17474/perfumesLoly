package mx.perfumesloly.catalogo;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import mx.perfumesloly.catalogo.dto.ProductoDtos.*;
import mx.perfumesloly.comun.Pagina;

/** Gestión interna de productos. Ver: VENDEDOR. Crear/editar: ADMIN. */
@RestController
@RequestMapping("/api/v1/productos")
public class ProductoController {

    private final ProductoService servicio;

    public ProductoController(ProductoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public Pagina<ProductoResponse> listar(@RequestParam(required = false) String texto,
                                           @RequestParam(required = false) Boolean activo,
                                           @PageableDefault(sort = "nombre") Pageable pagina) {
        return servicio.listar(texto, activo, pagina);
    }

    @GetMapping("/{id}")
    public ProductoResponse obtener(@PathVariable Long id) {
        return servicio.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ProductoResponse crear(@Valid @RequestBody ProductoRequest datos) {
        return servicio.crear(datos);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProductoResponse editar(@PathVariable Long id, @Valid @RequestBody ProductoRequest datos) {
        return servicio.editar(id, datos);
    }

    @PatchMapping("/{id}/activo")
    @PreAuthorize("hasRole('ADMIN')")
    public ProductoResponse cambiarActivo(@PathVariable Long id, @Valid @RequestBody ActivoRequest datos) {
        return servicio.cambiarActivo(id, datos.activo());
    }
}
