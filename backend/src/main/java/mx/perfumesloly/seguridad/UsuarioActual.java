package mx.perfumesloly.seguridad;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/** Obtiene el id del usuario que hizo la petición (viene en el "subject" del JWT). */
public final class UsuarioActual {

    private UsuarioActual() {
    }

    public static Long id() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return Long.valueOf(((Jwt) principal).getSubject());
    }
}
