import { Component } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink],
  template: `
    <header class="barra">
      <!-- Nombre provisional: la marca aún está pendiente de decidir -->
      <a routerLink="/" class="marca">Perfumes Loly</a>
      <a routerLink="/panel" class="enlace-panel">Panel</a>
    </header>
    <main class="contenedor">
      <router-outlet />
    </main>
  `,
})
export class App {}
