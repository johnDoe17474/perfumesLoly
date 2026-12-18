# Fuente de la verdad — Perfumes Loly

Este índice es el **punto de partida obligatorio** para cualquier persona o agente que trabaje en el proyecto.
Todo lo que el sistema debe hacer está descrito aquí o en los documentos enlazados. Si algo no está escrito,
**no se inventa**: se pregunta y, una vez decidido, se documenta.

> Estado: versión inicial (2026-12-11). Existe la primera versión del frontend (`frontend/`).

## 1. Qué es el proyecto

Sistema web y móvil (una sola PWA) para la tienda de perfumes de un negocio familiar en México:
catálogo con fichas olfativas, carrito y pago en línea con Mercado Pago, ventas presenciales a crédito
con abonos, control de inventario por lotes y alertas.

## 2. Documentos

### Negocio
| Documento | Contenido |
|---|---|
| [Reglas de negocio](negocio/reglas-de-negocio.md) | Qué se vende, a quién, cómo se cobra, crédito y abonos, inventario, alertas, glosario. |
| [Empresa y formalización](negocio/empresa/README.md) | Guía para formalizar el negocio en México: rentabilidad, SAT/RESICO, COFEPRIS y decants, Mercado Pago, aviso de privacidad, PROFECO, checklist con costos y [preguntas abiertas](negocio/empresa/08-preguntas-abiertas.md) (lo mantiene el agente de Negocio). |

### Técnico
| Documento | Contenido |
|---|---|
| [Arquitectura](tecnico/arquitectura.md) | Stack, estructura del repositorio, capas, seguridad, despliegue. |
| [Modelo de datos](tecnico/modelo-de-datos.md) | Entidades, campos, relaciones y reglas de integridad. |
| [API REST `/api/v1`](tecnico/api.md) | Contrato de endpoints, formato de errores, paginación. |
| [Roles y permisos](tecnico/roles-y-permisos.md) | CLIENTE, VENDEDOR, ADMIN y matriz de permisos. |
| [Flujos](tecnico/flujos.md) | Flujos principales paso a paso (compra web, venta a crédito, abonos, "quiero olerlo"...). |
| [Mercado Pago](tecnico/mercado-pago.md) | Cómo funciona el pago en línea, variables de entorno y cómo probarlo en local con cuentas de prueba. |
| [Despliegue](tecnico/despliegue.md) | Cómo publicar la app gratis (Render + TiDB Cloud) y la mudanza a Hostinger. |
| [Decisiones (ADR)](tecnico/decisiones.md) | Registro de decisiones de arquitectura y por qué se tomaron. |

### Proceso de trabajo
| Documento | Contenido |
|---|---|
| [Agentes y flujo de trabajo](proceso/agentes.md) | Roles Programador, Centinela, Verificador y Negocio; cómo se propone, revisa y aprueba un cambio. |
| [Guía de instalación local](../README.md) | Cómo levantar el proyecto en tu computadora. |
| [Reglas para agentes](../CLAUDE.md) | Instrucciones que todo agente de IA debe seguir. |

## 3. Reglas de oro

1. **Lee este índice antes de trabajar.** Después lee solo los documentos que tocan tu tarea.
2. **La documentación se actualiza en el mismo PR que el código.** Un PR que cambia comportamiento sin
   actualizar los documentos no se aprueba.
3. **No se inventan requisitos.** Lo no decidido se marca como **"Pendiente de decidir"** y se pregunta.
4. **Código limpio, arquitectura sencilla, interfaz profesional.** Preferimos lo simple y legible a lo ingenioso.
5. **Nada de secretos ni datos personales en el repositorio** (es público). Credenciales solo por variables de entorno.
6. **Toda fusión (merge) la aprueba una persona** (los dueños del proyecto).

## 4. Pendientes de decidir (resumen)

Lista viva de temas abiertos. Cada uno está detallado en su documento.

- Plazo para considerar a un deudor "atrasado" y si hay fechas de pago acordadas ([reglas](negocio/reglas-de-negocio.md#5-crédito-y-abonos)).
- Umbral por defecto de stock bajo ([reglas](negocio/reglas-de-negocio.md#6-inventario)).
- Si los pedidos web pueden pagarse en persona o solo con Mercado Pago ([flujos](tecnico/flujos.md#1-compra-en-línea-cliente)).
- Cómo se relaciona un decant con su perfume original en inventario ([modelo](tecnico/modelo-de-datos.md#producto)).
- Canal de notificación de alertas (solo en la app, correo, WhatsApp...) ([reglas](negocio/reglas-de-negocio.md#7-alertas)).
- Facturación electrónica (CFDI) y régimen fiscal ([empresa](negocio/empresa/README.md)).
- Marca, logotipo y paleta de colores.

## 5. Cómo mantener este índice

- Si agregas un documento, enlázalo aquí.
- Si resuelves un pendiente, quítalo de la sección 4 y registra la decisión en [decisiones](tecnico/decisiones.md).
