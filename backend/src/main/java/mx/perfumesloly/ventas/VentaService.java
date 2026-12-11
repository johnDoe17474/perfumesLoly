package mx.perfumesloly.ventas;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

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

/** Ventas presenciales (contado y crédito), abonos y cancelaciones. Ver docs/tecnico/flujos.md §2–§5. */
@Service
public class VentaService {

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
        for (ItemRequest item : datos.items()) {
            Producto producto = productos.buscar(item.productoId());
            if (!producto.isActivo()) {
                throw new ReglaNegocioException("PRODUCTO_INACTIVO", "'" + producto.getNombre() + "' está desactivado.");
            }
            venta.agregarDetalle(producto, item.cantidad());
        }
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
        // Las ventas presenciales descontaron stock al registrarse; por eso se devuelve.
        if (venta.getCanal() == CanalVenta.PRESENCIAL) {
            for (VentaDetalle d : venta.getDetalles()) {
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
