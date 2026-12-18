import { HttpErrorResponse, HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { delay, of, throwError } from 'rxjs';
import { Cliente, Lote, NuevaVenta, NuevoAbono, Pagina, Producto, Venta } from './modelos';

/**
 * Backend de mentira, SOLO para desarrollo (environment.usarMock = true).
 * Responde en memoria a los endpoints que usa la app, para poder trabajar la interfaz
 * sin tener Spring Boot corriendo. Los datos se reinician al recargar la página.
 * Las reglas de negocio reales viven en el backend; aquí solo hay lo mínimo para que la UI funcione.
 */

const productos: Producto[] = [
  {
    id: 1,
    nombre: 'Bleu Intense',
    marca: 'Maison Ejemplo',
    tipo: 'ORIGINAL',
    presentacionMl: 100,
    precio: '2450.00',
    stock: 12,
    stockMinimo: 5,
    activo: true,
    familiaOlfativa: 'Amaderada',
    ocasion: 'Noche, Oficina',
    temporada: 'Todo el año',
    descripcion: 'Fresca al inicio y cálida al secar. Muy versátil.',
  },
  {
    id: 2,
    nombre: 'Rosa Nocturna',
    marca: 'Casa Ejemplo',
    tipo: 'ORIGINAL',
    presentacionMl: 90,
    precio: '2890.00',
    stock: 3,
    stockMinimo: 5,
    activo: true,
    familiaOlfativa: 'Floral',
    ocasion: 'Noche, Fiesta',
    temporada: 'Otoño-invierno',
    descripcion: 'Rosa intensa con fondo dulce. Duradera.',
  },
  {
    id: 3,
    nombre: 'Bleu Intense (decant)',
    marca: 'Maison Ejemplo',
    tipo: 'DECANT',
    presentacionMl: 10,
    precio: '320.00',
    stock: 0,
    stockMinimo: 5,
    activo: true,
    familiaOlfativa: 'Amaderada',
    descripcion: 'Porción de 10 ml, ideal para probar.',
  },
];
const clientes: Cliente[] = [{ id: 1, nombre: 'Ana López', telefono: '5512345678' }];
const ventas: Venta[] = [
  {
    id: 1,
    clienteId: 1,
    clienteNombre: 'Ana López',
    clienteTelefono: '5512345678',
    canal: 'PRESENCIAL',
    tipoPago: 'CREDITO',
    estado: 'PENDIENTE_PAGO',
    total: '2890.00',
    saldo: '1890.00',
    creadoEn: '2026-10-20T18:00:00Z',
  },
];

/**
 * Pedidos web del mock (id -> total). Van en sessionStorage porque, igual que con Mercado Pago real,
 * el regreso a /pedido/:id recarga la página y la memoria se pierde.
 */
const pedidos = {
  guardar: (id: number, total: string) => sessionStorage.setItem(`mock.pedido.${id}`, total),
  total: (id: number) => sessionStorage.getItem(`mock.pedido.${id}`),
};

const ok = <T>(body: T) => of(new HttpResponse({ status: 200, body })).pipe(delay(200));
const error = (status: number, codigo: string, mensaje: string) =>
  throwError(() => new HttpErrorResponse({ status, error: { codigo, mensaje } }));
const pagina = <T>(contenido: T[]): Pagina<T> => ({
  contenido,
  pagina: 0,
  tamano: contenido.length,
  totalElementos: contenido.length,
  totalPaginas: 1,
});
const siguienteId = (lista: { id?: number }[]) => Math.max(0, ...lista.map((x) => x.id ?? 0)) + 1;

export const mockInterceptor: HttpInterceptorFn = (req) => {
  const ruta = req.url.replace(/^.*\/api\/v1/, '');
  // Primer número de la ruta (ej. /publico/productos/3 -> 3).
  const id = Number(ruta.match(/\/(\d+)/)?.[1]);
  const body = req.body as any;
  const clave = `${req.method} ${ruta.replace(/\/\d+/g, '/:id')}`;

  switch (clave) {
    case 'POST /auth/login':
      return ok({
        token: 'token-de-prueba',
        usuario: { id: 1, nombre: 'Loly', email: body.email, rol: 'ADMIN', activo: true },
      });

    case 'GET /publico/productos': {
      const texto = (req.params.get('texto') ?? '').toLowerCase();
      const lista = productos
        .filter((p) => p.activo && (p.nombre + p.marca).toLowerCase().includes(texto))
        .map(({ stock, stockMinimo, activo, ...p }) => ({ ...p, disponible: stock > 0 }));
      return ok(pagina(lista));
    }
    case 'GET /publico/productos/:id': {
      const p = productos.find((x) => x.id === id);
      return p
        ? ok({ ...p, disponible: p.stock > 0 })
        : error(404, 'NO_ENCONTRADO', 'El producto no existe.');
    }
    case 'GET /publico/productos/opciones-ficha':
      // Mismo catálogo fijo que OpcionesFicha.java del backend (ADR-015).
      return ok({
        familias: [
          'Amaderada',
          'Floral',
          'Oriental',
          'Cítrica',
          'Fresca',
          'Frutal',
          'Gourmand',
          'Aromática',
        ],
        ocasiones: ['Día', 'Noche', 'Oficina', 'Fiesta', 'Cita', 'Casual'],
        temporadas: ['Primavera-verano', 'Otoño-invierno', 'Todo el año'],
      });
    case 'POST /publico/solicitudes-prueba':
      return ok(null);

    // Pago en línea simulado: en lugar de ir a Mercado Pago, regresa directo a la página del pedido
    // como si el pago se hubiera aprobado (payment_id=1).
    case 'POST /publico/checkout': {
      const total = (body.items as { productoId: number; cantidad: number }[])
        .reduce(
          (suma, i) =>
            suma + Number(productos.find((p) => p.id === i.productoId)?.precio ?? 0) * i.cantidad,
          0,
        )
        .toFixed(2);
      const pedidoId = Date.now() % 100000;
      pedidos.guardar(pedidoId, total);
      return ok({ pedidoId, initPoint: `/pedido/${pedidoId}?payment_id=1&status=approved` });
    }
    case 'GET /publico/pedidos/:id/estado': {
      const total = pedidos.total(id);
      if (!total) return error(404, 'NO_ENCONTRADO', 'El pedido no existe.');
      const pagado = req.params.has('pagoId');
      return ok({
        pedidoId: id,
        estado: pagado ? 'PAGADA' : 'PENDIENTE_PAGO',
        total,
        estadoPago: pagado ? 'approved' : null,
      });
    }

    case 'GET /productos':
      return ok(pagina(productos));
    case 'POST /productos': {
      const nuevo = { ...body, id: siguienteId(productos), stock: 0, activo: true } as Producto;
      nuevo.imagenUrl = nuevo.imagenes?.[0]; // como el backend: la primera foto es la principal
      productos.push(nuevo);
      return ok(nuevo);
    }
    case 'PUT /productos/:id': {
      const p = productos.find((x) => x.id === id)!;
      Object.assign(p, body, { stock: p.stock }); // el stock solo cambia con movimientos
      p.imagenUrl = p.imagenes?.[0]; // como el backend: la primera foto es la principal
      return ok(p);
    }
    case 'POST /lotes': {
      const lote = body as Lote;
      productos.find((x) => x.id === lote.productoId)!.stock += lote.cantidad;
      return ok({ ...lote, id: Date.now() });
    }

    case 'GET /clientes': {
      const texto = (req.params.get('texto') ?? '').toLowerCase();
      return ok(
        pagina(clientes.filter((c) => (c.nombre + c.telefono).toLowerCase().includes(texto))),
      );
    }
    case 'POST /clientes': {
      if (clientes.some((c) => c.telefono === body.telefono))
        return error(409, 'TELEFONO_DUPLICADO', 'Ya existe un cliente con ese teléfono.');
      const nuevo = { ...body, id: siguienteId(clientes) };
      clientes.push(nuevo);
      return ok(nuevo);
    }

    case 'POST /ventas': {
      const v = body as NuevaVenta;
      for (const item of v.items) {
        const p = productos.find((x) => x.id === item.productoId)!;
        if (item.cantidad > p.stock)
          return error(
            409,
            'STOCK_INSUFICIENTE',
            `No hay suficientes piezas de '${p.nombre}' (disponibles: ${p.stock}).`,
          );
      }
      let total = 0;
      for (const item of v.items) {
        const p = productos.find((x) => x.id === item.productoId)!;
        p.stock -= item.cantidad;
        total += Number(p.precio) * item.cantidad;
      }
      const credito = v.tipoPago === 'CREDITO';
      const venta: Venta = {
        id: siguienteId(ventas),
        clienteId: v.clienteId,
        canal: 'PRESENCIAL',
        tipoPago: v.tipoPago,
        clienteNombre: clientes.find((c) => c.id === v.clienteId)!.nombre,
        clienteTelefono: clientes.find((c) => c.id === v.clienteId)!.telefono,
        estado: credito ? 'PENDIENTE_PAGO' : 'PAGADA',
        total: total.toFixed(2),
        saldo: credito ? total.toFixed(2) : '0.00',
        creadoEn: new Date().toISOString(),
      };
      ventas.push(venta);
      return ok(venta);
    }
    case 'GET /ventas':
      return ok(pagina(ventas.filter((v) => v.estado === (req.params.get('estado') ?? v.estado))));
    case 'POST /ventas/:id/abonos': {
      const venta = ventas.find((x) => x.id === id)!;
      const monto = Number((body as NuevoAbono).monto);
      if (monto > Number(venta.saldo))
        return error(
          409,
          'ABONO_MAYOR_A_SALDO',
          `El abono no puede ser mayor al saldo ($${venta.saldo}).`,
        );
      venta.saldo = (Number(venta.saldo) - monto).toFixed(2);
      if (Number(venta.saldo) === 0) venta.estado = 'PAGADA';
      const abono = {
        ...(body as NuevoAbono),
        id: Date.now(),
        ventaId: venta.id,
        cancelado: false,
      };
      return ok({ ...abono, creadoEn: new Date().toISOString() });
    }

    case 'GET /cobranza/deudores': {
      const deudores = clientes
        .map((c) => {
          const pendientes = ventas.filter(
            (v) => v.clienteId === c.id && v.estado === 'PENDIENTE_PAGO',
          );
          return {
            clienteId: c.id!,
            nombre: c.nombre,
            telefono: c.telefono,
            totalAdeudado: pendientes.reduce((suma, v) => suma + Number(v.saldo), 0).toFixed(2),
            ventasPendientes: pendientes.length,
            diasSinPagar: 52, // fijo en el mock; el backend lo calcula
          };
        })
        .filter((d) => Number(d.totalAdeudado) > 0);
      return ok(deudores);
    }
    case 'GET /alertas':
      return ok([
        ...productos
          .filter((p) => p.activo && p.stock <= p.stockMinimo)
          .map((p) => ({
            tipo: 'STOCK_BAJO',
            referenciaId: p.id,
            mensaje: `${p.nombre}: quedan ${p.stock} piezas`,
          })),
        {
          tipo: 'DEUDOR_ATRASADO',
          referenciaId: 1,
          mensaje: 'Ana López: sin abonar desde hace más de 30 días',
        },
      ]);
  }
  return error(404, 'NO_ENCONTRADO', `Mock sin ruta para ${clave}`);
};
