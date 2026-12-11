package mx.perfumesloly.seguridad;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Valores de application.yml bajo "perfumesloly". */
@ConfigurationProperties(prefix = "perfumesloly")
public record PropiedadesSeguridad(Jwt jwt, Cors cors, AdminInicial adminInicial) {

    public record Jwt(String secreto, int duracionHoras) {}

    public record Cors(List<String> origenes) {}

    public record AdminInicial(String nombre, String email, String password) {}
}
