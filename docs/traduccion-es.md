# Traducción al español (es_es)

Archivo: `src/main/resources/assets/thaumcraft/lang/es_es.json`. Las claves y los
placeholders (`%s`, `%1$s`, `%n`, `%t`, `%%`, `§x`, `\n`) quedan idénticos a `en_us.json`.
Lo que falte en `es_es.json` cae a inglés automáticamente.

## Criterio

- Español neutro, tratamiento de "tú".
- Los términos propios del mod quedan en inglés: Warp, Flux, Taint, Vis, Essentia,
  Thaumium, Void Metal, Greatwood, Silverwood, Taintwood, Nitor, Alumentum,
  Salis Mundus, Eldritch, Taintacle, Pech, Thaumonomicon, Thaumometer, Thaumatorium,
  Shimmerleaf, Cinderpearl, Vishroom.
- Los nombres de aspectos quedan en latín (Aer, Ignis, Vitium...).
- Términos genéricos traducidos: Golem → Gólem, Seal → Sello, Focus → Foco,
  Crucible → Crisol, Infusion → Infusión, Research → Investigación,
  Arcane Workbench → Mesa de trabajo arcana, Caster's Gauntlet → Guantelete de lanzador.
- Categorías: Fundamentos, Auromancia, Alquimia, Artificio, Infusión arcana, Golemancia, Eldritch.

## Tandas

1. Interfaz y contenido (todo menos `research.*`): hecho.
2. Investigaciones del Thaumonomicon (`research.*`): hecho.
3. Textos hardcodeados en Java pasados a claves de idioma: hecho (comandos `/thaumcraft`, `/anomaly` y tooltip del Thaumonomicon del tramposo).
4. Textos de lo que no está en Thaumcraft 6 (varitas, nodos, atlas del aura, canje de puntos, terminal de Essentia, susurros del vacío, JEI): hecho.

`item.thaumcraft.wand.name` y `tc.node.modified` invierten el orden con `%2$s`, por eso los nombres de varas, puntas y tipos de nodo van en minúscula.
