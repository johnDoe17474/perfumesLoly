import { CurrencyPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { mensajeDeError } from '../../core/errores';
import { separarValores } from '../../core/familias';
import { Lote, OpcionesFicha, Producto } from '../../core/modelos';
import { EditorFotos } from './editor-fotos';
import { SelectorOpciones } from './selector-opciones';

const productoVacio = (): Partial<Producto> => ({ tipo: 'ORIGINAL', stockMinimo: 5 });
const hoy = () => new Date().toISOString().slice(0, 10);

/**
 * Inventario (solo ADMIN): productos con su ficha olfativa y entrada de lotes.
 * El stock no se edita a mano: solo sube registrando un lote (movimiento ENTRADA, ADR-006).
 */
@Component({
  selector: 'app-productos',
  imports: [FormsModule, CurrencyPipe, EditorFotos, SelectorOpciones],
  template: `
    <div class="fila entre">
      <h1>Inventario</h1>
      <button class="btn" (click)="editar(null)">+ Producto</button>
    </div>
    @if (error()) {
      <p class="mensaje-error">{{ error() }}</p>
    }

    <div class="dos-columnas">
      <ul class="lista">
        @for (p of productos(); track p.id) {
          <li class="pila">
            <div class="fila entre">
              <span
                ><strong>{{ p.nombre }}</strong>
                <span class="suave">{{ p.marca }} · {{ p.presentacionMl }} ml</span></span
              >
              <span class="precio">{{ p.precio | currency: 'MXN' : 'symbol-narrow' }}</span>
            </div>
            <div class="fila entre">
              <span class="chip" [class.chip-peligro]="p.stock <= p.stockMinimo"
                >Stock: {{ p.stock }}</span
              >
              <span class="fila">
                <button class="btn btn-sec" (click)="abrirLote(p)">+ Lote</button>
                <button class="btn btn-sec" (click)="editar(p)">Editar</button>
              </span>
            </div>
          </li>
        }
      </ul>

      @if (lote) {
        <form class="tarjeta pila" (ngSubmit)="guardarLote()">
          <h2>Entrada de lote</h2>
          <p class="suave">{{ nombreDe(lote.productoId) }}</p>
          <label
            >Cantidad
            <input name="cantidad" type="number" min="1" [(ngModel)]="lote.cantidad" required
          /></label>
          <label
            >Costo unitario
            <input
              name="costo"
              type="number"
              min="0"
              step="0.01"
              [(ngModel)]="lote.costoUnitario"
              required
          /></label>
          <label
            >Fecha de ingreso
            <input name="fecha" type="date" [(ngModel)]="lote.fechaIngreso" required
          /></label>
          <label>Notas <input name="notas" [(ngModel)]="lote.notas" /></label>
          <div class="fila">
            <button class="btn">Registrar</button>
            <button type="button" class="btn btn-sec" (click)="lote = null">Cancelar</button>
          </div>
        </form>
      } @else if (form) {
        <form class="tarjeta pila" (ngSubmit)="guardar()" #f="ngForm">
          <h2>{{ form.id ? 'Editar' : 'Nuevo' }} producto</h2>
          <label>Nombre <input name="nombre" [(ngModel)]="form.nombre" required /></label>
          <label>Marca <input name="marca" [(ngModel)]="form.marca" required /></label>
          <div class="fila">
            <label style="flex: 1"
              >Tipo
              <select name="tipo" [(ngModel)]="form.tipo">
                <option>ORIGINAL</option>
                <option>DECANT</option>
              </select>
            </label>
            <label style="flex: 1"
              >ml <input name="ml" type="number" min="1" [(ngModel)]="form.presentacionMl" required
            /></label>
          </div>
          <div class="fila">
            <label style="flex: 1"
              >Precio
              <input
                name="precio"
                type="number"
                min="0.01"
                step="0.01"
                [(ngModel)]="form.precio"
                required
            /></label>
            <label style="flex: 1"
              >Stock mínimo
              <input name="minimo" type="number" min="0" [(ngModel)]="form.stockMinimo"
            /></label>
          </div>
          <h3>Ficha olfativa</h3>
          <app-selector-opciones
            titulo="Familia"
            [opciones]="opciones().familias"
            [(elegidas)]="familia"
          />
          <app-selector-opciones
            titulo="Ocasión"
            [opciones]="opciones().ocasiones"
            [multiple]="true"
            [(elegidas)]="ocasiones"
          />
          <app-selector-opciones
            titulo="Temporada"
            [opciones]="opciones().temporadas"
            [multiple]="true"
            [(elegidas)]="temporadas"
          />
          <label
            >Descripción
            <textarea name="descripcion" [(ngModel)]="form.descripcion" rows="3"></textarea>
          </label>
          <app-editor-fotos [(fotos)]="fotos" />
          <div class="fila">
            <button class="btn" [disabled]="f.invalid">Guardar</button>
            <button type="button" class="btn btn-sec" (click)="form = null">Cancelar</button>
          </div>
        </form>
      }
    </div>
  `,
})
export class Productos {
  private api = inject(ApiService);

  productos = signal<Producto[]>([]);
  error = signal('');
  form: Partial<Producto> | null = null;
  /** Galería del producto en edición (se manda como "imagenes"). */
  fotos: string[] = [];
  /** Ficha olfativa elegida del catálogo (ADR-015). Familia es una sola; se usa lista por el selector. */
  familia: string[] = [];
  ocasiones: string[] = [];
  temporadas: string[] = [];
  opciones = signal<OpcionesFicha>({ familias: [], ocasiones: [], temporadas: [] });
  lote: Lote | null = null;

  constructor() {
    this.cargar();
    this.api.opcionesFicha().subscribe({
      next: (o) => this.opciones.set(o),
      error: (e) => this.error.set(mensajeDeError(e)),
    });
  }

  cargar() {
    this.api.productos().subscribe({
      next: (lista) => this.productos.set(lista),
      error: (e) => this.error.set(mensajeDeError(e)),
    });
  }

  nombreDe(id: number) {
    return this.productos().find((p) => p.id === id)?.nombre;
  }

  editar(p: Producto | null) {
    this.lote = null;
    this.form = p ? { ...p } : productoVacio();
    // Si el backend aún no manda "imagenes", se parte de la foto única.
    this.fotos = p?.imagenes ?? (p?.imagenUrl ? [p.imagenUrl] : []);
    this.familia = p?.familiaOlfativa ? [p.familiaOlfativa] : [];
    this.ocasiones = separarValores(p?.ocasion);
    this.temporadas = separarValores(p?.temporada);
  }

  abrirLote(p: Producto) {
    this.form = null;
    this.lote = { productoId: p.id, cantidad: 70, costoUnitario: '', fechaIngreso: hoy() };
  }

  guardar() {
    // Los inputs numéricos devuelven number; el API espera el precio como string decimal.
    // "imagenes" manda sobre "imagenUrl" en el backend (ADR-014), por eso imagenUrl no se envía.
    const { imagenUrl, ...datos } = this.form!;
    const producto = {
      ...datos,
      imagenes: this.fotos,
      // Ocasión y temporada viajan como texto separado por coma ("Día, Noche").
      familiaOlfativa: this.familia[0] ?? '',
      ocasion: this.ocasiones.join(', '),
      temporada: this.temporadas.join(', '),
      precio: Number(this.form!.precio).toFixed(2),
    };
    this.api.guardarProducto(producto).subscribe({
      next: () => this.terminar(),
      error: (e) => this.error.set(mensajeDeError(e)),
    });
  }

  guardarLote() {
    const lote = { ...this.lote!, costoUnitario: Number(this.lote!.costoUnitario).toFixed(2) };
    this.api.registrarLote(lote).subscribe({
      next: () => this.terminar(),
      error: (e) => this.error.set(mensajeDeError(e)),
    });
  }

  private terminar() {
    this.form = null;
    this.lote = null;
    this.error.set('');
    this.cargar();
  }
}
