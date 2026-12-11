package mx.perfumesloly.clientes.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import mx.perfumesloly.clientes.Cliente;

public final class ClienteDtos {

    private ClienteDtos() {
    }

    /** El teléfono puede venir con espacios o guiones; se guarda solo con dígitos. */
    public record ClienteRequest(@NotBlank @Size(max = 100) String nombre,
                                 @NotBlank @Size(max = 20) String telefono,
                                 @Size(max = 500) String notas) {}

    public record ClienteResponse(Long id, String nombre, String telefono, String notas) {
        public static ClienteResponse de(Cliente c) {
            return new ClienteResponse(c.getId(), c.getNombre(), c.getTelefono(), c.getNotas());
        }
    }

    /** Detalle con el saldo total pendiente del cliente. */
    public record ClienteDetalleResponse(Long id, String nombre, String telefono, String notas,
                                         BigDecimal saldo) {}
}
