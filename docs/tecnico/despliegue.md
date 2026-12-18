# Despliegue

Cómo se publica Perfumes Loly en internet. Decisión y motivos: [ADR-012](decisiones.md#adr-012-hosting-gratuito-render--tidb-cloud).

## 1. Cómo está armado

```
Celular / navegador ──https──▶ Render (servicio web gratis, Docker)
                                 └─ un solo contenedor: app Angular + API Spring Boot (/api/v1)
                                        │ JDBC con TLS
                                        ▼
                               TiDB Cloud Starter (base compatible con MySQL, gratis)
```

- El [`Dockerfile`](../../Dockerfile) de la raíz compila Angular, lo mete en el `.jar` (carpeta `static/`) y
  arranca Spring Boot con el perfil `prod`. Frontend y API comparten dominio: el frontend llama a `/api/v1`
  y no hace falta CORS.
- [`render.yaml`](../../render.yaml) describe el servicio para Render. Cada *push* a `main` vuelve a desplegar.
- La misma imagen sirve para el VPS de Hostinger (sección 5).

## 2. Límites del plan gratuito (revisados el 2026-12-11)

| Proveedor | Límite | Qué significa para nosotros |
|---|---|---|
| Render (web gratis) | Se duerme tras 15 min sin visitas; despertar tarda ~1 min. 750 h/mes. Sin disco persistente. | La primera visita del día tarda. Los datos no se pierden porque viven en TiDB. |
| TiDB Cloud Starter | 5 GiB y 50 millones de RU al mes por instancia, sin tarjeta. Exige TLS. | Sobra para una tienda pequeña. |

Render pide no usar el plan gratis para producción: es para arrancar. Aiven ya no ofrece MySQL gratis
(retira los existentes el 2026-12-21), por eso no se usa.

## 3. Primer despliegue (lo hace una persona dueña, ~20 min)

### 3.1 Base de datos en TiDB Cloud
1. Crea una cuenta en <https://tidbcloud.com> (puedes entrar con GitHub o Google; no pide tarjeta).
2. Crea una instancia **Starter** en la región **AWS N. Virginia (us-east-1)**.
3. En la instancia abre **SQL Editor** y ejecuta: `CREATE DATABASE perfumesloly;`
4. Pulsa **Connect**, elige *Java / JDBC*, genera la contraseña y anota: host, usuario (tiene la forma
   `xxxxxxxx.root`) y contraseña. **No los pegues en el repositorio ni en chats públicos.**

### 3.2 Servicio en Render
1. Crea una cuenta en <https://render.com> entrando con la cuenta de GitHub dueña del repositorio.
2. **New → Blueprint**, elige el repositorio `perfumesLoly` y la rama `main`. Render lee `render.yaml`.
3. Te pedirá las variables marcadas como secretas:

| Variable | Valor |
|---|---|
| `DB_URL` | `jdbc:mysql://<host de TiDB>:4000/perfumesloly?sslMode=VERIFY_IDENTITY` |
| `DB_USER` | el usuario de TiDB (`xxxxxxxx.root`) |
| `DB_PASSWORD` | la contraseña de TiDB |
| `ADMIN_NOMBRE` | nombre del primer administrador |
| `ADMIN_EMAIL` | correo real con el que entrará |
| `ADMIN_PASSWORD` | contraseña fuerte (12+ caracteres), **distinta** de la de desarrollo |
| `MP_ACCESS_TOKEN` | Access Token de **producción** de Mercado Pago (vacío = sin pago en línea) |
| `MP_WEBHOOK_SECRET` | clave secreta de webhooks (Tus integraciones → Webhooks) |
| `FRONTEND_URL` | la URL pública de la app, p. ej. `https://perfumes-loly.onrender.com` |
| `MP_URL_NOTIFICACIONES` | `{FRONTEND_URL}/api/v1/publico/webhooks/mercado-pago` (configúrala también en el panel de Mercado Pago) |

   `JWT_SECRET` lo genera Render solo. `SPRING_PROFILES_ACTIVE=prod` ya viene puesto.
4. **Apply**. El primer build tarda ~5-10 min. Al terminar, Render muestra la dirección
   (`https://perfumesloly.onrender.com` o parecida). Flyway crea las tablas y se crea el ADMIN inicial.
5. Abre la dirección en el celular, inicia sesión y usa **Agregar a pantalla de inicio** para tenerla como app.

El ADMIN inicial solo se crea si no hay usuarios; cambiar `ADMIN_PASSWORD` después no cambia la contraseña.
Los demás usuarios (por ejemplo, tu mamá) se crean desde la app.

## 4. Operación

- **Actualizar:** se fusiona un PR a `main` y Render redepliega solo.
- **Logs:** panel de Render → servicio → *Logs*.
- **Que no se duerma (opcional):** un monitor gratuito (por ejemplo UptimeRobot) que visite
  `/api/v1/publico/productos` cada 10 min. Un solo servicio despierto todo el mes cabe en las 750 h.
- **Respaldos:** el plan gratis de TiDB no garantiza respaldos para restaurar a voluntad. Antes de
  depender de los datos, exporta periódicamente con Navicat (conexión MySQL con SSL al mismo host).

## 5. Mudanza a Hostinger (fase 2)

En el VPS: instalar Docker, levantar MySQL 8 (como en `docker-compose.yml`) y correr la misma imagen:

```
docker build -t perfumesloly .
docker run -d -p 8080:8080 -e DB_URL=... -e DB_USER=... -e DB_PASSWORD=... \
  -e JWT_SECRET=... -e ADMIN_EMAIL=... -e ADMIN_PASSWORD=... perfumesloly
```

Delante va un proxy con HTTPS (Nginx o Caddy). Los datos se pasan de TiDB a MySQL con un volcado SQL.
