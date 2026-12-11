package mx.perfumesloly.usuarios;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import mx.perfumesloly.seguridad.PropiedadesSeguridad;

/**
 * Al arrancar, si no hay ningún usuario, crea el primer ADMIN con ADMIN_EMAIL y ADMIN_PASSWORD.
 * Así nunca hay contraseñas escritas en el código ni en las migraciones.
 */
@Component
public class CreadorAdminInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CreadorAdminInicial.class);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwords;
    private final PropiedadesSeguridad propiedades;

    public CreadorAdminInicial(UsuarioRepository usuarios, PasswordEncoder passwords,
                               PropiedadesSeguridad propiedades) {
        this.usuarios = usuarios;
        this.passwords = passwords;
        this.propiedades = propiedades;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (usuarios.count() > 0) {
            return;
        }
        var admin = propiedades.adminInicial();
        if (admin.email() == null || admin.email().isBlank() || admin.password() == null || admin.password().isBlank()) {
            log.warn("No hay usuarios y faltan ADMIN_EMAIL / ADMIN_PASSWORD: nadie podrá iniciar sesión.");
            return;
        }
        usuarios.save(new Usuario(admin.nombre(), admin.email().toLowerCase(),
                passwords.encode(admin.password()), Rol.ADMIN));
        log.info("Se creó el usuario ADMIN inicial {}", admin.email());
    }
}
