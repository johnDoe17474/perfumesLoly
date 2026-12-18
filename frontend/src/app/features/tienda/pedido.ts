import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { CarritoService } from '../../core/carrito.service';
import { mensajeDeError } from '../../core/errores';
import { EstadoPedido } from '../../core/modelos';

/**
 * Página a la que Mercado Pago regresa al cliente: /pedido/{id}?payment_id=...&status=...
 * El "status" de la URL NO se usa para decidir nada (cualquiera puede escribirlo): se le pregunta el
 * estado real al backend, que a su vez lo verifica con la API de Mercado Pago.
 */
@Component({
  selector: 'app-pedido',
  imports: [RouterLink, CurrencyPipe],
  template: `
    <section class="pedido">
      @if (pedido(); as p) {
        <span class="suave">Pedido #{{ p.pedidoId }}</span>
        @switch (resultado()) {
          @case ('pagado') {
            <h1>¡Gracias por tu compra!</h1>
            <p>
              Recibimos tu pago de {{ p.total | currency: 'MXN' : 'symbol-narrow' }}. Te llamaremos
              para coordinar la entrega.
            </p>
          }
          @case ('en-proceso') {
            <h1>Tu pago está en proceso</h1>
            <p>
              Mercado Pago aún lo está revisando (pasa con pagos en efectivo o algunas tarjetas). Te
              avisaremos en cuanto se confirme.
            </p>
            <button class="btn btn-sec" type="button" (click)="consultar()">
              Actualizar estado
            </button>
          }
          @case ('rechazado') {
            <h1>No se completó el pago</h1>
            <p>
              Mercado Pago no aprobó el pago. Tu carrito sigue guardado: puedes intentar otra vez.
            </p>
            <a class="btn" routerLink="/carrito">Volver al carrito</a>
          }
          @case ('cancelado') {
            <h1>Este pedido fue cancelado</h1>
            <a class="btn" routerLink="/">Ver perfumes</a>
          }
          @default {
            <h1>Aún no recibimos tu pago</h1>
            <p>Si ya pagaste, espera unos segundos y actualiza. Tu carrito sigue guardado.</p>
            <div class="fila">
              <button class="btn btn-sec" type="button" (click)="consultar()">
                Actualizar estado
              </button>
              <a class="btn" routerLink="/carrito">Volver al carrito</a>
            </div>
          }
        }
      } @else if (error()) {
        <p class="mensaje-error">{{ error() }}</p>
      } @else {
        <p class="suave">Revisando tu pago…</p>
      }
    </section>
  `,
  styles: `
    .pedido {
      max-width: 640px;
      display: grid;
      gap: 1rem;
      justify-items: start;
    }
    .pedido h1,
    .pedido p {
      margin: 0;
    }
  `,
})
export class Pedido implements OnInit {
  private api = inject(ApiService);
  private carrito = inject(CarritoService);
  private ruta = inject(ActivatedRoute);

  /** Llega desde la ruta /pedido/:id. */
  id = input.required<string>();

  pedido = signal<EstadoPedido | null>(null);
  error = signal('');

  /** Traduce el estado de la venta y del último pago a lo que ve el cliente. */
  resultado = computed(() => {
    const p = this.pedido();
    if (!p) return null;
    if (p.estado === 'PAGADA') return 'pagado';
    if (p.estado === 'CANCELADA') return 'cancelado';
    if (p.estadoPago === 'pending' || p.estadoPago === 'in_process') return 'en-proceso';
    if (p.estadoPago === 'rejected' || p.estadoPago === 'cancelled') return 'rechazado';
    return 'sin-pago';
  });

  ngOnInit() {
    this.consultar();
  }

  consultar() {
    // Mercado Pago agrega payment_id a la URL; si el cliente abandonó el pago, llega como "null".
    const pagoId = this.ruta.snapshot.queryParamMap.get('payment_id');
    this.api.estadoPedido(Number(this.id()), /^\d+$/.test(pagoId ?? '') ? pagoId : null).subscribe({
      next: (p) => {
        this.pedido.set(p);
        if (p.estado === 'PAGADA') this.carrito.vaciar(); // ya se compró: el carrito se limpia
      },
      error: (e) => this.error.set(mensajeDeError(e)),
    });
  }
}
