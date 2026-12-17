import { Component, ElementRef, computed, input, signal, viewChild } from '@angular/core';
import { Frasco } from './frasco';

/**
 * Galería de fotos de la ficha (ADR-014): foto grande, miniaturas y lupa.
 * - Computadora: al pasar el cursor, la foto se amplía en el punto donde está el cursor (lupa).
 * - Cualquier pantalla: al tocar o hacer clic se abre a pantalla completa; ahí un toque acerca o aleja
 *   y con el dedo se recorre la foto ampliada.
 * Si el producto no tiene fotos se dibuja el frasco con el color de su familia.
 */
@Component({
  selector: 'app-galeria',
  imports: [Frasco],
  template: `
    @if (imagenes().length === 0) {
      <div class="principal" [style.background]="fondo()">
        <app-frasco class="frasco" [color]="color()" />
      </div>
    } @else {
      <div class="galeria">
        @if (imagenes().length > 1) {
          <div class="miniaturas" role="group" aria-label="Fotos">
            @for (url of imagenes(); track url; let i = $index) {
              <button
                type="button"
                class="miniatura"
                [class.activa]="i === actual()"
                [attr.aria-label]="'Ver foto ' + (i + 1) + ' de ' + imagenes().length"
                [attr.aria-pressed]="i === actual()"
                (click)="actual.set(i)"
                (mouseenter)="actual.set(i)"
              >
                <img [src]="url" alt="" />
              </button>
            }
          </div>
        }

        <button
          type="button"
          class="principal con-lupa"
          [attr.aria-label]="'Ampliar foto de ' + nombre()"
          (mousemove)="moverLupa($event)"
          (mouseleave)="lupa.set(null)"
          (click)="abrirVisor()"
        >
          <img
            [src]="imagenActual()"
            [alt]="nombre()"
            [style.transform-origin]="lupa() ?? 'center'"
            [class.ampliada]="lupa() !== null"
          />
          <span class="pista" aria-hidden="true">
            <svg
              width="16"
              height="16"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
            >
              <circle cx="11" cy="11" r="7" />
              <path d="M20 20l-4-4M11 8v6M8 11h6" />
            </svg>
            <span class="solo-cursor">Pasa el cursor para ver de cerca</span>
            <span class="solo-tactil">Toca para ampliar</span>
          </span>
        </button>
      </div>

      <dialog
        #dialogo
        class="visor"
        (close)="zoomVisor.set(false)"
        [attr.aria-label]="'Fotos de ' + nombre()"
      >
        <div class="visor-barra">
          <span>{{ actual() + 1 }} / {{ imagenes().length }}</span>
          <button type="button" class="btn btn-sec cerrar" (click)="dialogo.close()">Cerrar</button>
        </div>
        <div class="visor-foto" [class.acercada]="zoomVisor()">
          <img
            [src]="imagenActual()"
            [alt]="nombre()"
            (click)="zoomVisor.set(!zoomVisor())"
            [attr.title]="zoomVisor() ? 'Toca para alejar' : 'Toca para acercar'"
          />
        </div>
        @if (imagenes().length > 1) {
          <div class="visor-flechas">
            <button type="button" class="btn btn-sec" (click)="mover(-1)">Anterior</button>
            <button type="button" class="btn btn-sec" (click)="mover(1)">Siguiente</button>
          </div>
        }
      </dialog>
    }
  `,
  styles: `
    :host {
      display: block;
      min-width: 0;
    }
    .galeria {
      display: flex;
      flex-direction: column-reverse;
      gap: 0.75rem;
    }
    .principal {
      position: relative;
      width: 100%;
      aspect-ratio: 1;
      max-height: 640px;
      border: 0;
      padding: 0;
      background: #fff;
      display: grid;
      place-items: center;
      overflow: hidden;
    }
    .con-lupa {
      cursor: zoom-in;
    }
    /* Posición absoluta: así la foto siempre cabe en el recuadro, sea cual sea su
       proporción. Con height: 100% a secas, una foto vertical se desbordaba y se cortaba. */
    .principal img {
      position: absolute;
      inset: 0;
      width: 100%;
      height: 100%;
      object-fit: contain;
      transition: transform 0.15s ease-out;
    }
    .principal img.ampliada {
      transform: scale(2.5);
    }
    .frasco {
      width: 34%;
    }
    .pista {
      position: absolute;
      z-index: 1;
      bottom: 0.75rem;
      left: 50%;
      translate: -50% 0;
      display: flex;
      align-items: center;
      gap: 0.4rem;
      background: rgb(255 255 255 / 0.9);
      border-radius: 999px;
      padding: 0.35rem 0.8rem;
      font-size: 0.8rem;
      color: var(--suave);
      white-space: nowrap;
    }
    .solo-cursor {
      display: none;
    }
    .miniaturas {
      display: flex;
      gap: 0.5rem;
      overflow-x: auto;
    }
    .miniatura {
      flex: none;
      width: 64px;
      height: 64px;
      padding: 4px;
      border: 1px solid var(--borde);
      border-radius: 8px;
      background: #fff;
      cursor: pointer;
    }
    .miniatura.activa {
      border: 2px solid var(--texto);
      padding: 3px;
    }
    .miniatura img {
      width: 100%;
      height: 100%;
      object-fit: contain;
    }

    /* Visor a pantalla completa */
    .visor {
      width: 100vw;
      height: 100dvh;
      max-width: none;
      max-height: none;
      margin: 0;
      padding: 0;
      border: 0;
      background: #fff;
    }
    .visor[open] {
      display: flex;
      flex-direction: column;
    }
    .visor::backdrop {
      background: #000;
    }
    .visor-barra,
    .visor-flechas {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 0.75rem;
      padding: 0.75rem 1rem;
    }
    .visor-flechas {
      justify-content: center;
    }
    .visor-foto {
      flex: 1;
      min-height: 0;
      overflow: hidden;
      display: grid;
      place-items: center;
    }
    .visor-foto img {
      max-width: 100%;
      max-height: 100%;
      object-fit: contain;
      cursor: zoom-in;
    }
    /* Acercada: la foto crece y el contenedor deja recorrerla con el dedo o la rueda */
    .visor-foto.acercada {
      overflow: auto;
      place-items: start;
    }
    .visor-foto.acercada img {
      max-width: none;
      max-height: none;
      width: 250%;
      cursor: zoom-out;
    }

    /* Solo en equipos con cursor (computadora) se usa la lupa al pasar el mouse */
    @media (hover: hover) and (pointer: fine) {
      .solo-cursor {
        display: inline;
      }
      .solo-tactil {
        display: none;
      }
    }
    @media (min-width: 720px) {
      .galeria {
        flex-direction: row;
        align-items: flex-start;
      }
      .miniaturas {
        flex-direction: column;
        overflow: visible;
      }
    }
    @media (prefers-reduced-motion: reduce) {
      .principal img {
        transition: none;
      }
    }
  `,
})
export class Galeria {
  imagenes = input<string[]>([]);
  nombre = input('');
  /** Colores de la familia: el frasco dibujado cuando no hay fotos. */
  color = input('#5c5c5c');
  fondo = input('#f3f3f1');

  actual = signal(0);
  /** Punto ("x% y%") donde se amplía la foto; null = sin lupa. */
  lupa = signal<string | null>(null);
  zoomVisor = signal(false);
  visor = viewChild<ElementRef<HTMLDialogElement>>('dialogo');

  imagenActual = computed(
    () => this.imagenes()[Math.min(this.actual(), this.imagenes().length - 1)],
  );

  /** Solo con mouse: en pantallas táctiles el "mousemove" sintético no debe activar la lupa. */
  moverLupa(evento: MouseEvent) {
    if (!matchMedia('(hover: hover) and (pointer: fine)').matches) return;
    const caja = (evento.currentTarget as HTMLElement).getBoundingClientRect();
    const x = ((evento.clientX - caja.left) / caja.width) * 100;
    const y = ((evento.clientY - caja.top) / caja.height) * 100;
    this.lupa.set(`${x}% ${y}%`);
  }

  abrirVisor() {
    this.lupa.set(null);
    this.visor()?.nativeElement.showModal();
  }

  /** Pasa a la foto anterior (-1) o siguiente (+1), dando la vuelta al llegar al final. */
  mover(paso: number) {
    const total = this.imagenes().length;
    this.actual.set((this.actual() + paso + total) % total);
    this.zoomVisor.set(false);
  }
}
