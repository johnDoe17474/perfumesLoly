import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { mensajeDeError } from '../../core/errores';
import { Cliente, MetodoPago, Producto, TipoPago } from '../../core/modelos';

interface Renglon {
  producto: Producto;
  cantidad: number;
}

/**
 * Venta presencial (contado o crédito). El total que se ve aquí es solo informativo:
 * el backend vuelve a calcularlo con el precio vigente y valida el stock.
 */
@Component({
  selector: 'app-nueva-venta',
  imports: [FormsModule, CurrencyPipe, RouterLink],
  template: `
    <h1>Registrar venta</h1>
    <div class="dos-columnas">
      <section class="tarjeta pila">
        <label
          >Cliente
          <select name="cliente" [(ngModel)]="clienteId">
            <option [ngValue]="null" disabled>Elige un cliente</option>
            @for (c of clientes(); track c.id) {
              <option [ngValue]="c.id">{{ c.nombre }} · {{ c.telefono }}</option>
            }
          </select>
        </label>
        <a routerLink="/panel/clientes" class="suave">+ Nuevo cliente</a>

        <div class="fila">
          <select name="producto" [(ngModel)]="productoElegido" style="flex: 1">
            <option [ngValue]="null" disabled>Agregar perfume…</option>
            @for (p of productos(); track p.id) {
              <option [ngValue]="p" [disabled]="p.stock === 0">
                {{ p.nombre }} ({{ p.presentacionMl }} ml) · quedan {{ p.stock }}
              </option>
            }
          </select>
          <button class="btn btn-sec" (click)="agregar()" [disabled]="!productoElegido">
            Agregar
          </button>
        </div>

        <ul class="lista">
          @for (r of renglones(); track r.producto.id) {
            <li class="fila entre">
              <span>{{ r.producto.nombre }}</span>
              <span class="fila">
                <input
                  type="number"
                  min="1"
                  [max]="r.producto.stock"
                  [(ngModel)]="r.cantidad"
                  (ngModelChange)="refrescar()"
                  style="width: 4.5rem"
                />
                <button class="btn btn-sec" (click)="quitar(r)" aria-label="Quitar">✕</button>
              </span>
            </li>
          }
        </ul>
      </section>

      <section class="tarjeta pila">
        <label
          >Forma de pago
          <select name="tipoPago" [(ngModel)]="tipoPago">
            <option value="CONTADO">Contado</option>
            <option value="CREDITO">Crédito (queda a deber)</option>
          </select>
        </label>
        @if (tipoPago === 'CONTADO') {
          <label
            >Método
            <select name="metodo" [(ngModel)]="metodo">
              <option value="EFECTIVO">Efectivo</option>
              <option value="TRANSFERENCIA">Transferencia</option>
            </select>
          </label>
        }
        <div class="fila entre">
          <span>Total</span><strong>{{ total() | currency: 'MXN' : 'symbol-narrow' }}</strong>
        </div>
        @if (error()) {
          <p class="mensaje-error">{{ error() }}</p>
        }
        @if (exito()) {
          <p class="mensaje-exito">{{ exito() }}</p>
        }
        <button
          class="btn"
          (click)="registrar()"
          [disabled]="!clienteId || renglones().length === 0"
        >
          Registrar venta
        </button>
      </section>
    </div>
  `,
})
export class NuevaVenta {
  private api = inject(ApiService);

  clientes = signal<Cliente[]>([]);
  productos = signal<Producto[]>([]);
  renglones = signal<Renglon[]>([]);
  error = signal('');
  exito = signal('');

  clienteId: number | null = null;
  productoElegido: Producto | null = null;
  tipoPago: TipoPago = 'CONTADO';
  metodo: MetodoPago = 'EFECTIVO';

  total = computed(() =>
    this.renglones().reduce((suma, r) => suma + Number(r.producto.precio) * r.cantidad, 0),
  );

  constructor() {
    this.api.clientes().subscribe((lista) => this.clientes.set(lista));
    this.cargarProductos();
  }

  private cargarProductos() {
    this.api.productos().subscribe((lista) => this.productos.set(lista.filter((p) => p.activo)));
  }

  agregar() {
    const producto = this.productoElegido!;
    if (!this.renglones().some((r) => r.producto.id === producto.id)) {
      this.renglones.update((lista) => [...lista, { producto, cantidad: 1 }]);
    }
    this.productoElegido = null;
  }

  quitar(renglon: Renglon) {
    this.renglones.update((lista) => lista.filter((r) => r !== renglon));
  }

  /** La cantidad se edita "dentro" del arreglo; creamos uno nuevo para que el total se recalcule. */
  refrescar() {
    this.renglones.update((lista) => [...lista]);
  }

  registrar() {
    this.error.set('');
    this.api
      .registrarVenta({
        clienteId: this.clienteId!,
        tipoPago: this.tipoPago,
        metodoPago: this.tipoPago === 'CONTADO' ? this.metodo : undefined,
        items: this.renglones().map((r) => ({ productoId: r.producto.id, cantidad: r.cantidad })),
      })
      .subscribe({
        next: (venta) => {
          this.exito.set(`Venta #${venta.id} registrada.`);
          this.renglones.set([]);
          this.cargarProductos();
        },
        error: (e) => this.error.set(mensajeDeError(e)),
      });
  }
}
