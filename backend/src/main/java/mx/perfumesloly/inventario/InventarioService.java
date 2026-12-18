package mx.perfumesloly.inventario;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import mx.perfumesloly.catalogo.Producto;
import mx.perfumesloly.catalogo.ProductoService;
import mx.perfumesloly.comun.DatoInvalidoException;
import mx.perfumesloly.comun.Pagina;
import mx.perfumesloly.inventario.dto.InventarioDtos.*;

/**
 * Único lugar donde cambia el stock. Cada cambio deja un movimiento en la bitácora
 * (docs/tecnico/decisiones.md, ADR-006).
 */
@Service
public class InventarioService {

    private final ProductoService productos;
    private final LoteRepository lotes;
    private final MovimientoInventarioRepository movimientos;

    public InventarioService(ProductoService productos, LoteRepository lotes,
                             MovimientoInventarioRepository movimientos) {
        this.productos = productos;
        this.lotes = lotes;
        this.movimientos = movimientos;
    }

    @Transactional
    public LoteResponse registrarLote(LoteRequest datos, Long usuarioId) {
        Producto producto = productos.buscar(datos.productoId());
        Lote lote = lotes.save(new Lote(producto, datos.cantidad(), datos.costoUnitario(),
                datos.fechaIngreso(), datos.notas()));
        mover(producto, TipoMovimiento.ENTRADA, datos.cantidad(), lote, null, null, usuarioId);
        return LoteResponse.de(lote);
    }

    @Transactional(readOnly = true)
    public Pagina<LoteResponse> listarLotes(Long productoId, Pageable pagina) {
        return Pagina.de(lotes.buscar(productoId, pagina), LoteResponse::de);
    }

    @Transactional
    public MovimientoResponse ajustar(AjusteRequest datos, Long usuarioId) {
        if (datos.cantidad() == 0) {
            throw new DatoInvalidoException("cantidad", "no puede ser 0");
        }
        Producto producto = productos.buscar(datos.productoId());
        return MovimientoResponse.de(
                mover(producto, TipoMovimiento.AJUSTE, datos.cantidad(), null, null, datos.motivo(), usuarioId));
    }

    @Transactional
    public MovimientoResponse registrarMuestra(MuestraRequest datos, Long usuarioId) {
        Producto producto = productos.buscar(datos.productoId());
        return MovimientoResponse.de(
                mover(producto, TipoMovimiento.MUESTRA, -datos.cantidad(), null, null, datos.motivo(), usuarioId));
    }

    @Transactional(readOnly = true)
    public Pagina<MovimientoResponse> movimientosDe(Long productoId, Pageable pagina) {
        productos.buscar(productoId); // 404 si no existe
        return Pagina.de(movimientos.findByProductoId(productoId, pagina), MovimientoResponse::de);
    }

    /** Venta: resta piezas. Lo usa el módulo de ventas dentro de su transacción. */
    public void descontarPorVenta(Producto producto, int cantidad, Long ventaId, Long usuarioId) {
        mover(producto, TipoMovimiento.VENTA, -cantidad, null, ventaId, null, usuarioId);
    }

    /** Cancelación de venta: regresa las piezas. */
    public void devolverPorCancelacion(Producto producto, int cantidad, Long ventaId, Long usuarioId) {
        mover(producto, TipoMovimiento.CANCELACION_VENTA, cantidad, null, ventaId, null, usuarioId);
    }

    /** ¿Ya salió de inventario este producto por esta venta? (una venta web pagada sin stock, por ejemplo, no). */
    public boolean seDescontoPorVenta(Long ventaId, Long productoId) {
        return movimientos.existsByVentaIdAndProductoIdAndTipo(ventaId, productoId, TipoMovimiento.VENTA);
    }

    private MovimientoInventario mover(Producto producto, TipoMovimiento tipo, int cantidad, Lote lote,
                                       Long ventaId, String motivo, Long usuarioId) {
        producto.moverStock(cantidad); // lanza STOCK_INSUFICIENTE si quedaría negativo
        return movimientos.save(new MovimientoInventario(producto, tipo, cantidad, lote, ventaId, motivo, usuarioId));
    }
}
