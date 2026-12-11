import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { mensajeDeError } from '../../core/errores';
import { Alerta } from '../../core/modelos';

/** Inicio del panel: alertas de stock bajo y deudores atrasados (calculadas por el backend, ADR-009). */
@Component({
  selector: 'app-inicio',
  imports: [RouterLink],
  template: `
    <h1>Alertas</h1>
    @if (error()) {
      <p class="mensaje-error">{{ error() }}</p>
    }
    <ul class="lista">
      @for (a of alertas(); track $index) {
        <li class="fila entre">
          <span>
            <span class="chip" [class.chip-peligro]="a.tipo === 'DEUDOR_ATRASADO'">
              {{ a.tipo === 'STOCK_BAJO' ? 'Stock bajo' : 'Deudor atrasado' }}
            </span>
            {{ a.mensaje }}
          </span>
          <a [routerLink]="a.tipo === 'STOCK_BAJO' ? '/panel/productos' : '/panel/cobranza'">Ver</a>
        </li>
      } @empty {
        <li class="suave">Todo en orden: no hay alertas.</li>
      }
    </ul>
  `,
})
export class Inicio {
  alertas = signal<Alerta[]>([]);
  error = signal('');

  constructor() {
    inject(ApiService)
      .alertas()
      .subscribe({
        next: (lista) => this.alertas.set(lista),
        error: (e) => this.error.set(mensajeDeError(e)),
      });
  }
}
