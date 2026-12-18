import { Routes } from '@angular/router';
import { adminGuard, sesionGuard } from './core/auth.guard';

// Cada pantalla se carga solo cuando se visita (loadComponent), así la tienda pública abre rápido.
export const routes: Routes = [
  // Tienda pública
  { path: '', loadComponent: () => import('./features/tienda/catalogo').then((m) => m.Catalogo) },
  {
    path: 'producto/:id',
    loadComponent: () =>
      import('./features/tienda/producto-detalle').then((m) => m.ProductoDetalle),
  },
  {
    path: 'carrito',
    loadComponent: () => import('./features/tienda/carrito').then((m) => m.Carrito),
  },
  // A esta página regresa Mercado Pago después del pago (back_urls).
  {
    path: 'pedido/:id',
    loadComponent: () => import('./features/tienda/pedido').then((m) => m.Pedido),
  },

  // Panel interno (VENDEDOR y ADMIN)
  {
    path: 'panel/login',
    loadComponent: () => import('./features/panel/login').then((m) => m.Login),
  },
  {
    path: 'panel',
    canActivate: [sesionGuard],
    loadComponent: () => import('./features/panel/panel-layout').then((m) => m.PanelLayout),
    children: [
      { path: '', loadComponent: () => import('./features/panel/inicio').then((m) => m.Inicio) },
      {
        path: 'venta',
        loadComponent: () => import('./features/panel/nueva-venta').then((m) => m.NuevaVenta),
      },
      {
        path: 'cobranza',
        loadComponent: () => import('./features/panel/cobranza').then((m) => m.Cobranza),
      },
      {
        path: 'clientes',
        loadComponent: () => import('./features/panel/clientes').then((m) => m.Clientes),
      },
      {
        path: 'productos',
        canActivate: [adminGuard],
        loadComponent: () => import('./features/panel/productos').then((m) => m.Productos),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
