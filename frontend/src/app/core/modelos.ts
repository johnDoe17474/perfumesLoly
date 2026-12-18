// Tipos que viajan por el API (docs/tecnico/api.md y docs/tecnico/modelo-de-datos.md).
// Los montos llegan como string decimal ("1250.00") para no perder precisión.

export type TipoProducto = 'ORIGINAL' | 'DECANT';
export type TipoPago = 'CONTADO' | 'CREDITO';
export type MetodoPago = 'EFECTIVO' | 'TRANSFERENCIA' | 'MERCADO_PAGO';
export type EstadoVenta = 'PENDIENTE_PAGO' | 'PAGADA' | 'CANCELADA';
export type Rol = 'VENDEDOR' | 'ADMIN';

/** Respuesta paginada estándar del backend. */
export interface Pagina<T> {
  contenido: T[];
  pagina: number;
  tamano: number;
  totalElementos: number;
  totalPaginas: number;
}

/** Ficha olfativa: lo que ve el cliente (sin costos ni stock exacto). */
export interface ProductoPublico {
  id: number;
  nombre: string;
  marca: string;
  tipo: TipoProducto;
  presentacionMl: number;
  precio: string;
  familiaOlfativa?: string;
  /** Una o varias, separadas por coma ("Día, Noche"), del catálogo de OpcionesFicha. */
  ocasion?: string;
  /** Una o varias, separadas por coma, del catálogo de OpcionesFicha. */
  temporada?: string;
  descripcion?: string;
  /** Foto principal (= imagenes[0]); se mantiene por compatibilidad (ADR-014). */
  imagenUrl?: string;
  /** Galería en orden; la primera es la principal. */
  imagenes?: string[];
  disponible: boolean;
}

/** Producto interno (panel): incluye stock. */
export interface Producto extends Omit<ProductoPublico, 'disponible'> {
  stock: number;
  stockMinimo: number;
  activo: boolean;
  productoOriginalId?: number; // solo DECANT
}

export interface Lote {
  id?: number;
  productoId: number;
  cantidad: number;
  costoUnitario: string;
  fechaIngreso: string; // AAAA-MM-DD
  notas?: string;
}

export interface Cliente {
  id?: number;
  nombre: string;
  telefono: string;
  notas?: string;
  saldo?: string;
}

export interface ItemVenta {
  productoId: number;
  cantidad: number;
}

export interface NuevaVenta {
  clienteId: number;
  tipoPago: TipoPago;
  metodoPago?: MetodoPago; // obligatorio en CONTADO (y en CREDITO si hay abonoInicial)
  referencia?: string;
  abonoInicial?: string;
  items: ItemVenta[];
}

export interface Venta {
  id: number;
  clienteId: number;
  clienteNombre: string;
  clienteTelefono: string;
  canal: 'WEB' | 'PRESENCIAL';
  tipoPago: TipoPago;
  estado: EstadoVenta;
  total: string;
  saldo: string;
  creadoEn: string;
}

export interface Abono {
  id: number;
  ventaId: number;
  monto: string;
  metodo: MetodoPago;
  referencia?: string;
  cancelado: boolean;
  creadoEn: string;
}

export interface NuevoAbono {
  monto: string;
  metodo: MetodoPago;
  referencia?: string;
}

export interface Deudor {
  clienteId: number;
  nombre: string;
  telefono: string;
  totalAdeudado: string;
  ventasPendientes: number;
  ultimoAbono?: string;
  diasSinPagar: number;
}

export interface Alerta {
  tipo: 'STOCK_BAJO' | 'DEUDOR_ATRASADO' | 'PEDIDO_SIN_STOCK';
  mensaje: string;
  referenciaId: number; // productoId, clienteId o id del pedido según el tipo
}

export interface SolicitudPrueba {
  nombre: string;
  telefono: string;
  productoIds: number[];
  notas?: string;
}

export interface Usuario {
  id: number;
  nombre: string;
  email: string;
  rol: Rol;
  activo: boolean;
}

export interface LoginRespuesta {
  token: string;
  usuario: Usuario;
}

/** Formato único de errores del API. */
export interface ErrorApi {
  codigo: string;
  mensaje: string;
}

/** Catálogo fijo de la ficha olfativa (GET /publico/productos/opciones-ficha, ADR-015). */
export interface OpcionesFicha {
  familias: string[];
  ocasiones: string[];
  temporadas: string[];
}

/** POST /publico/checkout. Sin precios: el backend usa los suyos. */
export interface Checkout {
  nombre: string;
  telefono: string;
  items: ItemVenta[];
}

/** pedidoId = id de la venta WEB; initPoint = página de pago de Mercado Pago. */
export interface CheckoutRespuesta {
  pedidoId: number;
  initPoint: string;
}

/** GET /publico/pedidos/{id}/estado. estadoPago = último estado que reportó Mercado Pago. */
export interface EstadoPedido {
  pedidoId: number;
  estado: EstadoVenta;
  total: string;
  estadoPago?: string | null;
}
