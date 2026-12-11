package mx.perfumesloly.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import mx.perfumesloly.usuarios.Rol;
import mx.perfumesloly.usuarios.Usuario;

/** DTO de entrada y salida del módulo de usuarios y autenticación. Nunca se expone el hash de la contraseña. */
public final class UsuarioDtos {

    private UsuarioDtos() {
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record LoginResponse(String token, UsuarioResponse usuario) {}

    public record UsuarioResponse(Long id, String nombre, String email, Rol rol, boolean activo) {
        public static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getNombre(), u.getEmail(), u.getRol(), u.isActivo());
        }
    }

    public record CrearUsuarioRequest(
            @NotBlank @Size(max = 100) String nombre,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotNull Rol rol) {}

    public record EditarUsuarioRequest(
            @NotBlank @Size(max = 100) String nombre,
            @NotNull Rol rol,
            @NotNull Boolean activo) {}

    public record CambiarPasswordRequest(
            @NotBlank String passwordActual,
            @NotBlank @Size(min = 8, max = 72) String passwordNueva) {}
}
