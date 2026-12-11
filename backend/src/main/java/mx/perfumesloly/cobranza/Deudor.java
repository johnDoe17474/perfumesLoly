package mx.perfumesloly.cobranza;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Cliente con saldo pendiente.
 * - ultimoAbono: fecha del último abono vigente a sus ventas pendientes (null si nunca ha abonado).
 * - diasSinPagar: días desde el último abono o, si no hay, desde su venta pendiente más antigua.
 */
public record Deudor(Long clienteId, String nombre, String telefono, BigDecimal totalAdeudado,
                     int ventasPendientes, Instant ultimoAbono, long diasSinPagar) {}
