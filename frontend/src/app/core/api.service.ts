import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { map } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Abono,
  Alerta,
  Checkout,
  CheckoutRespuesta,
  Cliente,
  Deudor,
  EstadoPedido,
  Lote,
  OpcionesFicha,
  LoginRespuesta,
  NuevaVenta,
  NuevoAbono,
  Pagina,
  Producto,
  ProductoPublico,
  SolicitudPrueba,
  Venta,
} from './modelos';

/**
 * Un método por endpoint de docs/tecnico/api.md.
 * Los componentes nunca llaman a HttpClient directo: así, si cambia el contrato, solo se toca aquí.
 */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  private url = environment.apiUrl;

  /** Pide una página grande y devuelve solo la lista (suficiente para el volumen de la tienda). */
  private lista<T>(ruta: string, filtros: Record<string, string | number> = {}) {
    const params = new HttpParams({ fromObject: { tamano: 100, ...filtros } });
    return this.http.get<Pagina<T>>(`${this.url}${ruta}`, { params }).pipe(map((p) => p.contenido));
  }

  // Autenticación
  login(email: string, password: string) {
    return this.http.post<LoginRespuesta>(`${this.url}/auth/login`, { email, password });
  }

  // Tienda pública
  catalogo(texto = '') {
    return this.lista<ProductoPublico>('/publico/productos', texto ? { texto } : {});
  }
  productoPublico(id: number) {
    return this.http.get<ProductoPublico>(`${this.url}/publico/productos/${id}`);
  }
  opcionesFicha() {
    return this.http.get<OpcionesFicha>(`${this.url}/publico/productos/opciones-ficha`);
  }
  pedirPrueba(solicitud: SolicitudPrueba) {
    return this.http.post<void>(`${this.url}/publico/solicitudes-prueba`, solicitud);
  }
  checkout(pedido: Checkout) {
    return this.http.post<CheckoutRespuesta>(`${this.url}/publico/checkout`, pedido);
  }
  /** pagoId: el payment_id con el que Mercado Pago regresó al cliente (si lo hay). */
  estadoPedido(id: number, pagoId?: string | null) {
    const params = pagoId ? new HttpParams({ fromObject: { pagoId } }) : undefined;
    return this.http.get<EstadoPedido>(`${this.url}/publico/pedidos/${id}/estado`, { params });
  }

  // Catálogo e inventario
  productos() {
    return this.lista<Producto>('/productos');
  }
  guardarProducto(p: Partial<Producto>) {
    // El stock no se envía (solo cambia con movimientos) y "activo" tiene su propio endpoint.
    const { id, stock, activo, ...datos } = p;
    return id
      ? this.http.put<Producto>(`${this.url}/productos/${id}`, datos)
      : this.http.post<Producto>(`${this.url}/productos`, datos);
  }
  registrarLote(lote: Lote) {
    return this.http.post<Lote>(`${this.url}/lotes`, lote);
  }

  // Clientes
  clientes(texto = '') {
    return this.lista<Cliente>('/clientes', texto ? { texto } : {});
  }
  crearCliente(c: Cliente) {
    return this.http.post<Cliente>(`${this.url}/clientes`, c);
  }

  // Ventas y cobranza
  registrarVenta(v: NuevaVenta) {
    return this.http.post<Venta>(`${this.url}/ventas`, v);
  }
  ventasPendientes() {
    return this.lista<Venta>('/ventas', { estado: 'PENDIENTE_PAGO' });
  }
  registrarAbono(ventaId: number, abono: NuevoAbono) {
    return this.http.post<Abono>(`${this.url}/ventas/${ventaId}/abonos`, abono);
  }
  deudores() {
    return this.http.get<Deudor[]>(`${this.url}/cobranza/deudores`);
  }

  // Alertas
  alertas() {
    return this.http.get<Alerta[]>(`${this.url}/alertas`);
  }
}
