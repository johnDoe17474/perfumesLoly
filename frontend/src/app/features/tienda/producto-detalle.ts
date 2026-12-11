import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { mensajeDeError } from '../../core/errores';
import { ProductoPublico } from '../../core/modelos';

/**
 * Ficha olfativa de un perfume + botón "Quiero olerlo".
 * Como el cliente no puede oler en línea, la ficha y la solicitud de prueba son la clave de la venta.
 */
@Component({
  selector: 'app-producto-detalle',
  imports: [RouterLink, FormsModule, CurrencyPipe],
  template: `
    <a routerLink="/" class="suave">← Volver al catálogo</a>
    @if (producto(); as p) {
      <div class="dos-columnas" style="margin-top: 1rem">
        <section class="tarjeta pila">
          <span class="suave"
            >{{ p.marca }} · {{ p.tipo === 'DECANT' ? 'Decant' : 'Original' }} ·
            {{ p.presentacionMl }} ml</span
          >
          <h1>{{ p.nombre }}</h1>
          <span class="precio">{{ p.precio | currency: 'MXN' : 'symbol-narrow' }}</span>
          @if (!p.disponible) {
            <span class="chip chip-peligro">Agotado por ahora</span>
          }
          @if (p.descripcion) {
            <p>{{ p.descripcion }}</p>
          }

          <dl class="ficha">
            @if (p.familiaOlfativa) {
              <dt>Familia</dt>
              <dd>{{ p.familiaOlfativa }}</dd>
            }
            @if (p.notasSalida) {
              <dt>Notas de salida</dt>
              <dd>{{ p.notasSalida }}</dd>
            }
            @if (p.notasCorazon) {
              <dt>Notas de corazón</dt>
              <dd>{{ p.notasCorazon }}</dd>
            }
            @if (p.notasFondo) {
              <dt>Notas de fondo</dt>
              <dd>{{ p.notasFondo }}</dd>
            }
            @if (p.similarA) {
              <dt>Similar a</dt>
              <dd>{{ p.similarA }}</dd>
            }
            @if (p.ocasion) {
              <dt>Ocasión</dt>
              <dd>{{ p.ocasion }}</dd>
            }
            @if (p.temporada) {
              <dt>Temporada</dt>
              <dd>{{ p.temporada }}</dd>
            }
          </dl>
        </section>

        <section class="tarjeta">
          <h2>Quiero olerlo</h2>
          @if (enviado()) {
            <p class="mensaje-exito">¡Listo! Te contactaremos para llevarte una muestra.</p>
          } @else {
            <form class="pila" (ngSubmit)="pedirPrueba(p.id)" #f="ngForm">
              <p class="suave">
                Déjanos tus datos y te llevamos una muestra para que lo pruebes en persona.
              </p>
              <label>Nombre <input name="nombre" [(ngModel)]="nombre" required /></label>
              <label
                >Teléfono (10 dígitos)
                <input
                  name="telefono"
                  [(ngModel)]="telefono"
                  required
                  pattern="\\d{10}"
                  inputmode="numeric"
              /></label>
              <label
                >Notas (opcional) <textarea name="notas" [(ngModel)]="notas" rows="2"></textarea>
              </label>
              @if (error()) {
                <p class="mensaje-error">{{ error() }}</p>
              }
              <button class="btn" [disabled]="f.invalid">Enviar solicitud</button>
            </form>
          }
        </section>
      </div>
    } @else if (error()) {
      <p class="mensaje-error">{{ error() }}</p>
    }
  `,
  styles: `
    .ficha {
      display: grid;
      grid-template-columns: max-content 1fr;
      gap: 0.4rem 1rem;
      margin: 0;
    }
    dt {
      color: var(--suave);
      font-size: 0.9rem;
    }
    dd {
      margin: 0;
    }
  `,
})
export class ProductoDetalle implements OnInit {
  private api = inject(ApiService);

  /** Llega desde la ruta /producto/:id gracias a withComponentInputBinding(). */
  id = input.required<string>();

  producto = signal<ProductoPublico | null>(null);
  error = signal('');
  enviado = signal(false);
  nombre = '';
  telefono = '';
  notas = '';

  ngOnInit() {
    this.api.productoPublico(Number(this.id())).subscribe({
      next: (p) => this.producto.set(p),
      error: (e) => this.error.set(mensajeDeError(e)),
    });
  }

  pedirPrueba(productoId: number) {
    const solicitud = {
      nombre: this.nombre,
      telefono: this.telefono,
      notas: this.notas,
      productoIds: [productoId],
    };
    this.api.pedirPrueba(solicitud).subscribe({
      next: () => this.enviado.set(true),
      error: (e) => this.error.set(mensajeDeError(e)),
    });
  }
}
