package mx.perfumesloly.usuarios;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import mx.perfumesloly.comun.NoEncontradoException;
import mx.perfumesloly.comun.ReglaNegocioException;
import mx.perfumesloly.seguridad.PropiedadesSeguridad;
import mx.perfumesloly.usuarios.dto.UsuarioDtos.*;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwtEncoder;
    private final PropiedadesSeguridad propiedades;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder passwords, JwtEncoder jwtEncoder,
                          PropiedadesSeguridad propiedades) {
        this.usuarios = usuarios;
        this.passwords = passwords;
        this.jwtEncoder = jwtEncoder;
        this.propiedades = propiedades;
    }

    /** Valida correo y contraseña y devuelve un JWT con el id (subject) y el rol del usuario. */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest datos) {
        Usuario usuario = usuarios.findByEmailIgnoreCase(datos.email())
                .filter(Usuario::isActivo)
                .filter(u -> passwords.matches(datos.password(), u.getPasswordHash()))
                // Mismo mensaje para correo o contraseña incorrectos: no revelamos cuál de los dos falló.
                .orElseThrow(() -> new CredencialesInvalidasException());

        Instant ahora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(usuario.getId().toString())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(propiedades.jwt().duracionHoras(), ChronoUnit.HOURS))
                .claim("rol", usuario.getRol().name())
                .claim("nombre", usuario.getNombre())
                .build();
        JwsHeader encabezado = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(encabezado, claims)).getTokenValue();
        return new LoginResponse(token, UsuarioResponse.de(usuario));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.de(buscar(id));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarios.findAll().stream().map(UsuarioResponse::de).toList();
    }

    @Transactional
    public UsuarioResponse crear(CrearUsuarioRequest datos) {
        if (usuarios.existsByEmailIgnoreCase(datos.email())) {
            throw new ReglaNegocioException("EMAIL_DUPLICADO", "Ya existe un usuario con ese correo.");
        }
        Usuario nuevo = new Usuario(datos.nombre(), datos.email().toLowerCase(),
                passwords.encode(datos.password()), datos.rol());
        return UsuarioResponse.de(usuarios.save(nuevo));
    }

    @Transactional
    public UsuarioResponse editar(Long id, EditarUsuarioRequest datos) {
        Usuario usuario = buscar(id);
        usuario.setNombre(datos.nombre());
        usuario.setRol(datos.rol());
        usuario.setActivo(datos.activo());
        return UsuarioResponse.de(usuario);
    }

    @Transactional
    public void cambiarPassword(Long id, CambiarPasswordRequest datos) {
        Usuario usuario = buscar(id);
        if (!passwords.matches(datos.passwordActual(), usuario.getPasswordHash())) {
            throw new ReglaNegocioException("PASSWORD_INCORRECTA", "La contraseña actual no es correcta.");
        }
        usuario.setPasswordHash(passwords.encode(datos.passwordNueva()));
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new NoEncontradoException("Usuario", id));
    }
}
