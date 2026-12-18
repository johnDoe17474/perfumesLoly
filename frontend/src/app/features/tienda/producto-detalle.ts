import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { CarritoService } from '../../core/carrito.service';
import { mensajeDeError } from '../../core/errores';
import { colorDeFamilia } from '../../core/familias';
import { ProductoPublico } from '../../core/modelos';
import { Galeria } from './galeria';

/**
 * Ficha olfativa de un perfume + "Quiero olerlo".
 * Como el cliente no puede oler en línea, la ficha y la solicitud de prueba son la clave de la venta.
 */
@Component({
  selector: 'app-producto-detalle',
  imports: [RouterLink, FormsModule, CurrencyPipe, Galeria],
  template: `
    @if (producto(); as p) {
      <nav class="suave ruta" aria-label="Ruta">
        <a routerLink="/" fragment="catalogo" class="suave">Perfumes</a>
        @if (p.familiaOlfativa) {
          / {{ p.familiaOlfativa }}
        }
        / {{ p.nombre }}
      </nav>

      <div class="ficha-producto">
        <app-galeria
          class="galeria"
          [imagenes]="fotos()"
          [nombre]="p.nombre"
          [color]="colores().color"
          [fondo]="colores().claro"
        />

        <div class="info">
          <div>
            <span class="suave">{{ p.marca }}</span>
            <h1>{{ p.nombre }}</h1>
            <span
              >{{ p.tipo === 'DECANT' ? 'Decant' : 'Original' }}, {{ p.presentacionMl }} ml</span
            >
            <p class="precio-grande">{{ p.precio | currency: 'MXN' : 'symbol-narrow' }}</p>
            @if (!p.disponible) {
              <span class="chip chip-peligro">Agotado por ahora</span>
            }
          </div>

          <div class="acciones">
            <button
              class="btn"
              type="button"
              [disabled]="!p.disponible"
              (click)="agregarAlCarrito(p)"
            >
              Agregar al carrito
            </button>
            <a class="btn btn-sec" [routerLink]="[]" fragment="olerlo">Quiero olerlo primero</a>
          </div>
          @if (agregado()) {
            <p class="mensaje-exito agregado" role="status">
              Se agregó a tu carrito. <a routerLink="/carrito">Ver carrito y pagar</a>
            </p>
          }

          @if (p.descripcion) {
            <p class="descripcion">{{ p.descripcion }}</p>
          }

          @if (tieneFicha()) {
            <section class="como-huele" aria-labelledby="titulo-ficha">
              <h2 id="titulo-ficha">Cómo huele</h2>
              <dl class="ficha">
                @if (p.familiaOlfativa) {
                  <dt>Familia</dt>
                  <dd class="familia">
                    <span class="punto" [style.--familia]="colores().color"></span
                    ><strong>{{ p.familiaOlfativa }}</strong>
                  </dd>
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
          }

          <section id="olerlo" class="olerlo" [style.background]="colores().claro">
            <h2>Quiero olerlo</h2>
            @if (enviado()) {
              <p class="mensaje-exito">Listo. Te contactaremos para llevarte una muestra.</p>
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
      </div>
    } @else if (error()) {
      <p class="mensaje-error">{{ error() }}</p>
    }
  `,
  styles: `
    .ruta {
      margin-bottom: 1.25rem;
    }
    .ficha-producto {
      display: flex;
      flex-wrap: wrap;
      gap: 2rem 3rem;
      align-items: flex-start;
    }
    .galeria {
      flex: 999 1 480px;
      min-width: 0;
    }
    .info {
      flex: 1 1 320px;
      max-width: 460px;
      display: flex;
      flex-direction: column;
      gap: 1.25rem;
    }
    .info h1 {
      margin: 0.2rem 0 0.4rem;
    }
    .acciones {
      display: grid;
      gap: 0.6rem;
    }
    .agregado {
      margin: 0;
    }
    .precio-grande {
      margin: 0.75rem 0 0;
      font-size: 1.5rem;
      font-weight: 700;
    }
    .descripcion {
      margin: 0;
      line-height: 1.55;
    }
    .como-huele {
      border-top: 1px solid var(--borde);
      padding-top: 1.1rem;
    }
    .ficha {
      display: grid;
      grid-template-columns: max-content 1fr;
      gap: 0.6rem 1.25rem;
      margin: 0;
    }
    dt {
      color: var(--suave);
    }
    dd {
      margin: 0;
    }
    .familia {
      display: flex;
      align-items: center;
      gap: 0.5rem;
    }
    .olerlo {
      padding: 1.5rem;
    }
    .olerlo h2 {
      margin-bottom: 0.5rem;
    }
    .olerlo p {
      margin: 0;
    }
  `,
})
export class ProductoDetalle implements OnInit {
  private api = inject(ApiService);
  private carrito = inject(CarritoService);

  /** Llega desde la ruta /producto/:id gracias a withComponentInputBinding(). */
  id = input.required<string>();

  producto = signal<ProductoPublico | null>(null);
  /** Colores de la familia olfativa: tiñen la foto y el bloque "Quiero olerlo". */
  colores = computed(() => colorDeFamilia(this.producto()?.familiaOlfativa));
  /** Fotos de la galería; si el backend aún no manda "imagenes", se usa la foto única. */
  fotos = computed(() => {
    const p = this.producto();
    if (!p) return [];
    return p.imagenes ?? (p.imagenUrl ? [p.imagenUrl] : []);
  });
  /** "Cómo huele" solo se muestra si el producto tiene al menos un dato de su ficha olfativa. */
  tieneFicha = computed(() => {
    const p = this.producto();
    return !!(p && (p.familiaOlfativa || p.ocasion || p.temporada));
  });
  error = signal('');
  enviado = signal(false);
  agregado = signal(false);
  nombre = '';
  telefono = '';
  notas = '';

  ngOnInit() {
    this.api.productoPublico(Number(this.id())).subscribe({
      next: (p) => this.producto.set(p),
      error: (e) => this.error.set(mensajeDeError(e)),
    });
  }

  agregarAlCarrito(p: ProductoPublico) {
    this.carrito.agregar(p);
    this.agregado.set(true);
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
