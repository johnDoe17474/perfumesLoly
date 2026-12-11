package mx.perfumesloly.comun;

import java.time.Instant;
import java.util.List;

/** Formato único de error de la API (ver docs/tecnico/api.md#formato-de-errores). */
public record ErrorApi(String codigo, String mensaje, List<Detalle> detalles, Instant fecha) {

    public record Detalle(String campo, String mensaje) {}

    public static ErrorApi de(String codigo, String mensaje) {
        return new ErrorApi(codigo, mensaje, List.of(), Instant.now());
    }
}
