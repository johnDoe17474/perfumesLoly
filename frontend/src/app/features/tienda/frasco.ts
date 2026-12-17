import { Component, input } from '@angular/core';

/**
 * Frasco dibujado que se muestra mientras el producto no tiene foto.
 * Se pinta con el color de su familia olfativa para que el catálogo no se vea vacío.
 */
@Component({
  selector: 'app-frasco',
  template: `
    <svg viewBox="0 0 120 160" aria-hidden="true">
      <rect x="48" y="6" width="24" height="20" rx="3" fill="#111" />
      <rect x="54" y="26" width="12" height="12" [attr.fill]="color()" opacity="0.55" />
      <rect x="20" y="38" width="80" height="114" rx="12" [attr.fill]="color()" />
      <rect x="34" y="78" width="52" height="30" rx="2" fill="#fff" opacity="0.9" />
    </svg>
  `,
  styles: `
    :host {
      display: block;
    }
    svg {
      display: block;
      width: 100%;
      height: auto;
    }
  `,
})
export class Frasco {
  color = input('#5c5c5c');
}
