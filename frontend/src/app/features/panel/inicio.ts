import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { mensajeDeError } from '../../core/errores';
import { Alerta, Deudor } from '../../core/modelos';

/**
 * Inicio del panel, pensado para el celular: lo primero es cuánto le deben,
 * luego los dos atajos más usados, las alertas y quién debe.
 */
@Component({
  selector: 'app-inicio',
  imports: [RouterLink, CurrencyPipe],
  template: `
    <section class="total">
      <span class="suave">Te deben en total</span>
      <h1>{{ totalPorCobrar() | currency: 'MXN' : 'symbol-narrow' }}</h1>
    </section>

    <div class="atajos">
      <a routerLink="/panel/venta" class="atajo atajo-principal">
        <svg
          aria-hidden="true"
          width="22"
          height="22"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="2"
        >
          <path d="M12 5v14M5 12h14" />
        </svg>
        Nueva venta
      </a>
      <a routerLink="/panel/cobranza" class="atajo">
        <svg
          aria-hidden="true"
          width="22"
          height="22"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="2"
        >
          <rect x="3" y="6" width="18" height="12" rx="2" />
          <circle cx="12" cy="12" r="2.5" />
        </svg>
        Registrar abono
      </a>
    </div>

    @if (error()) {
      <p class="mensaje-error">{{ error() }}</p>
    }

    <section>
      <h2>Alertas</h2>
      <ul class="lista">
        @for (a of alertas(); track $index) {
          <li class="alerta">
            <span
              class="punto"
              [style.--familia]="a.tipo === 'STOCK_BAJO' ? 'var(--aviso)' : 'var(--peligro)'"
            ></span>
            <span class="alerta-texto">{{ a.mensaje }}</span>
            <a [routerLink]="a.tipo === 'DEUDOR_ATRASADO' ? '/panel/cobranza' : '/panel/productos'"
              >Ver</a
            >
          </li>
        } @empty {
          <li class="suave">Todo en orden: no hay alertas.</li>
        }
      </ul>
    </section>

    <section>
      <h2>Quién debe</h2>
      <ul class="deudores">
        @for (d of deudores(); track d.clienteId) {
          <li>
            <span class="inicial" aria-hidden="true">{{ d.nombre[0] }}</span>
            <span class="deudor">
              <strong>{{ d.nombre }}</strong>
              <span class="suave">{{ d.diasSinPagar }} días sin abonar</span>
            </span>
            <strong>{{ d.totalAdeudado | currency: 'MXN' : 'symbol-narrow' }}</strong>
          </li>
        } @empty {
          <li class="suave">Nadie debe.</li>
        }
      </ul>
    </section>
  `,
  styles: `
    :host {
      display: grid;
      gap: 1.5rem;
      max-width: 560px;
    }
    .total h1 {
      font-size: 3.75rem;
      margin: 0.1rem 0 0;
    }
    h2 {
      font-size: 1.8rem;
      margin-bottom: 0.5rem;
    }
    .atajos {
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      gap: 0.6rem;
    }
    .atajo {
      height: 92px;
      border-radius: 14px;
      padding: 1rem;
      display: flex;
      flex-direction: column;
      justify-content: space-between;
      font-weight: 700;
      text-decoration: none;
      background: var(--gris);
    }
    .atajo-principal {
      background: #000;
      color: #fff;
    }
    .alerta {
      display: flex;
      align-items: center;
      gap: 0.75rem;
    }
    .alerta-texto {
      flex: 1;
    }
    .alerta a {
      font-weight: 700;
    }
    .deudores {
      list-style: none;
      margin: 0;
      padding: 0;
    }
    .deudores li {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      padding: 0.75rem 0;
      border-bottom: 1px solid var(--borde);
    }
    .inicial {
      width: 40px;
      height: 40px;
      border-radius: 50%;
      background: var(--gris);
      display: grid;
      place-items: center;
      font-weight: 700;
      flex: none;
    }
    .deudor {
      flex: 1;
      display: flex;
      flex-direction: column;
    }
  `,
})
export class Inicio {
  private api = inject(ApiService);

  alertas = signal<Alerta[]>([]);
  deudores = signal<Deudor[]>([]);
  error = signal('');

  /** Suma de lo que debe cada cliente (los montos llegan como texto decimal). */
  totalPorCobrar = computed(() =>
    this.deudores().reduce((suma, d) => suma + Number(d.totalAdeudado), 0),
  );

  constructor() {
    this.api.alertas().subscribe({
      next: (lista) => this.alertas.set(lista),
      error: (e) => this.error.set(mensajeDeError(e)),
    });
    this.api.deudores().subscribe({
      next: (lista) => this.deudores.set(lista),
      error: (e) => this.error.set(mensajeDeError(e)),
    });
  }
}
