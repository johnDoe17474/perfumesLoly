package mx.perfumesloly.usuarios;

import org.springframework.security.authentication.BadCredentialsException;

/** Correo o contraseña incorrectos (o usuario inactivo). Se responde con 401. */
public class CredencialesInvalidasException extends BadCredentialsException {

    public CredencialesInvalidasException() {
        super("Correo o contraseña incorrectos.");
    }
}
