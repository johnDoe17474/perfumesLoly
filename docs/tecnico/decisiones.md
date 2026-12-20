# Registro de decisiones (ADR)

Cada decisión importante se registra aquí: qué se decidió, por qué y qué consecuencias tiene.
Una decisión no se borra; si cambia, se agrega una nueva que la **reemplaza** y se marca la anterior.

Plantilla:

```
## ADR-NNN: Título
- Fecha: AAAA-MM-DD
- Estado: Aceptada | Reemplazada por ADR-XXX | Propuesta
- Contexto: ...
- Decisión: ...
- Consecuencias: ...
```

---

## ADR-001: Stack tecnológico
- Fecha: 2026-12-11
- Estado: Aceptada
- Contexto: El desarrollador principal domina Java y Spring Boot, conoce MySQL y está aprendiendo Angular.
- Decisión: Java 21 + Spring Boot 3 (Spring Security con JWT, Spring Data JPA, Flyway, Maven wrapper), MySQL 8,
  Angular, GitHub Actions.
- Consecuencias: Se aprovecha la experiencia existente; Angular sirve también para aprender.

## ADR-002: Una sola PWA para web y móvil
- Fecha: 2026-12-11
- Estado: Aceptada
- Contexto: La administración se hará sobre todo desde el celular; mantener dos apps cuesta el doble.
- Decisión: Una aplicación Angular PWA, mobile-first, que sirve como tienda y como panel interno.
  Más adelante se puede empaquetar como app nativa con Capacitor.
- Consecuencias: Un solo código de interfaz. El backend expone una API limpia y versionada, sin lógica de UI,
  para que cualquier app futura (Capacitor, Kotlin) la reutilice.

## ADR-003: Mercado Pago Checkout Pro
- Fecha: 2026-12-11
- Estado: Aceptada
- Contexto: Vende en México; se necesita cobro en línea sin manejar datos de tarjeta.
- Decisión: Checkout Pro con el SDK de Java (preferencia + webhook). El estado de pago se confirma siempre
  consultando la API de Mercado Pago. Efectivo y transferencia se registran a mano como abonos.
- Consecuencias: No se almacenan datos de tarjeta. El webhook debe ser idempotente.

## ADR-004: Clientes sin cuenta
- Fecha: 2026-12-11
- Estado: Aceptada
- Contexto: Los clientes son conocidos; pedir registro añade fricción.
- Decisión: El cliente se identifica con nombre y teléfono (único). Solo usuarios internos inician sesión.
- Consecuencias: Endpoints públicos limitados; el teléfono es la llave para reutilizar clientes.

## ADR-005: Monorepo con backend y frontend
- Fecha: 2026-12-11
- Estado: Aceptada
- Contexto: Un equipo pequeño; los cambios suelen tocar API y pantalla a la vez.
- Decisión: Un repositorio con `backend/`, `frontend/` y `docs/`.
- Consecuencias: Un solo PR puede cambiar API, UI y documentación juntos.

## ADR-006: Inventario por movimientos
- Fecha: 2026-12-11
- Estado: Aceptada
- Contexto: Se necesita saber por qué cambió el stock (lotes de ~70 piezas, ventas, muestras, mermas).
- Decisión: Todo cambio de stock genera un `movimiento_inventario`; `producto.stock` se actualiza en la misma
  transacción. Nada se borra físicamente.
- Consecuencias: Historial completo y auditable.

## ADR-007: Dinero con BigDecimal / DECIMAL
- Fecha: 2026-12-11
- Estado: Aceptada
- Decisión: `BigDecimal` en Java, `DECIMAL(10,2)` en MySQL, strings decimales en JSON. Moneda única MXN.
- Consecuencias: Sin errores de redondeo por punto flotante.

## ADR-008: Documentación como fuente de la verdad y flujo de agentes
- Fecha: 2026-12-11
- Estado: Aceptada
- Contexto: Varios agentes de IA trabajarán en paralelo; necesitan una referencia común para no inventar.
- Decisión: `docs/INDEX.md` es la fuente de la verdad; `CLAUDE.md` obliga a leerla. Cuatro roles de agente
  (Programador, Centinela, Verificador, Negocio) descritos en [agentes](../proceso/agentes.md). Toda fusión la
  aprueba una persona.
- Consecuencias: Cada PR que cambie comportamiento debe actualizar la documentación.

## ADR-009: Alertas calculadas al momento
- Fecha: 2026-12-11
- Estado: Propuesta
- Contexto: Las alertas (stock bajo, deudores) se derivan de datos que ya existen.
- Decisión: Calcularlas con consultas al pedirlas, sin tabla propia, mientras no haya envío por otros canales.
- Consecuencias: Simple. Si se agregan notificaciones push/WhatsApp, se revisará esta decisión.

## ADR-010: Frontend inicial sencillo con datos de ejemplo
- Fecha: 2026-12-11
- Estado: Propuesta
- Contexto: El frontend se construye en paralelo con el backend y el dueño está aprendiendo Angular.
- Decisión: Angular 22 con componentes *standalone*, `signal()` y formularios `ngModel`; CSS propio con variables
  (sin librería de componentes). La URL del API se configura en `src/environments/`. En desarrollo un
  interceptor (`core/mock.interceptor.ts`) responde con datos en memoria para no depender del backend.
  Los tipos de `core/modelos.ts` siguen la sección "Campos de petición y respuesta" de [api.md](api.md).
- Consecuencias: Poco código y fácil de leer. Si cambia un campo en `api.md`, se actualiza `modelos.ts` (y el mock)
  en el mismo PR; el mock no reemplaza las reglas del backend.

## ADR-011: Valores provisionales del backend inicial
- Fecha: 2026-12-11
- Estado: Propuesta
- Contexto: El backend v0.1 necesita valores para temas aún "pendientes de decidir".
- Decisión: Se usan las propuestas documentadas, todas configurables sin tocar código:
  deudor atrasado a los **30 días** (`DIAS_PARA_ATRASO`) contados desde su último abono vigente o, si no ha abonado,
  desde su venta pendiente más antigua; stock mínimo por defecto **5**; JWT de **12 horas** sin *refresh token*;
  familia, ocasión y temporada como **texto libre**; los decants **no** descuentan stock del original.
  Solo las ventas `PRESENCIAL` cuentan como deuda (una venta `WEB` pendiente es un pago en línea no concluido).
- Consecuencias: Cuando los dueños decidan, se cambia la configuración o se agrega una migración y se actualiza esta
  decisión.

## ADR-012: Hosting gratuito: Render + TiDB Cloud
- Fecha: 2026-12-11
- Estado: Propuesta
- Contexto: Hay que publicar la app gratis para usarla desde el celular, con pocas cuentas y fácil de mudar
  a Hostinger. Render no ofrece MySQL y su Postgres gratis caduca a los 30 días; Aiven retiró su MySQL gratis.
- Decisión: Una sola imagen Docker (raíz del repo) con Angular dentro del `.jar` de Spring Boot, publicada en el
  plan gratis de **Render** (`render.yaml`). Base de datos en **TiDB Cloud Starter** (compatible con MySQL, TLS).
  Spring sirve la app Angular fuera de `/api` (`ConfiguracionFrontend`); esas rutas son públicas porque solo
  contienen archivos estáticos. Guía: [despliegue.md](despliegue.md).
- Consecuencias: Dos cuentas (Render y TiDB). Mismo dominio para app y API, sin CORS. El servicio se duerme tras
  15 min sin visitas (~1 min en despertar). TiDB es compatible con MySQL pero no idéntico: las migraciones deben
  evitar triggers, procedimientos y funciones exclusivas de MySQL. En Hostinger se usa la misma imagen con MySQL 8.

## ADR-013: Diseño visual de la tienda y del panel
- Fecha: 2026-12-16
- Estado: Aceptada (elegida por el dueño entre 4 propuestas)
- Contexto: La primera versión se veía funcional pero sencilla. El dueño quiere una tienda con aspecto de e-commerce
  profesional; le gusta la estructura de sitios deportivos grandes (portada grande, rejilla limpia, filtros a la
  izquierda), pero con una letra menos "deportiva".
- Decisión: Estructura en blanco y negro con portada grande, bloques "Originales / Decants", filtros a la izquierda
  (Tipo, Familia olfativa, Ocasión, Temporada) y tarjetas de producto amplias. Títulos en **Instrument Serif** y texto
  en **Instrument Sans** (Google Fonts). El único color fuerte es el de la **familia olfativa** (café amaderada,
  rosa floral, ámbar oriental, amarillo cítrica; gris si no tiene color), definido en `frontend/src/app/core/familias.ts`,
  para dar una pista de cómo huele un perfume que no se puede oler en línea. Mientras no haya fotos se dibuja un
  frasco con ese color. Los filtros y el orden se aplican en el navegador sobre la lista recibida (catálogo pequeño);
  la búsqueda por texto sigue en el backend.
- Consecuencias: Sin logo todavía: "Perfumes Loly" va como texto en la serif. Agregar una familia nueva con color =
  una línea en `familias.ts`. Si el catálogo crece mucho, los filtros pasarían al backend.

## ADR-014: Varias fotos por producto (galería)
- Fecha: 2026-12-16
- Estado: Aceptada (pedida por el dueño)
- Contexto: La ficha solo tenía una foto (`imagen_url`) y se veía chica. El dueño quiere una galería como la de las
  tiendas en línea grandes: foto grande, miniaturas y lupa. Dónde guardar los archivos sigue pendiente de decidir.
- Decisión: Tabla `producto_imagen (producto_id, orden, url)` (migración V2) mapeada como `@ElementCollection` con
  `@OrderColumn`. El API recibe y devuelve `imagenes` (lista de URLs en orden, máx. 10). `producto.imagen_url` se
  conserva y siempre guarda la primera foto, y un cliente que solo manda `imagenUrl` sigue funcionando. La migración
  copia la foto existente como foto principal. Se guardan URLs, no archivos.
- Consecuencias: Cuando se decida dónde guardar archivos (subirlos desde el celular), solo cambia cómo se obtiene la
  URL; la tabla y el API se quedan igual. En la ficha: miniaturas, lupa al pasar el cursor y foto a pantalla completa
  con zoom en el celular.

## ADR-015: Ficha olfativa simple con catálogo fijo
- Fecha: 2026-12-17
- Estado: Aceptada (pedida por el dueño)
- Contexto: Escribir notas de salida, corazón, fondo y "similar a" era tedioso y el dueño no les ve utilidad. Familia,
  ocasión y temporada eran texto libre (ADR-011), lo que también cuesta capturar y ensucia los filtros.
- Decisión: La ficha queda en familia, ocasión, temporada y descripción. Migración V3 elimina `notas_salida`,
  `notas_corazon`, `notas_fondo` y `similar_a`. Familia (una), ocasión y temporada (varias) se eligen de un catálogo
  **fijo en código** (`OpcionesFicha.java`), no de una tabla: casi nunca cambia y así no hace falta una pantalla
  para administrarlo. El backend lo expone en `GET /publico/productos/opciones-ficha` y valida contra él; las
  ocasiones/temporadas se guardan en la misma columna separadas por coma, así el filtro actual sigue funcionando.
- Consecuencias: Agregar una opción = una línea en `OpcionesFicha.java` (y su color en `familias.ts` si es familia)
  más este documento. Valores viejos fuera del catálogo se siguen mostrando, pero al editar hay que elegir uno válido.
  Reemplaza la parte de "texto libre" de ADR-011.

## ADR-016: Detalles de la integración con Mercado Pago
- Fecha: 2026-12-18
- Estado: Aceptada
- Contexto: ADR-003 eligió Checkout Pro con el SDK de Java. Faltaba decidir cómo aislar el SDK, cómo confirmar pagos
  en local (el webhook necesita una URL pública) y qué hacer con pagos raros (monto distinto, sin stock).
- Decisión:
  - Interfaz propia `PasarelaPagos`; solo `PasarelaMercadoPago` usa el SDK (`com.mercadopago:sdk-java`). Las pruebas
    usan una pasarela falsa. El token va en cada petición (`MPRequestOptions`), no en la configuración global.
  - Credenciales por variables de entorno (`MP_ACCESS_TOKEN`, `MP_WEBHOOK_SECRET`, `FRONTEND_URL`,
    `MP_URL_NOTIFICACIONES`). Sin token, el checkout responde 503 `PAGO_NO_DISPONIBLE`.
  - El webhook valida `x-signature` (HMAC-SHA256) cuando hay `MP_WEBHOOK_SECRET` y siempre consulta el pago en la API.
  - La página de regreso manda el `payment_id` a `GET /publico/pedidos/{id}/estado?pagoId=`, que lo verifica con la
    API igual que el webhook. Permite probar en local sin túnel y confirma más rápido.
  - Un pago aprobado solo se aplica si coinciden pedido, estado, monto y moneda; la venta se bloquea
    (`SELECT ... FOR UPDATE`) para que dos avisos simultáneos no lo apliquen dos veces.
  - Pedido pagado sin stock: queda `PAGADA` y aparece la alerta `PEDIDO_SIN_STOCK` (calculada, sin tabla nueva).
  - Carrito en `localStorage`, máximo 10 piezas por perfume en la interfaz.
- Consecuencias: Sin migración nueva (la tabla `pago_mercado_pago` ya existía en V1). Cambiar de pasarela = otra
  implementación de `PasarelaPagos`. Reembolsos y contracargos no se automatizan: se registran en el log y se
  cancela el abono a mano. Guía de pruebas en [mercado-pago.md](mercado-pago.md).
