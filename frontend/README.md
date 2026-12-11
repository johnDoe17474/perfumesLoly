# Frontend — Angular PWA

Una sola app para web y celular: tienda pública (`/`) y panel interno (`/panel`).
Arquitectura y reglas: [`docs/tecnico/arquitectura.md`](../docs/tecnico/arquitectura.md).

## Comandos

```bash
npm install
npm start          # http://localhost:4200 (con datos de ejemplo)
npm test           # pruebas (Vitest)
npm run build      # producción en dist/ (incluye service worker de la PWA)
```

## Datos de ejemplo (mock)

En desarrollo `src/environments/environment.development.ts` tiene `usarMock: true`: la app responde con datos
en memoria (`src/app/core/mock.interceptor.ts`) y cualquier correo/contraseña entra al panel como ADMIN.
Para usar el backend real en `http://localhost:8080`, pon `usarMock: false`.

## Estructura

```
src/app/
├── core/            # api.service (un método por endpoint), auth, interceptores, guards, modelos
└── features/
    ├── tienda/      # catalogo, producto-detalle (ficha olfativa + "Quiero olerlo")
    └── panel/       # login, inicio (alertas), nueva-venta, cobranza, clientes, productos (solo ADMIN)
```

- Componentes *standalone* con plantilla en el mismo archivo y estado en `signal()`.
- Formularios con `ngModel` (template-driven): lo más fácil de leer para empezar.
- Estilos globales en `src/styles.css`; la paleta está en variables CSS para cambiarla cuando exista la marca.

## Pendiente (siguientes PRs)

Carrito y checkout con Mercado Pago, quiz, cancelación de ventas/abonos, ajustes y muestras de inventario,
historial por cliente, gestión de solicitudes de prueba y de usuarios.
