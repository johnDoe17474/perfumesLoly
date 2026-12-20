package mx.perfumesloly.alertas;

import java.util.ArrayList;
import java.util.List;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import mx.perfumesloly.alertas.Alerta.TipoAlerta;
import mx.perfumesloly.catalogo.ProductoRepository;
import mx.perfumesloly.cobranza.CobranzaService;
import mx.perfumesloly.ventas.VentaRepository;

/**
 * Alertas calculadas al momento, sin tabla propia (ADR-009).
 * Es tan simple que no necesita un service aparte: solo junta tres consultas.
 */
@RestController
@RequestMapping("/api/v1/alertas")
public class AlertaController {

    private final ProductoRepository productos;
    private final CobranzaService cobranza;
    private final VentaRepository ventas;

    public AlertaController(ProductoRepository productos, CobranzaService cobranza, VentaRepository ventas) {
        this.productos = productos;
        this.cobranza = cobranza;
        this.ventas = ventas;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<Alerta> alertas() {
        List<Alerta> alertas = new ArrayList<>();
        productos.conStockBajo().forEach(p -> alertas.add(new Alerta(TipoAlerta.STOCK_BAJO,
                "Quedan " + p.getStock() + " piezas de " + p.getNombre() + " (mínimo " + p.getStockMinimo() + ").",
                p.getId())));
        cobranza.deudoresAtrasados().forEach(d -> alertas.add(new Alerta(TipoAlerta.DEUDOR_ATRASADO,
                d.nombre() + " debe $" + d.totalAdeudado() + " y lleva " + d.diasSinPagar() + " días sin pagar.",
                d.clienteId())));
        ventas.webPagadasSinStock().forEach(v -> alertas.add(new Alerta(TipoAlerta.PEDIDO_SIN_STOCK,
                "El pedido en línea #" + v.getId() + " de " + v.getCliente().getNombre()
                        + " se pagó, pero no había piezas suficientes en inventario.",
                v.getId())));
        return alertas;
    }
}
