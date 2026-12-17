import { Component, input, model } from '@angular/core';

/**
 * Selector de catálogo con botones tipo "pastilla" (ADR-015).
 * Con `multiple` se pueden marcar varias opciones (ocasión, temporada); sin él, solo una (familia)
 * y volver a tocar la marcada la quita.
 */
@Component({
  selector: 'app-selector-opciones',
  template: `
    <fieldset>
      <legend>{{ titulo() }}</legend>
      <div class="opciones">
        @for (o of opciones(); track o) {
          <button
            type="button"
            class="opcion"
            [class.marcada]="elegidas().includes(o)"
            [attr.aria-pressed]="elegidas().includes(o)"
            (click)="alternar(o)"
          >
            {{ o }}
          </button>
        }
      </div>
    </fieldset>
  `,
  styles: `
    fieldset {
      border: 0;
      padding: 0;
      margin: 0;
    }
    legend {
      font-weight: 600;
      margin-bottom: 0.4rem;
    }
    .opciones {
      display: flex;
      flex-wrap: wrap;
      gap: 0.4rem;
    }
    .opcion {
      border: 1px solid #c8c8c4;
      background: #fff;
      color: inherit;
      border-radius: 999px;
      padding: 0.4rem 0.85rem;
      font: inherit;
      font-size: 0.9rem;
      cursor: pointer;
    }
    .opcion:hover {
      border-color: #111;
    }
    .opcion.marcada {
      background: #111;
      border-color: #111;
      color: #fff;
    }
  `,
})
export class SelectorOpciones {
  titulo = input.required<string>();
  opciones = input<string[]>([]);
  multiple = input(false);
  elegidas = model<string[]>([]);

  alternar(opcion: string) {
    const actuales = this.elegidas();
    if (actuales.includes(opcion)) {
      this.elegidas.set(actuales.filter((o) => o !== opcion));
    } else if (this.multiple()) {
      // Se guardan en el orden del catálogo, no en el orden en que se tocaron.
      this.elegidas.set(this.opciones().filter((o) => o === opcion || actuales.includes(o)));
    } else {
      this.elegidas.set([opcion]);
    }
  }
}
