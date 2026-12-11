package mx.perfumesloly.usuarios;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import mx.perfumesloly.seguridad.UsuarioActual;
import mx.perfumesloly.usuarios.dto.UsuarioDtos.LoginRequest;
import mx.perfumesloly.usuarios.dto.UsuarioDtos.LoginResponse;
import mx.perfumesloly.usuarios.dto.UsuarioDtos.UsuarioResponse;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UsuarioService servicio;

    public AuthController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest datos) {
        return servicio.login(datos);
    }

    @GetMapping("/yo")
    public UsuarioResponse yo() {
        return servicio.obtener(UsuarioActual.id());
    }
}
