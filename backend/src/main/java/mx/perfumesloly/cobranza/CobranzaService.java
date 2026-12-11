package mx.perfumesloly.cobranza;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import mx.perfumesloly.clientes.Cliente;
import mx.perfumesloly.ventas.Abono;
import mx.perfumesloly.ventas.Venta;
import mx.perfumesloly.ventas.VentaRepository;

/**
 * Cuentas por cobrar. Se calcula en Java a partir de las ventas con saldo: para el volumen de una tienda
 * familiar es suficiente y mucho más fácil de leer que una consulta SQL compleja.
 */
@Service
public class CobranzaService {

    private final VentaRepository ventas;
    private final int diasParaAtraso;

    public CobranzaService(VentaRepository ventas,
                           @Value("${perfumesloly.cobranza.dias-para-atraso}") int diasParaAtraso) {
        this.ventas = ventas;
        this.diasParaAtraso = diasParaAtraso;
    }

    /** Clientes con saldo > 0, del que más debe al que menos. */
    @Transactional(readOnly = true)
    public List<Deudor> deudores() {
        Map<Cliente, List<Venta>> porCliente = ventas.conSaldoPendiente().stream()
                .collect(Collectors.groupingBy(Venta::getCliente));
        Instant ahora = Instant.now();
        return porCliente.entrySet().stream()
                .map(e -> aDeudor(e.getKey(), e.getValue(), ahora))
                .sorted(Comparator.comparing(Deudor::totalAdeudado).reversed())
                .toList();
    }

    /** Deudores sin abonar en el plazo configurado (pendiente de decidir; propuesta 30 días). */
    @Transactional(readOnly = true)
    public List<Deudor> deudoresAtrasados() {
        return deudores().stream().filter(d -> d.diasSinPagar() >= diasParaAtraso).toList();
    }

    public int getDiasParaAtraso() {
        return diasParaAtraso;
    }

    private Deudor aDeudor(Cliente cliente, List<Venta> pendientes, Instant ahora) {
        BigDecimal total = pendientes.stream().map(Venta::getSaldo).reduce(BigDecimal.ZERO, BigDecimal::add);
        Instant ultimoAbono = pendientes.stream()
                .flatMap(v -> v.getAbonos().stream())
                .filter(Abono::isVigente)
                .map(Abono::getCreadoEn)
                .max(Comparator.naturalOrder())
                .orElse(null);
        Instant ventaMasAntigua = pendientes.stream().map(Venta::getCreadoEn).min(Comparator.naturalOrder()).orElseThrow();
        Instant referencia = ultimoAbono != null ? ultimoAbono : ventaMasAntigua;
        long dias = Duration.between(referencia, ahora).toDays();
        return new Deudor(cliente.getId(), cliente.getNombre(), cliente.getTelefono(), total,
                pendientes.size(), ultimoAbono, dias);
    }
}
