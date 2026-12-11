package mx.perfumesloly.pruebas.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.*;
import mx.perfumesloly.pruebas.EstadoSolicitud;
import mx.perfumesloly.pruebas.SolicitudPrueba;

public final class SolicitudDtos {

    private SolicitudDtos() {
    }

    /** Lo que envía el cliente desde la tienda (sin sesión). */
    public record SolicitudRequest(@NotBlank @Size(max = 100) String nombre,
                                   @NotBlank @Size(max = 20) String telefono,
                                   @NotEmpty List<@NotNull Long> productoIds,
                                   @Size(max = 500) String notas) {}

    /** Respuesta pública: solo confirma, no devuelve datos personales. */
    public record SolicitudCreadaResponse(Long id, EstadoSolicitud estado) {}

    /** Cambios desde el panel. Los campos vacíos (null) no se modifican. */
    public record ActualizarSolicitudRequest(EstadoSolicitud estado, LocalDate fechaVisita,
                                             @Size(max = 500) String notas) {}

    public record ProductoSolicitado(Long id, String nombre) {}

    public record SolicitudResponse(Long id, Long clienteId, String clienteNombre, String clienteTelefono,
                                    EstadoSolicitud estado, LocalDate fechaVisita, String notas, Instant creadoEn,
                                    List<ProductoSolicitado> productos) {
        public static SolicitudResponse de(SolicitudPrueba s) {
            var c = s.getCliente();
            return new SolicitudResponse(s.getId(), c.getId(), c.getNombre(), c.getTelefono(), s.getEstado(),
                    s.getFechaVisita(), s.getNotas(), s.getCreadoEn(),
                    s.getProductos().stream().map(p -> new ProductoSolicitado(p.getId(), p.getNombre())).toList());
        }
    }
}
