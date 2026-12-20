import { Component, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { CarritoService } from './core/carrito.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink],
  template: `
    <p class="aviso-superior">
      Entregamos en persona. Paga con Mercado Pago, efectivo o transferencia.
    </p>
    <header class="barra">
      <!-- Nombre provisional: la marca (logo) aún está pendiente de decidir -->
      <a routerLink="/" class="marca">Perfumes Loly</a>
      <nav class="nav-principal" aria-label="Principal">
        <a routerLink="/" fragment="catalogo">Perfumes</a>
        <a
          routerLink="/carrito"
          class="carrito"
          [attr.aria-label]="'Carrito, ' + carrito.piezas() + ' piezas'"
        >
          <svg
            aria-hidden="true"
            width="22"
            height="22"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="1.8"
          >
            <path d="M6 7h12l-1 13H7L6 7Z" />
            <path d="M9 7a3 3 0 0 1 6 0" />
          </svg>
          @if (carrito.piezas() > 0) {
            <span class="contador">{{ carrito.piezas() }}</span>
          }
        </a>
        <a routerLink="/panel" class="suave">Panel</a>
      </nav>
    </header>
    <main class="contenedor">
      <router-outlet />
    </main>
  `,
})
export class App {
  carrito = inject(CarritoService);
}
