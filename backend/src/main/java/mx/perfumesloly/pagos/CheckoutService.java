package mx.perfumesloly.pagos;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import mx.perfumesloly.clientes.Cliente;
import mx.perfumesloly.clientes.ClienteService;
import mx.perfumesloly.comun.NoEncontradoException;
import mx.perfumesloly.pagos.PasarelaPagos.Articulo;
import mx.perfumesloly.pagos.PasarelaPagos.PagoConsultado;
import mx.perfumesloly.pagos.PasarelaPagos.Preferencia;
import mx.perfumesloly.pagos.PasarelaPagos.SolicitudPreferencia;
import mx.perfumesloly.pagos.dto.PagoDtos.*;
import mx.perfumesloly.ventas.CanalVenta;
import mx.perfumesloly.ventas.EstadoVenta;
import mx.perfumesloly.ventas.Venta;
import mx.perfumesloly.ventas.VentaRepository;
import mx.perfumesloly.ventas.VentaService;
import mx.perfumesloly.ventas.dto.VentaDtos.ItemRequest;

/**
 * Compra en línea con Mercado Pago Checkout Pro (docs/tecnico/flujos.md §1).
 *
 * Regla de oro (reglas-de-negocio.md §4): un pedido solo se marca PAGADO cuando NOSOTROS le preguntamos a la
 * API de Mercado Pago y nos dice "approved". Nunca por lo que diga el navegador ni el cuerpo del webhook.
 */
@Service
public class CheckoutService {

    private static final Logger log = LoggerFactory.getLogger(CheckoutService.class);

    private final PasarelaPagos pasarela;
    private final PagoMercadoPagoRepository pagos;
    private final VentaRepository ventas;
    private final VentaService ventaService;
    private final ClienteService clientes;

    public CheckoutService(PasarelaPagos pasarela, PagoMercadoPagoRepository pagos, VentaRepository ventas,
                           VentaService ventaService, ClienteService clientes) {
        this.pasarela = pasarela;
        this.pagos = pagos;
        this.ventas = ventas;
        this.ventaService = ventaService;
        this.clientes = clientes;
    }

    /**
     * Crea el pedido (venta WEB PENDIENTE_PAGO) y su preferencia en Mercado Pago, en una sola transacción:
     * si Mercado Pago falla, no queda un pedido a medias.
     */
    @Transactional
    public CheckoutResponse crearPedido(CheckoutRequest datos) {
        Cliente cliente = clientes.buscarOCrear(datos.nombre(), datos.telefono());
        Venta venta = ventaService.registrarWeb(cliente, juntarRepetidos(datos.items()));

        // Los precios salen de la venta (o sea, de la base de datos), nunca de lo que mandó el navegador.
        List<Articulo> articulos = venta.getDetalles().stream()
                .map(d -> new Articulo(String.valueOf(d.getProducto().getId()), titulo(d.getProducto().getNombre(),
                        d.getProducto().getMarca()), d.getCantidad(), d.getPrecioUnitario()))
                .toList();
        Preferencia preferencia = pasarela.crearPreferencia(new SolicitudPreferencia(venta.getId(), articulos));

        pagos.save(new PagoMercadoPago(venta, preferencia.id()));
        return new CheckoutResponse(venta.getId(), preferencia.initPoint());
    }

    /**
     * Estado del pedido para la página de regreso.
     * Si llega el payment_id con el que Mercado Pago regresó al cliente, se consulta y aplica ese pago aquí
     * mismo. Es seguro porque igual se verifica con la API, y permite probar en local sin webhook
     * (el webhook necesita una URL pública). Si ya lo aplicó el webhook, no pasa nada: es idempotente.
     */
    @Transactional
    public EstadoPedidoResponse estado(Long pedidoId, String paymentId) {
        Venta venta = ventas.findById(pedidoId)
                .filter(v -> v.getCanal() == CanalVenta.WEB)
                .orElseThrow(() -> new NoEncontradoException("Pedido", pedidoId));
        if (paymentId != null) {
            try {
                aplicarPago(paymentId, pedidoId);
            } catch (PasarelaNoDisponibleException e) {
                // Si Mercado Pago no responde ahora, mostramos lo que sabemos; el webhook lo aplicará después.
                log.warn("No se pudo verificar el pago {} del pedido {}: {}", paymentId, pedidoId, e.getMessage());
            }
        }
        String estadoPago = pagos.findFirstByVentaIdAndPaymentIdIsNotNullOrderByActualizadoEnDesc(pedidoId)
                .map(PagoMercadoPago::getEstado).orElse(null);
        return new EstadoPedidoResponse(venta.getId(), venta.getEstado(), venta.getTotal(), estadoPago);
    }

    /** Lo llama el webhook. Si Mercado Pago no responde, la excepción hace que responda 503 y lo reintente. */
    @Transactional
    public void procesarAviso(String paymentId) {
        aplicarPago(paymentId, null);
    }

    /**
     * Consulta el pago en la API y lo aplica a su venta una sola vez.
     * @param pedidoEsperado si no es null, el pago debe pertenecer a ese pedido (lo usa la página de regreso).
     */
    private void aplicarPago(String paymentId, Long pedidoEsperado) {
        PagoConsultado pago = pasarela.consultarPago(paymentId);
        Long ventaId = idDeVenta(pago.referenciaExterna());
        if (ventaId == null || (pedidoEsperado != null && !pedidoEsperado.equals(ventaId))) {
            log.warn("El pago {} no corresponde a un pedido de la tienda (external_reference={}).",
                    pago.id(), pago.referenciaExterna());
            return;
        }
        // Bloquea la venta: si llegan dos avisos a la vez, el segundo espera y ve el pago ya aplicado.
        Venta venta = ventas.bloquear(ventaId).orElse(null);
        if (venta == null) {
            log.warn("El pago {} apunta a la venta {}, que no existe.", pago.id(), ventaId);
            return;
        }

        PagoMercadoPago registro = pagos.findByPaymentId(pago.id())
                .or(() -> pagos.findFirstByVentaIdAndPaymentIdIsNullOrderByIdDesc(ventaId))
                .orElseGet(() -> new PagoMercadoPago(venta, null));
        boolean yaSeHabiaAplicado = registro.estaAprobado();
        registro.actualizar(pago.id(), pago.estado());
        pagos.save(registro);

        if (yaSeHabiaAplicado) {
            if (!pago.aprobado()) {
                // Ej. "refunded" o "charged_back": el abono ya existe y hay que cancelarlo a mano en el panel.
                log.warn("El pago {} del pedido {} pasó de approved a {}. Revisa el abono.", pago.id(), ventaId,
                        pago.estado());
            }
            return; // idempotencia: este pago ya se aplicó antes
        }
        if (!pago.aprobado()) {
            return; // pending, rejected...: el pedido sigue PENDIENTE_PAGO y el cliente puede reintentar
        }
        if (venta.getCanal() != CanalVenta.WEB || venta.getEstado() != EstadoVenta.PENDIENTE_PAGO) {
            log.warn("Pago aprobado {} para el pedido {} en estado {}: revisar y, si aplica, reembolsar.",
                    pago.id(), ventaId, venta.getEstado());
            return;
        }
        if (!"MXN".equals(pago.moneda()) || pago.monto() == null || pago.monto().compareTo(venta.getSaldo()) != 0) {
            log.warn("El pago {} es por {} {} pero el pedido {} debe {} MXN. No se aplicó.", pago.id(),
                    pago.monto(), pago.moneda(), ventaId, venta.getSaldo());
            return;
        }
        ventaService.confirmarPagoEnLinea(venta, pago.id());
        log.info("Pedido {} pagado con Mercado Pago (pago {}).", ventaId, pago.id());
    }

    /** Si el carrito trae el mismo producto dos veces, se suman (así la validación de stock es correcta). */
    private static List<ItemRequest> juntarRepetidos(List<ItemRequest> items) {
        Map<Long, Integer> porProducto = new LinkedHashMap<>();
        items.forEach(i -> porProducto.merge(i.productoId(), i.cantidad(), Integer::sum));
        return porProducto.entrySet().stream().map(e -> new ItemRequest(e.getKey(), e.getValue())).toList();
    }

    private static String titulo(String nombre, String marca) {
        return marca == null || marca.isBlank() ? nombre : nombre + " - " + marca;
    }

    private static Long idDeVenta(String referenciaExterna) {
        try {
            return referenciaExterna == null ? null : Long.valueOf(referenciaExterna);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
