import { Component } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';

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
        <a routerLink="/panel" class="suave">Panel</a>
      </nav>
    </header>
    <main class="contenedor">
      <router-outlet />
    </main>
  `,
})
export class App {}
