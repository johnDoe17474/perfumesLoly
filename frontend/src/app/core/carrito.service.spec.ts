import { TestBed } from '@angular/core/testing';
import { CarritoService, MAXIMO_POR_PRODUCTO } from './carrito.service';
import { ProductoPublico } from './modelos';

const perfume: ProductoPublico = {
  id: 7,
  nombre: 'Prueba',
  marca: 'Marca',
  tipo: 'ORIGINAL',
  presentacionMl: 100,
  precio: '1500.00',
  disponible: true,
};

describe('CarritoService', () => {
  beforeEach(() => localStorage.clear());

  it('suma piezas del mismo perfume y calcula el total', () => {
    const carrito = TestBed.inject(CarritoService);
    carrito.agregar(perfume);
    carrito.agregar(perfume, 2);
    expect(carrito.articulos().length).toBe(1);
    expect(carrito.piezas()).toBe(3);
    expect(carrito.total()).toBe(4500);
  });

  it('no pasa del máximo por perfume y quita el renglón si la cantidad llega a 0', () => {
    const carrito = TestBed.inject(CarritoService);
    carrito.agregar(perfume, 50);
    expect(carrito.piezas()).toBe(MAXIMO_POR_PRODUCTO);
    carrito.cambiarCantidad(perfume.id, 0);
    expect(carrito.articulos()).toEqual([]);
  });
});
