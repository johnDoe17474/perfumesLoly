import { Component, model } from '@angular/core';
import { FormsModule } from '@angular/forms';

/** Máximo de fotos por producto; debe coincidir con ProductoDtos.MAX_IMAGENES del backend. */
const MAX_FOTOS = 10;

/**
 * Editor de la galería de un producto (ADR-014): agregar fotos por enlace, cambiar su orden y quitarlas.
 * La primera foto es la principal (la que sale en el catálogo).
 * Por ahora se pegan enlaces: dónde guardar archivos subidos desde el celular sigue pendiente de decidir.
 */
@Component({
  selector: 'app-editor-fotos',
  imports: [FormsModule],
  template: `
    <fieldset class="pila">
      <legend>Fotos ({{ fotos().length }} de {{ max }})</legend>
      @if (fotos().length === 0) {
        <p class="suave">Sin fotos: en la tienda se dibuja un frasco del color de su familia.</p>
      }
      <ol class="fotos">
        @for (url of fotos(); track url; let i = $index; let ultima = $last) {
          <li>
            <img [src]="url" alt="" />
            <span class="suave datos">
              {{ i === 0 ? 'Principal' : 'Foto ' + (i + 1) }}
            </span>
            <span class="acciones">
              <button
                type="button"
                class="btn btn-sec"
                [disabled]="i === 0"
                (click)="mover(i, -1)"
                [attr.aria-label]="'Subir foto ' + (i + 1)"
              >
                ↑
              </button>
              <button
                type="button"
                class="btn btn-sec"
                [disabled]="ultima"
                (click)="mover(i, 1)"
                [attr.aria-label]="'Bajar foto ' + (i + 1)"
              >
                ↓
              </button>
              <button
                type="button"
                class="btn btn-sec"
                (click)="quitar(i)"
                [attr.aria-label]="'Quitar foto ' + (i + 1)"
              >
                Quitar
              </button>
            </span>
          </li>
        }
      </ol>
      @if (fotos().length < max) {
        <div class="fila agregar">
          <label class="enlace">
            Enlace de la foto
            <input
              name="nuevaFoto"
              type="url"
              [(ngModel)]="nueva"
              placeholder="https://..."
              (keydown.enter)="$event.preventDefault(); agregar()"
            />
          </label>
          <button type="button" class="btn btn-sec" (click)="agregar()">Agregar foto</button>
        </div>
      }
    </fieldset>
  `,
  styles: `
    fieldset {
      border: 0;
      padding: 0;
      margin: 0;
    }
    legend {
      font-weight: 700;
      padding: 0 0 0.25rem;
    }
    .fotos {
      list-style: none;
      margin: 0;
      padding: 0;
      display: grid;
      gap: 0.5rem;
    }
    .fotos li {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      flex-wrap: wrap;
    }
    .fotos img {
      width: 56px;
      height: 56px;
      object-fit: contain;
      border: 1px solid var(--borde);
      border-radius: 8px;
      background: #fff;
    }
    .datos {
      flex: 1;
    }
    .acciones {
      display: flex;
      gap: 0.35rem;
    }
    .acciones .btn {
      padding: 0.5rem 0.8rem;
    }
    .agregar {
      align-items: flex-end;
    }
    .enlace {
      flex: 1;
      min-width: 200px;
    }
  `,
})
export class EditorFotos {
  /** Lista de enlaces en orden; se enlaza con [(fotos)] desde el formulario del producto. */
  fotos = model<string[]>([]);
  protected readonly max = MAX_FOTOS;
  nueva = '';

  agregar() {
    const url = this.nueva.trim();
    if (!url || this.fotos().includes(url) || this.fotos().length >= MAX_FOTOS) return;
    this.fotos.set([...this.fotos(), url]);
    this.nueva = '';
  }

  quitar(i: number) {
    this.fotos.set(this.fotos().filter((_, j) => j !== i));
  }

  /** Intercambia la foto i con su vecina (paso -1 = arriba, +1 = abajo). */
  mover(i: number, paso: number) {
    const lista = [...this.fotos()];
    [lista[i], lista[i + paso]] = [lista[i + paso], lista[i]];
    this.fotos.set(lista);
  }
}
