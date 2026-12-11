# Instrucciones para agentes

Este archivo lo leen todos los agentes de IA que trabajan en el proyecto **Perfumes Loly**.

## Antes de hacer cualquier cosa

1. Lee [`docs/INDEX.md`](docs/INDEX.md). Es la **fuente de la verdad**.
2. Lee los documentos enlazados que toquen tu tarea.
3. Identifica tu rol en [`docs/proceso/agentes.md`](docs/proceso/agentes.md) (Programador, Centinela, Verificador
   o Negocio) y respeta sus límites.

## Reglas obligatorias

- **No inventes requisitos.** Si algo no está documentado o está marcado como "Pendiente de decidir", pregunta
  antes de implementarlo.
- **Actualiza la documentación en el mismo PR que el código.** Si cambias una regla, endpoint, tabla o permiso,
  el documento correspondiente cambia en el mismo PR. Las decisiones nuevas van a `docs/tecnico/decisiones.md`.
- **Código limpio y mantenible, arquitectura sencilla, interfaz profesional.** Sigue las convenciones de
  [`docs/tecnico/arquitectura.md`](docs/tecnico/arquitectura.md). Prefiere lo simple y legible.
- **Código educativo:** el dueño está aprendiendo. Nombres claros y comentarios que expliquen el *por qué* donde
  aporte.
- **Nunca subas secretos ni datos personales.** El repositorio es público. Usa variables de entorno.
- **No fusiones PRs.** Una persona dueña aprueba y fusiona cada cambio.
- **No edites migraciones Flyway ya fusionadas**; crea una nueva.
- Escribe documentación, commits y PRs en **español**.

## Comandos útiles

Ver [`README.md`](README.md) para la instalación local completa.
