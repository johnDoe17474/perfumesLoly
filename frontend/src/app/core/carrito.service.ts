import { Injectable, computed, signal } from '@angular/core';
import { ProductoPublico } from './modelos';

/** Un renglón del carrito. Precio y nombre son solo para mostrar: el backend cobra con sus propios precios. */
export interface ArticuloCarrito {
  productoId: number;
  nombre: string;
  marca: string;
  precio: string;
  imagenUrl?: string;
  familiaOlfativa?: string;
  cantidad: number;
}

const CLAVE = 'perfumesloly.carrito';
/** Límite por perfume: evita pedidos absurdos por error de dedo; el stock real lo valida el backend. */
export const MAXIMO_POR_PRODUCTO = 10;

/**
 * Carrito de la tienda. Vive en el navegador (localStorage) hasta el checkout; no hay endpoint de carrito
 * (docs/tecnico/api.md). Con signals, cualquier pantalla que lo lea se actualiza sola.
 */
@Injectable({ providedIn: 'root' })
export class CarritoService {
  private readonly _articulos = signal<ArticuloCarrito[]>(leerGuardado());

  readonly articulos = this._articulos.asReadonly();
  readonly piezas = computed(() => this._articulos().reduce((suma, a) => suma + a.cantidad, 0));
  readonly total = computed(() =>
    this._articulos().reduce((suma, a) => suma + Number(a.precio) * a.cantidad, 0),
  );

  agregar(p: ProductoPublico, cantidad = 1) {
    const existente = this._articulos().find((a) => a.productoId === p.id);
    if (existente) {
      this.cambiarCantidad(p.id, existente.cantidad + cantidad);
      return;
    }
    const nuevo: ArticuloCarrito = {
      productoId: p.id,
      nombre: p.nombre,
      marca: p.marca,
      precio: p.precio,
      imagenUrl: p.imagenUrl,
      familiaOlfativa: p.familiaOlfativa,
      cantidad: Math.min(cantidad, MAXIMO_POR_PRODUCTO),
    };
    this.guardar([...this._articulos(), nuevo]);
  }

  cambiarCantidad(productoId: number, cantidad: number) {
    if (cantidad < 1) {
      this.quitar(productoId);
      return;
    }
    const limitada = Math.min(cantidad, MAXIMO_POR_PRODUCTO);
    this.guardar(
      this._articulos().map((a) => (a.productoId === productoId ? { ...a, cantidad: limitada } : a)),
    );
  }

  quitar(productoId: number) {
    this.guardar(this._articulos().filter((a) => a.productoId !== productoId));
  }

  vaciar() {
    this.guardar([]);
  }

  /** Cada cambio se guarda al instante: si el cliente cierra o recarga la pestaña, su carrito sigue ahí. */
  private guardar(articulos: ArticuloCarrito[]) {
    this._articulos.set(articulos);
    localStorage.setItem(CLAVE, JSON.stringify(articulos));
  }
}

/** Lee el carrito guardado; si está dañado o no existe, empieza vacío. */
function leerGuardado(): ArticuloCarrito[] {
  try {
    const guardado = JSON.parse(localStorage.getItem(CLAVE) ?? '[]');
    return Array.isArray(guardado) ? guardado : [];
  } catch {
    return [];
  }
}
