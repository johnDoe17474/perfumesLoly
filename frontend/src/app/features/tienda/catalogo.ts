import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { mensajeDeError } from '../../core/errores';
import { colorDeFamilia, separarValores } from '../../core/familias';
import { ProductoPublico, TipoProducto } from '../../core/modelos';
import { Frasco } from './frasco';

/** Un grupo de casillas del panel de filtros (ej. "Ocasión": Día, Noche...). */
interface GrupoFiltro {
  clave: 'tipo' | 'familia' | 'ocasion' | 'temporada';
  titulo: string;
  opciones: { valor: string; etiqueta: string; color?: string }[];
}

type Orden = 'recomendados' | 'precio-asc' | 'precio-desc';

/** Primera palabra de la familia: "Amaderada aromática" se filtra junto con "Amaderada". */
function familiaBase(p: ProductoPublico): string {
  return p.familiaOlfativa?.trim().split(/\s+/)[0] ?? '';
}

/**
 * Portada y catálogo público: lo que ve cualquier visitante.
 * La búsqueda por texto la hace el backend; los filtros y el orden se aplican aquí sobre la lista recibida,
 * porque el catálogo de una tienda pequeña cabe completo en una página.
 */
@Component({
  selector: 'app-catalogo',
  imports: [RouterLink, FormsModule, CurrencyPipe, Frasco],
  template: `
    <section class="portada">
      <div class="portada-texto">
        <h1>Huélelo antes de comprarlo</h1>
        <p>
          Pide una muestra de cualquier perfume y te la llevamos para que lo pruebes en persona.
        </p>
        <a class="btn btn-claro" routerLink="/" fragment="catalogo">Ver perfumes</a>
      </div>
    </section>

    <section class="formas" aria-label="Compra a tu manera">
      <button type="button" class="forma" (click)="soloTipo('ORIGINAL')">
        <strong>Originales</strong>
        <span>Frascos completos, importados y sellados</span>
      </button>
      <button type="button" class="forma" (click)="soloTipo('DECANT')">
        <strong>Decants</strong>
        <span>Prueba un perfume en tamaño pequeño</span>
      </button>
    </section>

    <section id="catalogo" class="catalogo">
      <aside class="filtros" [class.abierto]="verFiltros()" aria-label="Filtros">
        <h2>Perfumes ({{ productos().length }})</h2>
        @for (g of grupos(); track g.clave) {
          @if (g.opciones.length > 0) {
            <fieldset>
              <legend>{{ g.titulo }}</legend>
              @for (o of g.opciones; track o.valor) {
                <label class="casilla">
                  <input
                    type="checkbox"
                    [checked]="estaMarcado(g.clave, o.valor)"
                    (change)="alternar(g.clave, o.valor)"
                  />
                  @if (o.color) {
                    <span class="punto" [style.--familia]="o.color"></span>
                  }
                  {{ o.etiqueta }}
                </label>
              }
            </fieldset>
          }
        }
        @if (hayFiltros()) {
          <button type="button" class="btn btn-sec" (click)="limpiarFiltros()">
            Quitar filtros
          </button>
        }
      </aside>

      <div class="resultados">
        <form class="fila" (ngSubmit)="buscar()" role="search">
          <label class="buscador">
            <span class="oculto">Buscar</span>
            <input name="texto" [(ngModel)]="texto" placeholder="Buscar por nombre o marca" />
          </label>
          <button class="btn">Buscar</button>
        </form>

        <div class="fila entre barra-resultados">
          <button
            type="button"
            class="btn btn-sec solo-celular"
            (click)="verFiltros.set(!verFiltros())"
          >
            {{ verFiltros() ? 'Ocultar filtros' : 'Filtrar' }}
          </button>
          <span class="suave">Mostrando {{ filtrados().length }} de {{ productos().length }}</span>
          <label class="fila orden">
            Ordenar
            <select name="orden" [ngModel]="orden()" (ngModelChange)="orden.set($event)">
              <option value="recomendados">Recomendados</option>
              <option value="precio-asc">Precio: menor a mayor</option>
              <option value="precio-desc">Precio: mayor a menor</option>
            </select>
          </label>
        </div>

        @if (error()) {
          <p class="mensaje-error">{{ error() }}</p>
        }

        <div class="rejilla">
          @for (p of filtrados(); track p.id) {
            <a class="producto" [routerLink]="['/producto', p.id]">
              <div class="foto" [style.background]="colorDeFamilia(p.familiaOlfativa).claro">
                @if (p.imagenUrl) {
                  <img [src]="p.imagenUrl" [alt]="p.nombre" />
                } @else {
                  <app-frasco class="frasco" [color]="colorDeFamilia(p.familiaOlfativa).color" />
                }
                @if (!p.disponible) {
                  <span class="chip chip-peligro etiqueta">Agotado</span>
                } @else if (p.tipo === 'DECANT') {
                  <span class="chip etiqueta">Decant</span>
                }
              </div>
              <strong>{{ p.nombre }}</strong>
              <span class="suave"
                >{{ p.marca }}, {{ p.tipo === 'DECANT' ? 'decant' : 'original' }}
                {{ p.presentacionMl }} ml</span
              >
              @if (p.familiaOlfativa) {
                <span class="suave fila familia">
                  <span
                    class="punto"
                    [style.--familia]="colorDeFamilia(p.familiaOlfativa).color"
                  ></span>
                  {{ p.familiaOlfativa }}
                </span>
              }
              <span class="precio">{{ p.precio | currency: 'MXN' : 'symbol-narrow' }}</span>
            </a>
          } @empty {
            @if (!cargando()) {
              <p class="suave">No encontramos perfumes con esa búsqueda o filtros.</p>
            }
          }
        </div>
      </div>
    </section>
  `,
  styles: `
    /* La portada ocupa todo el ancho aunque viva dentro de .contenedor */
    /* Foto de Unsplash (licencia libre, unsplash.com/photos/c8cdede054de) guardada en public/ para que funcione sin
       conexión. El degradado oscuro de abajo mantiene legible el texto blanco sobre cualquier parte de la foto. */
    .portada {
      margin: -1rem calc(50% - 50vw) 0;
      background:
        linear-gradient(to top, rgb(0 0 0 / 0.85), rgb(0 0 0 / 0.35) 85%),
        url('/portada.jpg') center 60% / cover,
        #1a1a1a;
      color: #fff;
      min-height: 420px;
      display: flex;
      align-items: flex-end;
    }
    .portada-texto {
      max-width: 1280px;
      width: 100%;
      margin: 0 auto;
      padding: 3rem 1rem;
    }
    .portada h1 {
      font-size: clamp(3.5rem, 9vw, 7.5rem);
      line-height: 0.95;
      max-width: 11ch;
      margin-bottom: 1.25rem;
    }
    .portada p {
      font-size: 1.15rem;
      line-height: 1.45;
      max-width: 32rem;
      margin: 0 0 1.75rem;
    }
    .btn-claro {
      background: #fff;
      color: #000;
      border-color: #fff;
    }
    .btn-claro:hover {
      background: #e9e9e6;
    }

    .formas {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
      gap: 0.75rem;
      margin: 3rem 0 0;
    }
    .forma {
      font: inherit;
      text-align: left;
      cursor: pointer;
      border: 0;
      background: var(--gris);
      padding: 1.75rem;
      min-height: 160px;
      display: flex;
      flex-direction: column;
      justify-content: flex-end;
      gap: 0.25rem;
    }
    .forma:hover {
      background: #e9e9e6;
    }
    .forma strong {
      font-family: var(--serif);
      font-weight: 400;
      font-size: 2.2rem;
    }
    .forma span {
      color: var(--suave);
    }

    .catalogo {
      display: flex;
      flex-wrap: wrap;
      gap: 2.5rem;
      margin-top: 3rem;
      align-items: flex-start;
    }
    .filtros {
      flex: 1 1 220px;
      max-width: 260px;
      display: none;
      flex-direction: column;
      gap: 1.25rem;
    }
    .filtros.abierto {
      display: flex;
      max-width: none;
    }
    fieldset {
      border: 0;
      border-top: 1px solid var(--borde);
      margin: 0;
      padding: 1rem 0 0;
      display: grid;
      gap: 0.6rem;
    }
    legend {
      font-weight: 700;
      padding: 0 0 0.5rem;
      float: left;
      width: 100%;
    }
    .casilla {
      display: flex;
      align-items: center;
      gap: 0.6rem;
      font-weight: 400;
      font-size: 0.95rem;
      cursor: pointer;
      min-height: 28px;
    }
    .resultados {
      flex: 999 1 560px;
      min-width: 0;
      display: grid;
      gap: 1.25rem;
    }
    .buscador {
      flex: 1;
    }
    .orden {
      font-weight: 600;
    }
    .orden select {
      width: auto;
    }
    .oculto {
      position: absolute;
      left: -9999px;
    }

    .producto {
      display: flex;
      flex-direction: column;
      gap: 0.2rem;
      text-decoration: none;
      color: inherit;
    }
    .foto {
      position: relative;
      aspect-ratio: 1;
      overflow: hidden;
      display: grid;
      place-items: center;
      padding: 8%;
      margin-bottom: 0.6rem;
    }
    .producto:hover .foto {
      filter: brightness(0.97);
    }
    .foto img {
      /* "contain" muestra la foto completa sin recortarla, y max-* evita agrandarla más que su tamaño real
         (agrandar una foto chica la pixela). "multiply" funde el fondo blanco de la foto con el tono del bloque. */
      max-width: 100%;
      max-height: 100%;
      object-fit: contain;
      mix-blend-mode: multiply;
    }
    .frasco {
      width: 44%;
    }
    .etiqueta {
      position: absolute;
      top: 0.6rem;
      left: 0.6rem;
    }
    .familia {
      gap: 0.4rem;
    }

    @media (min-width: 720px) {
      .portada {
        margin-top: -1.5rem;
        min-height: 520px;
      }
      .portada-texto {
        padding: 3.5rem 2.5rem;
      }
      .filtros {
        display: flex;
      }
      .filtros.abierto {
        max-width: 260px;
      }
      .solo-celular {
        display: none;
      }
    }
  `,
})
export class Catalogo {
  private api = inject(ApiService);
  protected colorDeFamilia = colorDeFamilia;

  texto = '';
  productos = signal<ProductoPublico[]>([]);
  cargando = signal(true);
  error = signal('');

  verFiltros = signal(false);
  orden = signal<Orden>('recomendados');
  /** Valores marcados por grupo de filtro. */
  marcados = signal<Record<GrupoFiltro['clave'], string[]>>({
    tipo: [],
    familia: [],
    ocasion: [],
    temporada: [],
  });

  /** Las opciones de los filtros salen de los productos que existen, así nunca hay filtros vacíos. */
  grupos = computed<GrupoFiltro[]>(() => {
    const lista = this.productos();
    const unicos = (valores: string[]) => [...new Set(valores)].sort();
    const familias = unicos(lista.map(familiaBase).filter((f) => f));
    return [
      {
        clave: 'tipo',
        titulo: 'Tipo',
        opciones: [
          { valor: 'ORIGINAL', etiqueta: 'Original' },
          { valor: 'DECANT', etiqueta: 'Decant' },
        ],
      },
      {
        clave: 'familia',
        titulo: 'Familia olfativa',
        opciones: familias.map((f) => ({ valor: f, etiqueta: f, color: colorDeFamilia(f).color })),
      },
      {
        clave: 'ocasion',
        titulo: 'Ocasión',
        opciones: unicos(lista.flatMap((p) => separarValores(p.ocasion))).map((v) => ({
          valor: v,
          etiqueta: v,
        })),
      },
      {
        clave: 'temporada',
        titulo: 'Temporada',
        opciones: unicos(lista.flatMap((p) => separarValores(p.temporada))).map((v) => ({
          valor: v,
          etiqueta: v,
        })),
      },
    ];
  });

  hayFiltros = computed(() => Object.values(this.marcados()).some((v) => v.length > 0));

  /** Un producto pasa si cumple cada grupo con algo marcado (dentro de un grupo basta una opción). */
  filtrados = computed(() => {
    const m = this.marcados();
    const cumple = (marcadas: string[], valores: string[]) =>
      marcadas.length === 0 || valores.some((v) => marcadas.includes(v));
    const lista = this.productos().filter(
      (p) =>
        cumple(m.tipo, [p.tipo]) &&
        cumple(m.familia, [familiaBase(p)]) &&
        cumple(m.ocasion, separarValores(p.ocasion)) &&
        cumple(m.temporada, separarValores(p.temporada)),
    );
    const orden = this.orden();
    if (orden === 'recomendados') return lista;
    const signo = orden === 'precio-asc' ? 1 : -1;
    return [...lista].sort((a, b) => signo * (Number(a.precio) - Number(b.precio)));
  });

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

  estaMarcado(clave: GrupoFiltro['clave'], valor: string) {
    return this.marcados()[clave].includes(valor);
  }

  alternar(clave: GrupoFiltro['clave'], valor: string) {
    this.marcados.update((m) => {
      const actuales = m[clave];
      const nuevos = actuales.includes(valor)
        ? actuales.filter((v) => v !== valor)
        : [...actuales, valor];
      return { ...m, [clave]: nuevos };
    });
  }

  limpiarFiltros() {
    this.marcados.set({ tipo: [], familia: [], ocasion: [], temporada: [] });
  }

  /** Atajo desde los bloques "Originales" / "Decants": deja solo ese tipo y baja al catálogo. */
  soloTipo(tipo: TipoProducto) {
    this.marcados.update((m) => ({ ...m, tipo: [tipo] }));
    const sinAnimacion = matchMedia('(prefers-reduced-motion: reduce)').matches;
    document
      .getElementById('catalogo')
      ?.scrollIntoView({ behavior: sinAnimacion ? 'auto' : 'smooth' });
  }
}
