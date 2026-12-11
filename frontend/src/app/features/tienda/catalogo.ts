import { CurrencyPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { mensajeDeError } from '../../core/errores';
import { ProductoPublico } from '../../core/modelos';

/** Catálogo público: lo que ve cualquier visitante. */
@Component({
  selector: 'app-catalogo',
  imports: [RouterLink, FormsModule, CurrencyPipe],
  template: `
    <section class="pila">
      <h1>Catálogo</h1>
      <form class="fila" (ngSubmit)="buscar()">
        <input
          name="texto"
          [(ngModel)]="texto"
          placeholder="Buscar por nombre o marca"
          style="flex: 1"
        />
        <button class="btn">Buscar</button>
      </form>

      @if (error()) {
        <p class="mensaje-error">{{ error() }}</p>
      }

      <div class="rejilla">
        @for (p of productos(); track p.id) {
          <a class="tarjeta producto" [routerLink]="['/producto', p.id]">
            <div class="foto">
              @if (p.imagenUrl) {
                <img [src]="p.imagenUrl" [alt]="p.nombre" />
              } @else {
                <span>{{ p.nombre[0] }}</span>
              }
            </div>
            <span class="suave">{{ p.marca }} · {{ p.presentacionMl }} ml</span>
            <strong>{{ p.nombre }}</strong>
            <div class="fila entre">
              <span class="precio">{{ p.precio | currency: 'MXN' : 'symbol-narrow' }}</span>
              @if (p.tipo === 'DECANT') {
                <span class="chip">Decant</span>
              }
              @if (!p.disponible) {
                <span class="chip chip-peligro">Agotado</span>
              }
            </div>
          </a>
        } @empty {
          @if (!cargando()) {
            <p class="suave">No encontramos perfumes con esa búsqueda.</p>
          }
        }
      </div>
    </section>
  `,
  styles: `
    .producto {
      display: grid;
      gap: 0.35rem;
      text-decoration: none;
      color: inherit;
    }
    .producto:hover {
      border-color: var(--acento);
    }
    .foto {
      aspect-ratio: 1;
      border-radius: 8px;
      background: var(--fondo);
      overflow: hidden;
      display: grid;
      place-items: center;
      font-family: Georgia, serif;
      font-size: 2.5rem;
      color: var(--borde);
    }
    .foto img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
  `,
})
export class Catalogo {
  private api = inject(ApiService);

  texto = '';
  productos = signal<ProductoPublico[]>([]);
  cargando = signal(true);
  error = signal('');

  constructor() {
    this.buscar();
  }

  buscar() {
    this.cargando.set(true);
    this.api.catalogo(this.texto.trim()).subscribe({
      next: (lista) => {
        this.productos.set(lista);
        this.error.set('');
        this.cargando.set(false);
      },
      error: (e) => {
        this.error.set(mensajeDeError(e));
        this.cargando.set(false);
      },
    });
  }
}
