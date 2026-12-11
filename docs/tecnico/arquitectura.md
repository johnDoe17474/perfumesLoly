# Arquitectura

Objetivo: una arquitectura **sencilla**, fácil de entender y de mantener por una persona que está aprendiendo.
Las razones de cada elección están en [decisiones](decisiones.md).

## 1. Vista general

```
┌──────────────────────────┐        HTTPS/JSON        ┌───────────────────────────┐       ┌──────────┐
│  Frontend Angular (PWA)  │  ───────────────────────▶ │ Backend Spring Boot (API) │ ────▶ │ MySQL 8  │
│  web + móvil, una app    │  ◀─────────────────────── │   /api/v1                 │       └──────────┘
└──────────────────────────┘                           └─────────────┬─────────────┘
                                                                     │ SDK Java + webhook
                                                                     ▼
                                                             ┌───────────────┐
                                                             │ Mercado Pago  │
                                                             └───────────────┘
```

- **Backend**: API REST versionada. No genera HTML ni contiene lógica de pantallas.
- **Frontend**: una sola aplicación Angular instalable (PWA) que sirve como tienda para clientes y como panel
  para vendedores y administradores. Diseño **mobile-first**.
- **Base de datos**: MySQL 8, esquema controlado solo con migraciones Flyway.

## 2. Stack

| Capa | Tecnología |
|---|---|
| Lenguaje backend | Java 21 |
| Framework | Spring Boot 3 (Web, Validation, Data JPA, Security) |
| Autenticación | JWT (solo usuarios internos) |
| Migraciones | Flyway |
| Build | Maven con wrapper (`./mvnw`) |
| Base de datos | MySQL 8 (local con Docker Compose) |
| Documentación API | OpenAPI (springdoc), disponible en `/swagger-ui` en desarrollo |
| Frontend | Angular (versión LTS vigente al iniciar) + Angular PWA |
| Pagos | Mercado Pago Checkout Pro (SDK Java + webhook) |
| CI | GitHub Actions (compilar, probar y revisar en cada PR) |
| App nativa (futuro) | Capacitor sobre la misma app Angular |

## 3. Estructura del repositorio (monorepo)

```
perfumesLoly/
├── CLAUDE.md               # reglas para agentes de IA
├── README.md               # instalación local
├── docs/                   # fuente de la verdad
├── backend/                # Spring Boot
├── frontend/               # Angular PWA
├── docker-compose.yml      # MySQL local
└── .github/workflows/      # CI
```

### Backend: organización por módulo de negocio

Cada módulo agrupa sus propias capas. Así un cambio de "ventas" queda dentro de `ventas/`.

```
backend/src/main/java/mx/perfumesloly/
├── PerfumesLolyApplication.java
├── comun/          # errores, utilidades, configuración compartida
├── seguridad/      # JWT, filtros, configuración de Spring Security
├── usuarios/
├── catalogo/       # productos y fichas olfativas
├── inventario/     # lotes y movimientos
├── clientes/
├── ventas/         # ventas, detalle, carrito/checkout
├── cobranza/       # abonos, saldos, deudores
├── pagos/          # integración Mercado Pago
├── pruebas/        # solicitudes "quiero olerlo"
└── alertas/
```

Dentro de cada módulo:
- `XxxController` — recibe la petición HTTP, valida el DTO y llama al servicio. Sin lógica de negocio.
- `XxxService` — reglas de negocio y transacciones (`@Transactional`).
- `XxxRepository` — acceso a datos (Spring Data JPA).
- `Xxx` (entidad) y `dto/` — los DTO son lo único que sale o entra por la API; nunca se exponen entidades.

> El nombre del paquete raíz (`mx.perfumesloly`) es una propuesta; se confirma al crear el proyecto.

### Frontend

```
frontend/src/app/
├── core/        # servicios globales: auth, interceptores HTTP, guards
├── shared/      # componentes y utilidades reutilizables
└── features/
    ├── tienda/      # catálogo, ficha, quiz, carrito, checkout (público)
    └── panel/       # ventas, cobranza, inventario, clientes, alertas (interno)
```

## 4. Seguridad

- Los clientes **no inician sesión**. Las rutas públicas solo exponen catálogo, carrito/checkout y "quiero olerlo".
- Usuarios internos inician sesión con correo y contraseña; reciben un **JWT** con su rol.
- Contraseñas con **BCrypt**.
- Autorización por rol en el backend (`@PreAuthorize` o reglas en `SecurityFilterChain`). El frontend oculta
  opciones según el rol, pero **la seguridad real está en el backend**.
- CORS limitado al dominio del frontend.
- Secretos (contraseña de BD, clave JWT, tokens de Mercado Pago) **solo por variables de entorno**. Nunca en el
  repositorio.
- El webhook de Mercado Pago valida la firma (`x-signature`) y luego consulta el pago en la API antes de
  cambiar cualquier estado.

**Provisional (ADR-011):** el token dura 12 horas (`JWT_DURACION_HORAS`) y no hay *refresh token*; al vencer se
vuelve a iniciar sesión. El primer ADMIN se crea al arrancar con `ADMIN_EMAIL` / `ADMIN_PASSWORD` si no hay usuarios.

## 5. Convenciones

- Código, nombres de clases y tablas en **español** sin acentos (`Venta`, `abono`, `fecha_creacion`), salvo términos
  técnicos estándar (`Controller`, `Service`, `Repository`, `DTO`).
- Dinero: `BigDecimal` en Java y `DECIMAL(10,2)` en MySQL. Nunca `double`.
- Fechas: `Instant`/`LocalDateTime` en Java guardadas en UTC; se muestran en hora de la Ciudad de México.
- Errores de API con un formato único (ver [API](api.md#formato-de-errores)).
- Pruebas: unitarias para servicios con reglas de negocio; de integración para endpoints clave. Las pruebas del
  backend usan H2 en modo MySQL con las mismas migraciones Flyway, para no necesitar Docker al correrlas.
- Comentarios donde ayuden a entender el *por qué* (el proyecto también es para aprender).

## 6. Calidad (CI)

En cada PR, GitHub Actions debe:
1. Compilar y ejecutar pruebas del backend (`./mvnw verify`).
2. Compilar, revisar estilo y probar el frontend (`npm ci`, `ng lint`, `ng test`, `ng build`).

Un PR con CI en rojo no se fusiona.

## 7. Despliegue

- Fase 1: hosting **gratuito**: Render (contenedor Docker con app + API) y TiDB Cloud Starter (MySQL compatible).
  Ver [despliegue.md](despliegue.md) y ADR-012.
- Fase 2: **VPS de Hostinger** con backend, frontend y MySQL.
- Configuración por perfiles de Spring (`local`, `prod`) y variables de entorno.
