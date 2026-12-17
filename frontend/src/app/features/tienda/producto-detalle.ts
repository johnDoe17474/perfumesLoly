import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { mensajeDeError } from '../../core/errores';
import { colorDeFamilia } from '../../core/familias';
import { ProductoPublico } from '../../core/modelos';
import { Frasco } from './frasco';

/**
 * Ficha olfativa de un perfume + "Quiero olerlo".
 * Como el cliente no puede oler en línea, la ficha y la solicitud de prueba son la clave de la venta.
 */
@Component({
  selector: 'app-producto-detalle',
  imports: [RouterLink, FormsModule, CurrencyPipe, Frasco],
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
        <div class="galeria" [style.background]="colores().claro">
          @if (p.imagenUrl) {
            <img [src]="p.imagenUrl" [alt]="p.nombre" />
          } @else {
            <app-frasco class="frasco" [color]="colores().color" />
          }
        </div>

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

          <a class="btn btn-sec" [routerLink]="[]" fragment="olerlo">Quiero olerlo primero</a>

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
                @if (p.notasSalida) {
                  <dt>Al abrir</dt>
                  <dd>{{ p.notasSalida }}</dd>
                }
                @if (p.notasCorazon) {
                  <dt>Corazón</dt>
                  <dd>{{ p.notasCorazon }}</dd>
                }
                @if (p.notasFondo) {
                  <dt>Fondo</dt>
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
      aspect-ratio: 16 / 11;
      display: grid;
      place-items: center;
      overflow: hidden;
      padding: 2.5rem;
    }
    .galeria img {
      /* "contain" muestra la foto completa sin recortarla, y max-* evita agrandarla más que su tamaño real
         (agrandar una foto chica la pixela). "multiply" funde el fondo blanco de la foto con el tono del bloque. */
      max-width: 100%;
      max-height: 100%;
      object-fit: contain;
      mix-blend-mode: multiply;
    }
    .frasco {
      width: 30%;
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

  /** Llega desde la ruta /producto/:id gracias a withComponentInputBinding(). */
  id = input.required<string>();

  producto = signal<ProductoPublico | null>(null);
  /** Colores de la familia olfativa: tiñen la foto y el bloque "Quiero olerlo". */
  colores = computed(() => colorDeFamilia(this.producto()?.familiaOlfativa));
  /** "Cómo huele" solo se muestra si el producto tiene al menos un dato de su ficha olfativa. */
  tieneFicha = computed(() => {
    const p = this.producto();
    return !!(
      p &&
      (p.familiaOlfativa ||
        p.notasSalida ||
        p.notasCorazon ||
        p.notasFondo ||
        p.similarA ||
        p.ocasion ||
        p.temporada)
    );
  });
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
