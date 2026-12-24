# Thaumcraft para Minecraft 1.21.1 (NeoForge)

Esto es Thaumcraft 6 porteado a Minecraft 1.21.1 con NeoForge. Sí, a mano, etapa por etapa, como un boludo. Pero anda.

Además del port hay cosas que no están en el Thaumcraft original (varitas y nodos de TC4, anomalías, infestación del taint) y dos addons: **Void Expeditions** y **Create Compat**.

- [Instalación](#instalación)
- [Qué hay hecho](#qué-hay-hecho)
- [Integraciones](#integraciones)
- [Problemas conocidos](#problemas-conocidos)
- [Para desarrollar](#para-desarrollar)

## Instalación

### Qué necesitás

| Mod | Versión | ¿Obligatorio? |
|---|---|---|
| Minecraft | 1.21.1 | Sí |
| [NeoForge](https://neoforged.net/) | 21.1.256 o más nueva, de la rama 21.1 | Sí |
| [TerraBlender](https://modrinth.com/mod/terrablender) | 4.1.0.0 o más nueva | Sí |
| [Curios](https://modrinth.com/mod/curios) | 9.0.0 o más nueva | Sí |
| [Create](https://modrinth.com/mod/create) | 6.0.x | Solo para Create Compat |
| [JEI](https://modrinth.com/mod/jei) | 19.0 o más nueva | No |
| [Jade](https://modrinth.com/mod/jade) | 15.0 o más nueva | No |
| Ponder | 1.0 o más nueva | No. Create ya lo trae adentro |

### Paso a paso

1. Instalá NeoForge para Minecraft 1.21.1. Si usás un launcher como CurseForge o Prism, creá una instancia 1.21.1 con NeoForge.
2. Abrí el juego una vez y cerralo, así se crea la carpeta `mods`.
3. Bajá los `.jar` de [Releases](https://github.com/NovaAntonsito/thaumcraft-neoforge/releases):
   - `thaumcraft-X.jar`: el mod. Este va siempre.
   - `voidexpeditions-X.jar`: las expediciones al vacío. Opcional.
   - `thaumcraftcreate-X.jar`: la integración con Create. Opcional, y pide Create.
4. Bajá TerraBlender y Curios para 1.21.1 NeoForge.
5. Meté todo en `mods` y abrí el juego.

**Usá todos nuestros jars de la misma versión.** No mezcles un addon de un release con el Thaumcraft de otro.

**Servidor:** van los mismos jars obligatorios en el servidor y en cada cliente. JEI es solo del cliente.

**Si actualizás:** hacé una copia del mundo y borrá los jars viejos antes de poner los nuevos. Los chunks que ya existen no se vuelven a generar, así que las menas, los nodos y las estructuras aparecen solo en tierras nuevas.

### ¿Estable o beta?

- **Estable** (`v6.1.4`): trae los tres jars. Es más vieja que `main`: no tiene la infestación por tiers, los mobs infestados, el libro de recetas de la mesa arcana ni el pedestal guía.
- **Beta** (`v6.1.5-beta-N`): sale sola con cada cambio de código en `dev`. Tiene lo último, pero **no trae Create Compat** (mirá [Problemas conocidos](#problemas-conocidos)).

### Primeros pasos

El Thaumonomicon te va guiando. Con Ponder instalado, mantené W sobre el crisol, la mesa arcana o la matriz de infusión y te muestra cómo se arman.

La configuración está en `config/thaumcraft-common.toml`: dificultad de la investigación, generación del mundo, anomalías, tiers del taint y eventos del vacío.

## Qué hay hecho

### El port de Thaumcraft 6

- **Base:** aspectos, aura con vis y flux, grietas de flux y escaneo con el taumómetro.
- **Investigación:** el Thaumonomicon, con libro 3D animado. En vez de las cartas de TC6 usa las notas de hexágonos de TC4.
- **Alquimia:** crisol, fundiciones, alambiques, tubos, centrífuga y taumatorio.
- **Artificio:** mesa arcana, infusión, lámparas, espejos, levitador, horno infernal y demás dispositivos.
- **Auromancia:** guantelete, manipulador focal y todos los focos de TC6.
- **Gólems:** armado por partes, sellos y logística.
- **Equipo:** herramientas y armaduras de taumio, vacío, elementales, fortaleza y túnicas, más los baubles.
- **Mundo:** menas, cristales, árboles, Magical Forest, bioma Eerie, túmulos y taint.
- **Criaturas y jefes:** pech, wisps, cultistas, eldritch, campeones y los eventos de warp.

### Lo que no está en Thaumcraft 6

- **De TC4:**
  - las Outer Lands, con laberintos y jefes;
  - las varitas con núcleo y casquete;
  - los nodos de aura, con frasco, estabilizador y transductor.
- **Anomalías:** cada unos 40 minutos el mundo cambia por un rato, para bien o para mal. Hay 18. Detalle desde [`docs/anomalias-1-nucleo.md`](docs/anomalias-1-nucleo.md).
- **Infestación del taint:** tres tiers, siete estructuras vivas y seis mobs infestados con ataques propios. Detalle en [`docs/taint-tiers.md`](docs/taint-tiers.md).
- **Susurros del vacío:** un evento con historia, grietas y laberintos propios.
- **Comodidades:**
  - terminal de esencia y atlas del aura;
  - canje de puntos de investigación y notas cartográficas;
  - libro de recetas en la mesa arcana;
  - pedestal guía, que acomoda los ingredientes de una infusión.

Está todo en inglés y en español.

### Void Expeditions (addon)

Corridas rogue-lite por laberintos del vacío. Armás una puerta de 16 segmentos, elegís dificultad y largo (3, 5 o 7 encuentros), juntás perks que duran una corrida y al final peleás con un jefe. Se desbloquea al terminar Susurros del vacío. Detalle en [`docs/void-expeditions.md`](docs/void-expeditions.md).

## Integraciones

| Mod | Qué suma |
|---|---|
| **Curios** | Ranuras para amuletos, anillos, cinturón, amuleto de bolsillo y gafas en la cabeza. |
| **TerraBlender** | Ubica el Magical Forest en el mundo. |
| **JEI** | Los aspectos son buscables, con qué ítems los tienen y cómo se combinan. |
| **EMI** | Muestra lo mismo que JEI, porque lee sus plugins. Dejá JEI instalado también. |
| **Jade** | Esencia de frascos y tubos al mirarlos. Con las gafas de revelación, también vis, flux y aspectos del bloque ya escaneado. |
| **Ponder** | Tutoriales animados de crisol, infusión, fundición, mesa arcana, investigación, tubos y centrífuga. Void Expeditions suma los suyos. |
| **Create** | Va con el addon Create Compat. |

### Create Compat (addon)

- **Gafas:** las de Create muestran esencia, vis y nodos, y las de Thaumcraft muestran el stress. Alcanza con usar unas.
- **Automatización:** brazos mecánicos y embudos trabajan con los pedestales de infusión.
- **Pantallas:** el Display Link lee la esencia guardada y el vis y flux del lugar.
- **Esencia por caños:** el Transfusor de Essentia la convierte en fluido y de vuelta. 1 punto son 10 mB.
- **Extras:** el nitor calienta calderas y los ítems de Create tienen aspectos.

Para sacar el resultado de una infusión usá un embudo de latón con filtro. El brazo no filtra y se puede llevar un ingrediente antes de tiempo.

## Problemas conocidos

### Instalación y crasheos

- **Create Compat con una beta 6.1.5:** no los juntes. A esas betas les falta un cambio que el addon necesita, y el juego se cierra al arrancar aunque la versión parezca correcta. Si usás Create Compat, quedate en 6.1.4.
- **`Duplicate client extensions registration for create:cardboard_helmet`:** se vio una vez al cargar, con Create 6.0.10 y Azimuth 1.4.10. Parece un choque entre esos dos mods. Volvé a abrir el juego; a nosotros nos cargó.
- **El juego pide un NeoForge más nuevo:** actualizalo a 21.1.256 o más.

### Falta o está incompleto

- **De TC6 no están:** el perforador arcano, las torretas, el cargador de la mesa arcana ni los altares de infusión antiguo y eldritch.
- **Descuento de vis:** el del equipo funciona con los focos, pero no en la mesa arcana.
- **Varitas:** no hay bastones ni cetro.
- **Susurros del vacío:** las páginas del diario y la entrada final todavía no tienen texto. Las páginas I y II ya están escritas en la beta.
- **Mobs infestados:** los que todavía no tienen forma propia usan la versión genérica.

### Para tener en cuenta

- **Multijugador:** casi no está probado. Si dos jugadores usan la misma mesa arcana o el mismo pedestal guía y uno elige otra receta, los ingredientes del otro pasan a su inventario.
- **Void Expeditions:** al morir en una corrida conservás el inventario, pero los ítems de Curios se caen. Falta ajustar precios y perks.
- **Mundos viejos:** los túmulos y anillos eldritch generados antes de que existiera su registro no se pueden encontrar con las notas cartográficas.
- **JEI muestra los aspectos de todo,** aunque no lo hayas escaneado.
- **Create Compat:** el brazo mecánico reconoce los pedestales, pero falta verlo trabajar en una partida.
- **Shaders:** no están probados.
- Algunas rarezas son del Thaumcraft original y se dejaron a propósito. Están anotadas en la doc de cada etapa.

¿Encontraste otro? Abrí un [issue](https://github.com/NovaAntonsito/thaumcraft-neoforge/issues) con la versión del mod, la lista de mods y el `latest.log` o el crash report.

## Para desarrollar

### Branches

- `main`: lo estable, con los dos addons.
- `dev`: donde se trabaja. Cada cambio de código publica una beta.
- `addon/<nombre>`: una por cada addon nuevo.

### Cómo está armado

Es un proyecto NeoForge (ModDevGradle) con un subproyecto por addon:

| Carpeta | Qué es |
|---|---|
| `src/` | Thaumcraft |
| `addons/void-expeditions/` | Void Expeditions |
| `addons/create-compat/` | Create Compat |
| `docs/etapas/` | La doc de cada etapa del port |
| `docs/sonada/` | La doc de lo que no está en TC6 |
| `tools/` | Scripts que generan texturas, sonidos y estructuras |

Si algo se rompe, mirá la doc primero antes de putear. Ojo que cada archivo cuenta cómo estaba todo en esa etapa: algunos pendientes ya se hicieron después. Los criterios de la traducción están en [`docs/traduccion-es.md`](docs/traduccion-es.md).

### Compilar y probar

Necesitás Java 21. Con otra versión no compila, no insistas. Gradle lo baja el wrapper solo.

```
./gradlew runClient                    # Thaumcraft
./gradlew :void-expeditions:runClient  # con Void Expeditions
./gradlew :create-compat:runClient     # con Create y su addon
./gradlew build                        # los .jar
./gradlew runGameTestServer            # los tests dentro del juego
```

La primera vez tarda una banda porque baja todo, aguantá. Los jars quedan en `build/libs/` y en `addons/<addon>/build/libs/`.

Para probar rápido en un mundo con trucos: `/thaumcraft research`, `/thaumcraft aura`, `/thaumcraft anomaly` y `/thaumcraft taint`.

### GitHub Actions

- **Build:** compila cada PR y cada push a `main`. Si queda en rojo, la cagaste en algo: arreglalo antes de mergear.
- **Beta:** publica un pre-release con cada push a `dev`, salvo que solo cambien docs.
- **Release:** publica los tres jars al subir un tag `vX.Y.Z` o a mano desde Actions. La versión va sin espacios: `6.1.5` sirve, `6.1.4 Hotfix 1` falla.

## Créditos

Thaumcraft es de **Azanor**. Este port es un proyecto de fans y no es oficial.
