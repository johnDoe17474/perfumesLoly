import { CurrencyPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { mensajeDeError } from '../../core/errores';
import { Cliente } from '../../core/modelos';

/** Clientes: solo nombre y teléfono (no tienen cuenta). El teléfono es único. */
@Component({
  selector: 'app-clientes',
  imports: [FormsModule, CurrencyPipe],
  template: `
    <h1>Clientes</h1>
    <div class="dos-columnas">
      <section class="pila">
        <form class="fila" (ngSubmit)="buscar()">
          <input
            name="texto"
            [(ngModel)]="texto"
            placeholder="Buscar por nombre o teléfono"
            style="flex: 1"
          />
          <button class="btn btn-sec">Buscar</button>
        </form>
        <ul class="lista">
          @for (c of clientes(); track c.id) {
            <li class="fila entre">
              <span
                >{{ c.nombre }}<br /><a class="suave" [href]="'tel:' + c.telefono">{{
                  c.telefono
                }}</a></span
              >
              @if (c.saldo && +c.saldo > 0) {
                <span class="chip chip-peligro"
                  >Debe {{ c.saldo | currency: 'MXN' : 'symbol-narrow' }}</span
                >
              }
            </li>
          } @empty {
            <li class="suave">Sin clientes.</li>
          }
        </ul>
      </section>

      <form class="tarjeta pila" (ngSubmit)="crear()" #f="ngForm">
        <h2>Nuevo cliente</h2>
        <label
          >Nombre <input name="nombre" [(ngModel)]="nuevo.nombre" required maxlength="100"
        /></label>
        <label
          >Teléfono (10 dígitos)
          <input
            name="telefono"
            [(ngModel)]="nuevo.telefono"
            required
            pattern="\\d{10}"
            inputmode="numeric"
        /></label>
        <label
          >Notas
          <textarea name="notas" [(ngModel)]="nuevo.notas" rows="2" maxlength="500"></textarea>
        </label>
        @if (error()) {
          <p class="mensaje-error">{{ error() }}</p>
        }
        <button class="btn" [disabled]="f.invalid">Guardar</button>
      </form>
    </div>
  `,
})
export class Clientes {
  private api = inject(ApiService);

  clientes = signal<Cliente[]>([]);
  error = signal('');
  texto = '';
  nuevo: Cliente = { nombre: '', telefono: '' };

  constructor() {
    this.buscar();
  }

  buscar() {
    this.api.clientes(this.texto.trim()).subscribe((lista) => this.clientes.set(lista));
  }

  crear() {
    this.error.set('');
    this.api.crearCliente(this.nuevo).subscribe({
      next: () => {
        this.nuevo = { nombre: '', telefono: '' };
        this.buscar();
      },
      error: (e) => this.error.set(mensajeDeError(e)),
    });
  }
}
