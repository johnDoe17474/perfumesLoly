# Agentes y flujo de trabajo

El proyecto lo construye un equipo de agentes de IA coordinados, con una regla central:
**los agentes proponen, las personas aprueban.** Ningún cambio llega a `main` sin la aprobación de un dueño.

Todos los agentes leen primero [`docs/INDEX.md`](../INDEX.md) y siguen [`CLAUDE.md`](../../CLAUDE.md).

## Roles

### 1. Programador
- **Hace:** implementa tareas concretas en una rama propia y abre un Pull Request.
- **Entrega:** código + pruebas + **documentación actualizada en el mismo PR**.
- **No hace:** inventar requisitos, cambiar reglas de negocio por su cuenta, fusionar PRs.
- Si algo no está en la documentación, se detiene y pregunta.

### 2. Centinela
- **Hace:** revisa el código de forma periódica (programada) y en cada PR buscando errores, bugs, fallas de
  seguridad, pruebas faltantes y código que contradiga la documentación.
- **Entrega:** un reporte con cada hallazgo (qué, dónde, por qué es un problema, cómo reproducirlo) y una
  **propuesta de corrección**. Puede abrir un PR con la corrección, marcado como propuesta.
- **No hace:** fusionar ni aplicar cambios directos a `main`.

### 3. Verificador
- **Hace:** revisa cada PR del Programador y cada propuesta del Centinela y la **contrasta con la fuente de la
  verdad** (reglas de negocio, modelo de datos, API, permisos, decisiones).
- **Comprueba:** que cumple lo documentado, que no rompe nada existente (CI en verde, migraciones compatibles,
  contratos de API sin cambios no documentados) y que la documentación quedó al día.
- **Entrega:** aprobación técnica o una lista de observaciones; si encuentra un error, propone una solución que
  **no rompa nada**.
- **No hace:** fusionar. Su aprobación es una recomendación para la persona dueña.

### 4. Negocio
- **Hace:** guía la parte empresarial: constitución y formalización legal en México, régimen fiscal,
  facturación, permisos, aviso de privacidad, crecimiento del negocio.
- **Entrega:** documentos en [`docs/negocio/empresa/`](../negocio/empresa/README.md).
- Cuando una decisión de negocio afecta al sistema, la registra en
  [reglas de negocio](../negocio/reglas-de-negocio.md) y en [decisiones](../tecnico/decisiones.md), y el cambio
  técnico se encarga al Programador.
- **No hace:** sustituir a un contador o abogado; señala cuándo hace falta uno.

### Coordinador
Divide cada objetivo en tareas, las asigna a los agentes (en paralelo cuando no dependen entre sí) y da a cada uno
una especificación clara basada en esta documentación.

## Ciclo de un cambio

```
Objetivo de la persona
      │
      ▼
Coordinador ──▶ tarea con especificación (enlaces a docs)
      │
      ▼
Programador ──▶ rama + PR (código + pruebas + docs)
      │
      ▼
CI (GitHub Actions) ──▶ debe pasar
      │
      ▼
Centinela (bugs) + Verificador (contra la fuente de la verdad)
      │                         │
      └──── observaciones ──────┘──▶ Programador corrige
      │
      ▼
Persona dueña revisa y FUSIONA
```

## Reglas para todos

1. Leer `docs/INDEX.md` antes de empezar.
2. Lo no documentado es **"Pendiente de decidir"**: se pregunta, no se supone.
3. Un PR = un objetivo. PRs pequeños y fáciles de revisar.
4. Nunca subir secretos ni datos personales (el repositorio es público).
5. Ramas: una por tarea; nunca se trabaja directo en `main`.
6. Mensajes de commit y PR en español, claros sobre **qué** y **por qué**.

## Checklist de un PR

- [ ] Cumple con lo descrito en la documentación (enlaza los documentos relevantes).
- [ ] Documentación actualizada (`docs/`), incluida `decisiones.md` si hubo una decisión nueva.
- [ ] Pruebas agregadas o actualizadas; CI en verde.
- [ ] Migraciones Flyway nuevas (nunca se editan las existentes).
- [ ] Sin secretos ni datos personales.
