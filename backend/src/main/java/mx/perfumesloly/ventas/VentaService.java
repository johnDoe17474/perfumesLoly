package mx.perfumesloly.ventas;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import mx.perfumesloly.catalogo.Producto;
import mx.perfumesloly.catalogo.ProductoService;
import mx.perfumesloly.clientes.Cliente;
import mx.perfumesloly.clientes.ClienteService;
import mx.perfumesloly.comun.DatoInvalidoException;
import mx.perfumesloly.comun.NoEncontradoException;
import mx.perfumesloly.comun.Pagina;
import mx.perfumesloly.comun.ReglaNegocioException;
import mx.perfumesloly.inventario.InventarioService;
import mx.perfumesloly.ventas.dto.VentaDtos.*;

/**
 * Ventas presenciales (contado y crédito), abonos y cancelaciones (docs/tecnico/flujos.md §2–§5),
 * y las dos piezas de la compra en línea que tocan la venta: crearla y confirmar su pago (§1).
 */
@Service
public class VentaService {

    private static final Logger log = LoggerFactory.getLogger(VentaService.class);

    /** Las fechas de los filtros se interpretan en hora de la Ciudad de México. */
    private static final ZoneId ZONA_NEGOCIO = ZoneId.of("America/Mexico_City");

    private final VentaRepository ventas;
    private final AbonoRepository abonos;
    private final ClienteService clientes;
    private final ProductoService productos;
    private final InventarioService inventario;

    public VentaService(VentaRepository ventas, AbonoRepository abonos, ClienteService clientes,
                        ProductoService productos, InventarioService inventario) {
        this.ventas = ventas;
        this.abonos = abonos;
        this.clientes = clientes;
        this.productos = productos;
        this.inventario = inventario;
    }

    /** Todo en UNA transacción: si algo falla (p. ej. sin stock) no se guarda nada. */
    @Transactional
    public VentaResponse registrarPresencial(VentaRequest datos, Long usuarioId) {
        Cliente cliente = clientes.buscar(datos.clienteId());
        Venta venta = new Venta(cliente, CanalVenta.PRESENCIAL, datos.tipoPago(), usuarioId);
        agregarDetalles(venta, datos.items());
        ventas.save(venta); // primero se guarda para tener id y ligarlo a los movimientos

        // El producto se entrega en el momento, así que el stock baja ya (también a crédito).
        for (VentaDetalle detalle : venta.getDetalles()) {
            inventario.descontarPorVenta(detalle.getProducto(), detalle.getCantidad(), venta.getId(), usuarioId);
        }

        BigDecimal pagoInicial = datos.tipoPago() == TipoPago.CONTADO ? venta.getTotal() : datos.abonoInicial();
        if (pagoInicial != null && pagoInicial.signum() > 0) {
            venta.registrarAbono(pagoInicial, metodoManual(datos.metodoPago()), datos.referencia(), usuarioId);
        }
        return VentaResponse.de(venta);
    }

    /**
     * Compra en línea, paso 1: venta WEB de CONTADO en PENDIENTE_PAGO con los precios actuales.
     * Se valida que haya stock, pero NO se descuenta: eso pasa hasta que Mercado Pago confirma el pago,
     * porque el cliente podría no terminar de pagar.
     */
    @Transactional
    public Venta registrarWeb(Cliente cliente, List<ItemRequest> items) {
        Venta venta = new Venta(cliente, CanalVenta.WEB, TipoPago.CONTADO, null);
        agregarDetalles(venta, items);
        for (VentaDetalle detalle : venta.getDetalles()) {
            Producto producto = detalle.getProducto();
            if (producto.getStock() < detalle.getCantidad()) {
                throw new ReglaNegocioException("STOCK_INSUFICIENTE",
                        "No hay suficientes piezas de '" + producto.getNombre() + "' (disponibles: "
                                + producto.getStock() + ").");
            }
        }
        return ventas.save(venta);
    }

    /**
     * Compra en línea, paso 2 (lo llama el módulo de pagos cuando Mercado Pago confirma un pago aprobado):
     * abono MERCADO_PAGO por el total (la venta queda PAGADA) y se descuenta el stock.
     * Si mientras tanto alguien más se llevó las piezas, la venta queda PAGADA de todos modos y aparece la
     * alerta PEDIDO_SIN_STOCK para resolverlo a mano (flujos.md §1).
     */
    @Transactional
    public void confirmarPagoEnLinea(Venta venta, String paymentId) {
        venta.registrarAbono(venta.getSaldo(), MetodoPago.MERCADO_PAGO, paymentId, null);
        for (VentaDetalle detalle : venta.getDetalles()) {
            Producto producto = detalle.getProducto();
            if (producto.getStock() >= detalle.getCantidad()) {
                inventario.descontarPorVenta(producto, detalle.getCantidad(), venta.getId(), null);
            } else {
                log.warn("Pedido {} pagado sin stock suficiente de '{}' (pide {}, hay {}).",
                        venta.getId(), producto.getNombre(), detalle.getCantidad(), producto.getStock());
            }
        }
    }

    @Transactional(readOnly = true)
    public Pagina<VentaResponse> buscar(EstadoVenta estado, CanalVenta canal, Long clienteId,
                                        LocalDate desde, LocalDate hasta, Pageable pagina) {
        Instant inicio = desde == null ? null : desde.atStartOfDay(ZONA_NEGOCIO).toInstant();
        Instant fin = hasta == null ? null : hasta.plusDays(1).atStartOfDay(ZONA_NEGOCIO).toInstant();
        return Pagina.de(ventas.buscar(estado, canal, clienteId, inicio, fin, pagina), VentaResponse::de);
    }

    @Transactional(readOnly = true)
    public VentaResponse obtener(Long id) {
        return VentaResponse.de(buscar(id));
    }

    /** Solo sin abonos vigentes. Regresa el stock con movimientos CANCELACION_VENTA. */
    @Transactional
    public VentaResponse cancelar(Long id, String motivo, Long usuarioId) {
        Venta venta = buscar(id);
        venta.cancelar(motivo);
        // Solo se devuelve lo que de verdad se descontó: una venta presencial siempre descontó al registrarse,
        // pero una venta web solo si llegó a pagarse (y si había stock en ese momento).
        for (VentaDetalle d : venta.getDetalles()) {
            if (inventario.seDescontoPorVenta(venta.getId(), d.getProducto().getId())) {
                inventario.devolverPorCancelacion(d.getProducto(), d.getCantidad(), venta.getId(), usuarioId);
            }
        }
        return VentaResponse.de(venta);
    }

    @Transactional
    public AbonoResponse registrarAbono(Long ventaId, AbonoRequest datos, Long usuarioId) {
        Venta venta = buscar(ventaId);
        Abono abono = venta.registrarAbono(datos.monto(), metodoManual(datos.metodo()), datos.referencia(), usuarioId);
        abonos.flush(); // para devolver el id generado
        return AbonoResponse.de(abono);
    }

    @Transactional
    public AbonoResponse cancelarAbono(Long abonoId, String motivo) {
        Abono abono = abonos.findById(abonoId).orElseThrow(() -> new NoEncontradoException("Abono", abonoId));
        abono.getVenta().cancelarAbono(abono, motivo);
        return AbonoResponse.de(abono);
    }

    @Transactional(readOnly = true)
    public Pagina<VentaResponse> comprasDe(Long clienteId, Pageable pagina) {
        clientes.buscar(clienteId); // 404 si no existe
        return Pagina.de(ventas.buscar(null, null, clienteId, null, null, pagina), VentaResponse::de);
    }

    @Transactional(readOnly = true)
    public BigDecimal saldoDe(Long clienteId) {
        return ventas.saldoDeCliente(clienteId);
    }

    private void agregarDetalles(Venta venta, List<ItemRequest> items) {
        for (ItemRequest item : items) {
            Producto producto = productos.buscar(item.productoId());
            if (!producto.isActivo()) {
                throw new ReglaNegocioException("PRODUCTO_INACTIVO", "'" + producto.getNombre() + "' está desactivado.");
            }
            venta.agregarDetalle(producto, item.cantidad());
        }
    }

    private Venta buscar(Long id) {
        return ventas.findById(id).orElseThrow(() -> new NoEncontradoException("Venta", id));
    }

    /** Los abonos manuales son en efectivo o transferencia; MERCADO_PAGO solo lo registra el sistema. */
    private static MetodoPago metodoManual(MetodoPago metodo) {
        if (metodo == null) {
            throw new DatoInvalidoException("metodoPago", "es obligatorio cuando hay un pago");
        }
        if (metodo == MetodoPago.MERCADO_PAGO) {
            throw new DatoInvalidoException("metodoPago", "MERCADO_PAGO solo lo registra el sistema");
        }
        return metodo;
    }
}
