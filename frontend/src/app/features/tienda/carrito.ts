import { CurrencyPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { CarritoService, MAXIMO_POR_PRODUCTO } from '../../core/carrito.service';
import { mensajeDeError } from '../../core/errores';
import { colorDeFamilia } from '../../core/familias';
import { Frasco } from './frasco';

/**
 * Carrito y checkout (docs/tecnico/flujos.md §1): el cliente revisa su pedido, escribe nombre y teléfono
 * y lo mandamos a pagar a Mercado Pago. No hay cuentas de cliente: con nombre y teléfono basta.
 */
@Component({
  selector: 'app-carrito',
  imports: [RouterLink, FormsModule, CurrencyPipe, Frasco],
  template: `
    <h1>Tu carrito</h1>

    @if (carrito.articulos().length === 0) {
      <div class="vacio">
        <p>Tu carrito está vacío.</p>
        <a class="btn" routerLink="/" fragment="catalogo">Ver perfumes</a>
      </div>
    } @else {
      <div class="checkout">
        <ul class="articulos" aria-label="Perfumes en tu carrito">
          @for (a of carrito.articulos(); track a.productoId) {
            <li class="articulo">
              <a
                class="foto"
                [routerLink]="['/producto', a.productoId]"
                [style.background]="colorDeFamilia(a.familiaOlfativa).claro"
              >
                @if (a.imagenUrl) {
                  <img [src]="a.imagenUrl" [alt]="a.nombre" />
                } @else {
                  <app-frasco [color]="colorDeFamilia(a.familiaOlfativa).color" />
                }
              </a>
              <div class="datos">
                <span class="suave">{{ a.marca }}</span>
                <strong>{{ a.nombre }}</strong>
                <span>{{ a.precio | currency: 'MXN' : 'symbol-narrow' }}</span>
                <div class="fila">
                  <label class="cantidad">
                    <span class="oculto">Cantidad de {{ a.nombre }}</span>
                    <select
                      [ngModel]="a.cantidad"
                      (ngModelChange)="carrito.cambiarCantidad(a.productoId, +$event)"
                    >
                      @for (n of cantidades; track n) {
                        <option [value]="n">{{ n }}</option>
                      }
                    </select>
                  </label>
                  <button type="button" class="quitar" (click)="carrito.quitar(a.productoId)">
                    Quitar
                  </button>
                </div>
              </div>
              <strong class="subtotal">{{
                +a.precio * a.cantidad | currency: 'MXN' : 'symbol-narrow'
              }}</strong>
            </li>
          }
        </ul>

        <aside class="resumen">
          <h2>Resumen</h2>
          <div class="fila entre">
            <span>Total</span>
            <strong class="total">{{ carrito.total() | currency: 'MXN' : 'symbol-narrow' }}</strong>
          </div>
          <p class="suave">Entregamos en persona: te contactamos por teléfono para coordinar.</p>

          <form class="pila" (ngSubmit)="pagar()" #f="ngForm">
            <label
              >Nombre <input name="nombre" [(ngModel)]="nombre" required maxlength="100"
            /></label>
            <label
              >Teléfono (10 dígitos)
              <input
                name="telefono"
                [(ngModel)]="telefono"
                required
                pattern="\\d{10}"
                inputmode="numeric"
            /></label>
            @if (error()) {
              <p class="mensaje-error" role="alert">{{ error() }}</p>
            }
            <button class="btn" [disabled]="f.invalid || enviando()">
              {{ enviando() ? 'Te llevamos a Mercado Pago…' : 'Pagar con Mercado Pago' }}
            </button>
            <p class="suave">
              El pago se hace en la página segura de Mercado Pago. Nosotros nunca vemos tu tarjeta.
            </p>
          </form>
        </aside>
      </div>
    }
  `,
  styles: `
    .vacio {
      display: grid;
      justify-items: start;
      gap: 1rem;
    }
    .checkout {
      display: flex;
      flex-wrap: wrap;
      gap: 2rem 3rem;
      align-items: flex-start;
    }
    .articulos {
      flex: 999 1 420px;
      list-style: none;
      margin: 0;
      padding: 0;
    }
    .articulo {
      display: grid;
      grid-template-columns: 96px 1fr auto;
      gap: 1rem;
      padding: 1.25rem 0;
      border-bottom: 1px solid var(--borde);
    }
    .foto {
      display: flex;
      align-items: center;
      justify-content: center;
      aspect-ratio: 1;
      overflow: hidden;
    }
    .foto img {
      width: 100%;
      height: 100%;
      object-fit: contain;
    }
    .datos {
      display: grid;
      gap: 0.3rem;
      align-content: start;
    }
    .cantidad select {
      width: auto;
      min-width: 4.5rem;
    }
    .quitar {
      background: none;
      border: none;
      padding: 0.5rem;
      min-height: 44px;
      font: inherit;
      text-decoration: underline;
      cursor: pointer;
      color: var(--suave);
    }
    .resumen {
      flex: 1 1 300px;
      max-width: 420px;
      display: grid;
      gap: 1rem;
      padding: 1.5rem;
      background: var(--gris);
    }
    .resumen h2,
    .resumen p {
      margin: 0;
    }
    .total {
      font-size: 1.3rem;
    }
    .oculto {
      position: absolute;
      width: 1px;
      height: 1px;
      overflow: hidden;
      clip: rect(0 0 0 0);
    }
  `,
})
export class Carrito {
  private api = inject(ApiService);
  carrito = inject(CarritoService);

  readonly cantidades = Array.from({ length: MAXIMO_POR_PRODUCTO }, (_, i) => i + 1);
  readonly colorDeFamilia = colorDeFamilia;

  nombre = '';
  telefono = '';
  enviando = signal(false);
  error = signal('');

  pagar() {
    this.enviando.set(true);
    this.error.set('');
    const items = this.carrito
      .articulos()
      .map((a) => ({ productoId: a.productoId, cantidad: a.cantidad }));
    this.api.checkout({ nombre: this.nombre, telefono: this.telefono, items }).subscribe({
      // Salimos de la app hacia la página de pago de Mercado Pago. El carrito se vacía hasta que el
      // pago se confirma (página /pedido/:id), por si el cliente se arrepiente y regresa.
      next: (r) => (window.location.href = r.initPoint),
      error: (e) => {
        this.error.set(mensajeDeError(e));
        this.enviando.set(false);
      },
    });
  }
}
