import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth.service';

/**
 * Marco del panel interno. En el celular la navegación va abajo (como una app);
 * en pantallas grandes se muestra arriba.
 */
@Component({
  selector: 'app-panel-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="fila entre" style="margin-bottom: 1rem">
      <span class="suave">Hola, {{ auth.usuario()?.nombre }}</span>
      <button class="btn btn-sec" (click)="auth.logout()">Salir</button>
    </div>
    <nav class="nav-panel">
      <a routerLink="/panel" routerLinkActive="activo" [routerLinkActiveOptions]="{ exact: true }"
        >Inicio</a
      >
      <a routerLink="/panel/venta" routerLinkActive="activo">Vender</a>
      <a routerLink="/panel/cobranza" routerLinkActive="activo">Cobranza</a>
      <a routerLink="/panel/clientes" routerLinkActive="activo">Clientes</a>
      @if (auth.esAdmin()) {
        <a routerLink="/panel/productos" routerLinkActive="activo">Inventario</a>
      }
    </nav>
    <router-outlet />
  `,
  styles: `
    .nav-panel {
      position: fixed;
      bottom: 0;
      left: 0;
      right: 0;
      z-index: 10;
      display: flex;
      justify-content: space-around;
      background: var(--superficie);
      border-top: 1px solid var(--borde);
    }
    .nav-panel a {
      flex: 1;
      text-align: center;
      padding: 0.9rem 0.25rem;
      font-size: 0.85rem;
      text-decoration: none;
      color: var(--suave);
    }
    .nav-panel a.activo {
      color: var(--acento-oscuro);
      font-weight: 600;
    }
    @media (min-width: 720px) {
      .nav-panel {
        position: static;
        justify-content: flex-start;
        gap: 0.5rem;
        border: none;
        background: none;
        margin-bottom: 1.5rem;
      }
      .nav-panel a {
        flex: none;
        padding: 0.5rem 1rem;
        border-radius: 999px;
      }
      .nav-panel a.activo {
        background: var(--superficie);
        border: 1px solid var(--borde);
      }
    }
  `,
})
export class PanelLayout {
  protected auth = inject(AuthService);
}
