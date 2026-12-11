import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { mensajeDeError } from '../../core/errores';
import { Deudor, MetodoPago, Venta } from '../../core/modelos';

/** Cuentas por cobrar: quién debe, cuánto, y registro de abonos. */
@Component({
  selector: 'app-cobranza',
  imports: [FormsModule, CurrencyPipe, DatePipe],
  template: `
    <h1>Cobranza</h1>
    @if (error()) {
      <p class="mensaje-error">{{ error() }}</p>
    }
    <div class="dos-columnas">
      <section class="pila">
        <h2>Quién debe</h2>
        <ul class="lista">
          @for (d of deudores(); track d.clienteId) {
            <li class="fila entre">
              <span
                >{{ d.nombre }}<br /><a class="suave" [href]="'tel:' + d.telefono">{{
                  d.telefono
                }}</a>
                <span class="suave"> · {{ d.diasSinPagar }} días sin pagar</span></span
              >
              <span class="precio">{{ d.totalAdeudado | currency: 'MXN' : 'symbol-narrow' }}</span>
            </li>
          } @empty {
            <li class="suave">Nadie debe. 🎉</li>
          }
        </ul>
      </section>

      <section class="pila">
        <h2>Ventas con saldo</h2>
        <ul class="lista">
          @for (v of ventas(); track v.id) {
            <li class="pila">
              <div class="fila entre">
                <span
                  >#{{ v.id }} · {{ v.clienteNombre }}
                  <span class="suave">{{ v.creadoEn | date: 'dd/MM/yy' }}</span></span
                >
                <span
                  >Saldo <strong>{{ v.saldo | currency: 'MXN' : 'symbol-narrow' }}</strong></span
                >
              </div>
              @if (ventaAbierta === v.id) {
                <form class="fila" (ngSubmit)="abonar(v)">
                  <input
                    name="monto"
                    type="number"
                    min="0.01"
                    step="0.01"
                    [(ngModel)]="monto"
                    placeholder="Monto"
                    style="width: 7rem"
                    required
                  />
                  <select name="metodo" [(ngModel)]="metodo" style="width: auto">
                    <option value="TRANSFERENCIA">Transferencia</option>
                    <option value="EFECTIVO">Efectivo</option>
                  </select>
                  <input
                    name="referencia"
                    [(ngModel)]="referencia"
                    placeholder="Referencia (opcional)"
                    style="flex: 1; min-width: 8rem"
                  />
                  <button class="btn" [disabled]="!monto">Guardar</button>
                </form>
              } @else {
                <button class="btn btn-sec" (click)="ventaAbierta = v.id">Registrar abono</button>
              }
            </li>
          } @empty {
            <li class="suave">No hay ventas pendientes de pago.</li>
          }
        </ul>
      </section>
    </div>
  `,
})
export class Cobranza {
  private api = inject(ApiService);

  deudores = signal<Deudor[]>([]);
  ventas = signal<Venta[]>([]);
  error = signal('');

  ventaAbierta: number | null = null;
  monto: number | null = null;
  metodo: MetodoPago = 'TRANSFERENCIA';
  referencia = '';

  constructor() {
    this.cargar();
  }

  cargar() {
    this.api.deudores().subscribe((lista) => this.deudores.set(lista));
    this.api.ventasPendientes().subscribe({
      next: (lista) => this.ventas.set(lista),
      error: (e) => this.error.set(mensajeDeError(e)),
    });
  }

  abonar(venta: Venta) {
    this.error.set('');
    // El API recibe montos como string decimal (ver docs/tecnico/api.md).
    const abono = {
      monto: Number(this.monto).toFixed(2),
      metodo: this.metodo,
      referencia: this.referencia || undefined,
    };
    this.api.registrarAbono(venta.id, abono).subscribe({
      next: () => {
        this.ventaAbierta = null;
        this.monto = null;
        this.referencia = '';
        this.cargar();
      },
      error: (e) => this.error.set(mensajeDeError(e)),
    });
  }
}
