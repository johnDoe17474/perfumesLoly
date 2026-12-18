# Perfumes Loly

Sistema de venta de perfumes: catálogo con fichas olfativas, carrito y pago con Mercado Pago, ventas a crédito
con abonos, inventario por lotes y alertas. Una sola aplicación web instalable (PWA) para computadora y celular.

📚 **Toda la documentación del proyecto empieza en [`docs/INDEX.md`](docs/INDEX.md).**

> Estado: backend v0.1 en `backend/` (API REST) y primera versión del frontend en [`frontend/`](frontend/README.md).
> Pagos con Mercado Pago y quiz aún no implementados.

## Requisitos para trabajar en local

| Herramienta | Versión | Para qué |
|---|---|---|
| [JDK](https://adoptium.net/) | 21 | Backend Spring Boot |
| [Docker Desktop](https://www.docker.com/products/docker-desktop/) | reciente | Levantar MySQL sin instalarlo (opcional si ya tienes MySQL 8) |
| MySQL | 8.x | Base de datos (vía Docker o instalación local) |
| [Node.js](https://nodejs.org/) | LTS | Frontend Angular |
| Angular CLI | la del proyecto | `npm install -g @angular/cli` |
| Git | reciente | Control de versiones |
| IDE | Spring Tool Suite, IntelliJ o VS Code | Desarrollo |
| Cliente de BD | Navicat, DBeaver, etc. | Ver y consultar la base de datos |

No hace falta instalar Maven: el proyecto traerá el *wrapper* (`./mvnw`).

## Puesta en marcha

```bash
# 1. Clonar
git clone https://github.com/johnDoe17474/perfumesLoly.git
cd perfumesLoly

# 2. Base de datos local (MySQL en Docker)
docker compose up -d

# 3. Backend (http://localhost:8080, Swagger en http://localhost:8080/swagger-ui)
cd backend
./mvnw spring-boot:run        # En Windows: mvnw.cmd spring-boot:run
./mvnw verify                 # Compilar y correr las pruebas (no necesita MySQL)

# 4. Frontend (http://localhost:4200)
cd ../frontend
npm install
npm start                     # con datos de ejemplo; ver frontend/README.md
```

Las credenciales locales (base de datos, clave JWT, token de prueba de Mercado Pago) se configuran con variables
de entorno o un archivo `.env` **que nunca se sube al repositorio**. Usa [`.env.example`](.env.example) como guía.

**Pagos con Mercado Pago en local:** con `MP_ACCESS_TOKEN` (credencial de prueba) el carrito cobra en el entorno de
pruebas de Mercado Pago. Paso a paso, cuentas y tarjetas de prueba: [docs/tecnico/mercado-pago.md](docs/tecnico/mercado-pago.md).

Sin variables, el perfil `local` usa valores de desarrollo: MySQL `loly` / `loly_local` (los de `docker-compose.yml`)
y crea el primer usuario ADMIN `admin@local.test` / `admin12345` si la base está vacía. **Cámbialos en producción**
(con `SPRING_PROFILES_ACTIVE=prod` no hay valores de desarrollo y `JWT_SECRET` es obligatorio).

En Spring Tool Suite: *File → Import → Existing Maven Projects* y elige la carpeta `backend/`. Con Navicat conéctate a
`localhost:3306`, base `perfumesloly`.

## Cómo se trabaja

Ver [agentes y flujo de trabajo](docs/proceso/agentes.md): los agentes proponen cambios mediante Pull Requests y
una persona dueña revisa y fusiona.
