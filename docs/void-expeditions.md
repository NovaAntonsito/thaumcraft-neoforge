# Void Expeditions (addon)

Un mod aparte que depende de Thaumcraft: corridas rogue-lite por cadenas de laberintos del vacío. Vive en `addons/void-expeditions` como subproyecto de Gradle (`:void-expeditions`), con mod id `voidexpeditions`.

Para probarlo: `./gradlew :void-expeditions:runClient`. Gradle necesita `JAVA_HOME` apuntando a un JDK 21; el de la terminal es Java 8.

## Cómo se desbloquea

- Al terminar Susurros del vacío (VOIDEXPLORER) se revela la investigación secreta **VOIDGATE**, en el capítulo VOID.
- Esa investigación da dos recetas arcanas:
  - **Segmento de la Puerta del Vacío** (sale x4): obsidiana llorosa, placas de vacío y una semilla del vacío.
  - **Terminal de expedición:** placas de vacío, cristal espejado, semillas del vacío y una tablilla rúnica.

## La Puerta (multibloque, estilo Stargate)

- **Anillo:** 16 segmentos de pie, en un círculo de 7×7, vacío por dentro (`GateStructure.FRAME`).
  - **Runas:** cada segmento lleva una de 16 runas en relieve. Al ponerlo toma una que no esté en los segmentos cercanos (`VoidGateRingBlock.RUNE`), así que un anillo completo las tiene todas. Los modelos salen de `RUNES` en `tools/gen_resources.py`.
- **Terminal:** en el suelo, a 2 bloques delante o detrás del segmento más bajo, como el DHD del Stargate.
- **Activación:** clic con un caster o una varita en un segmento o en la Terminal. Los tiempos están en `GateTimeline`.
  - Los bloques brillan y se transforman en un anillo redondo: 16 pedazos de piedra antigua unidos por energía gris con un toque de violeta.
  - La Terminal pasa de cubo a consola, con una tecla por cada perk inicial. Queda vinculada a esa puerta.
  - El anillo de glifos gira y los pedazos se encienden de a dos.
  - A los 4 segundos se abre el **horizonte del vacío** con su estallido, el "kawoosh". Recién ahí se puede entrar.
- **Dibujo:** los bloques de una puerta formada son invisibles; todo lo dibuja el renderer de la Terminal (`client/gate/GateRenderer`). El horizonte tiene su propio shader (`shaders/core/void_horizon`).
- **Colapso:** si se rompe un segmento o la Terminal, el horizonte desaparece, el anillo se apaga y la Terminal se desvincula.

## Ponder

Es opcional: se registra solo si Ponder está cargado (`VoidExpeditionsClient`). Se abre con W sobre un segmento, la Terminal, el sello o un fragmento.

- **"Levantar la Puerta del Vacío":**
  - Los 16 segmentos aparecen uno por uno alrededor del círculo y después la Terminal.
  - El caster enciende el anillo.
  - Muestra el clic derecho que abre la Terminal y cómo se rompe el anillo.
- **"Partir en una expedición":** el horizonte, el sello, los dones, el jefe final y el premio.
- **Estructura:** `addons/void-expeditions/tools/gen_ponder_nbt.py`, que reutiliza el generador de Thaumcraft.
- **Textos:** en `tools/gen_resources.py`, como el resto de los JSON del addon.

## Cómo se juega

- **Terminal:** clic derecho. Se elige la dificultad (**Inquieto**, **Abismal** o **Primordial**) y el largo (**3, 5 o 7** encuentros). La pantalla es la Puerta vista de frente:
  - Cada uno de los 16 segmentos del anillo es un perk inicial; el centro muestra el que está encendido y lo vende.
  - A la izquierda van la dificultad, el largo, el premio y las salidas que quedan hoy. A la derecha, tus fragmentos, lo ya comprado y el botón de la **tienda**, que tiene su propia vista.
- **Horizonte:** al entrar, empieza una corrida con la configuración de su Terminal.
- **Límite:** **2 corridas por día de Minecraft** (`Expeditions.RUNS_PER_DAY`).
- **Cada encuentro** es un laberinto del Outer Lands en la dimensión `voidexpeditions:expedition`.
  - El tamaño va de 7 celdas a 11, cada una de 32×32 bloques (ver [El laberinto](#el-laberinto)).
  - En la sala de la llave hay un **Sello del Vacío**, la tablilla rúnica de TC4 y un cofre con el loot de los encuentros del vacío. La profundidad del loot sube con el encuentro y la dificultad.
  - Los guardianes y campeones aumentan con la dificultad y el encuentro.
- **Portal del centro:**
  - **Con sello:** se abre la elección de **1 perk entre 3**. Al elegir, se gasta el sello y vas al siguiente encuentro. Si cerrás la pantalla, la elección queda guardada.
  - **Último encuentro:** no pide sello. Hay que abrir la sala del jefe con la tablilla y **matar al jefe** (guardián, gólem, líder cultista o taintacle gigante). Ahí el portal te lleva a casa, con un **cofre final** al lado y **Fragmentos del Vacío** (dificultad × largo).
  - **Agachado y con el portal cerrado:** abandonás la corrida.
- **Muerte:** se pierde la corrida y los perks, pero se conserva el inventario. Si compraste vida extra, la primera muerte la gasta en vez de terminar la corrida.
- Las expediciones **no suman warp**.

## El laberinto

El plano lo dibuja el generador de Thaumcraft, pero lo construye el addon (`voidexpeditions.maze`), más grande que el del Outer Lands:

- **Pasillos:** abovedados, de 9 bloques de ancho y 8 de alto, con curvas suaves y arcos de roca.
- **Salas** (portal, llave, nido y biblioteca): octogonales, de 22 de ancho y 13 de alto.
- **Arena del jefe:** de 44 de ancho y 19 de alto, con cúpula. La puerta y la cerradura funcionan igual que antes.

**Grietas:** el vacío rompe paredes, bóveda y bordes del piso.

- Por los boquetes se ve la nada, que lastima al tocarla. El centro de los pasillos y de las salas nunca se rompe.
- Alrededor hay **piedra antigua agrietada**, con venas que brillan y laten y partículas que salen de ella. Adentro flotan escombros.
- Cuanto más avanzada la corrida (y más alta la dificultad), más boquetes y más grandes: de 25 a 100 (`VoidMazes.layOut`).

**Cómo está hecho:**

- `VoidMazes` guarda el plano en el mapa de laberintos de Thaumcraft, corrido 500000 chunks. En su lugar real solo marca la arena del jefe, que es lo que buscan la cerradura y la regla de no construir.
- `VoidMazeBuilder` calcula cada bloque a partir de su posición, así los chunks encajan en cualquier orden.
- Todo lo que queda contra el laberinto por fuera es nada, así que no hay forma de salir.
- Los laberintos empezados antes de este cambio siguen con el generador viejo.
- Texturas de la piedra agrietada: `addons/void-expeditions/tools/gen_cracked_stone.py`.

**Laberinto vivo:** desde la mitad de la corrida, el vacío ya digirió la piedra.

- El primer encuentro es siempre de Grietas. Cambia al pasar el 40 % de la corrida: con 3 encuentros, en el segundo; con 5, en el tercero; con 7, en el cuarto (`VoidStyle`).
- Es el mismo laberinto, con paredes que se hinchan, costillas de hueso, tentáculos alrededor de las salas y la mitad de los boquetes. Quedan restos de piedra antigua.
- El jefe pelea bajo un ojo enorme. El piso de su arena y el de la sala del portal siguen siendo de piedra, para que ahí no aparezcan criaturas.
- Bloques nuevos: carne del vacío, carne del vacío con venas, hueso del vacío y nódulo del vacío, que da luz. Texturas: `addons/void-expeditions/tools/gen_living_blocks.py`.

**Islas a la deriva:** al final de la corrida (desde el 80 %) el laberinto ya se desarmó.

- Con 3 o 5 encuentros, es el último; con 7, los dos últimos.
- Mismo recorrido, sin paredes ni techo: islas y puentes con arcos rotos, columnas en ruinas e islotes alrededor. El jefe pelea bajo un agujero negro.
- Caerse devuelve al último bloque firme que se pisó, con 5 de daño que ignora la armadura. Si se cae un jefe, vuelve al centro de su arena (`VoidFalls`).
- Si el jugador no pisó nada firme en ese laberinto, vuelve al portal de su encuentro (`Expeditions.portal`). El rescate no corre hasta que el cliente terminó de llegar: hasta entonces puede seguir con la altura del mundo de origen, que en un superplano es Y -59.
- El cielo de nubes y estrellas lo dibuja `VoidSky` con el shader `void_sky`, solo en este estilo, que también aleja la niebla.

## Sonidos

Todos son propios, sintetizados desde cero por `tools/gen_dungeon_sounds.py` (necesita numpy, scipy y ffmpeg). Se registran en `VESounds`, salvo los de la cerradura y la trampa, que son bloques de Thaumcraft y están en `SoundsTC`.

- **Ambiente:** un bucle de 24 s por estilo (Grietas, Laberinto vivo, Islas). `ExpeditionAmbience` funde uno con otro cuando cambia el estilo. Se regula con el volumen de Ambiente.
- **Cerradura del jefe:** `TileEldritchLock` toca un golpe por cada cubo que se retrae (cada 5 ticks), uno más pesado cuando se completa una vuelta (cada 20) y el portazo al abrirse. Si cambia el ritmo de `TileEldritchLockRenderer`, hay que cambiarlo ahí también.
- **Caída:** susurros al pasar por debajo de las islas y un golpe al volver (`VoidFalls`).
- **Trampa rúnica, paso de encuentro y victoria:** `TileEldritchTrap` y `Expeditions`.
- **Bloques:** carne, hueso y nódulo del vacío tienen su propio sonido al pisarlos, golpearlos, ponerlos y romperlos.

## Tienda (Terminal, con Fragmentos del Vacío)

Se compra antes de cada corrida y se gasta al empezarla. La tienda está cerrada durante una corrida.

- **Vida extra (6):** la primera muerte de la próxima corrida no la termina. Funciona como un tótem.
- **Perk inicial (4):** empezás la próxima corrida con el perk que elijas (cualquiera menos los malditos).
- **Foco del vacío (15):** un foco avanzado con un medio y uno o dos efectos al azar, con ajustes al azar. **Te lo quedás.** Uno por corrida.

## Perks

Los numéricos se acumulan si salen de nuevo. Los que hacen algo especial no se vuelven a ofrecer si ya los tenés, y en cada oferta sale como mucho un maldito.

- **De jugador:** Vitalidad, Baluarte, Presteza, Fuerza, Firmeza y Fortuna.
- **De caster:** Ahorro de vis, Potencia y Lanzamiento rápido.
- **De aura:**
  - Sifón de vis: el aura a tu alrededor se recarga.
  - Guarda de flux: limpia el flux a tu alrededor.
- **De warp:**
  - Guarda del warp: sin eventos de warp.
  - Mente clara: cada portal borra el warp temporal.
- **De utilidad:**
  - Ojo nocturno: visión nocturna.
  - Sentir el sello: los sellos brillan.
  - Brújula del vacío: flecha y distancia al portal en la barra de acción.
- **Malditos:**
  - Pacto de sangre: +50% de poder, −2 corazones.
  - Cañón de cristal: +4 de daño, −4 de armadura.
  - Frenesí: −35% de enfriamiento, +20% de vis.

## Lo que se agregó a Thaumcraft

- **`thaumcraft.api.maze`** (`MazeWorlds` e `IMazeWorld`): una dimensión puede reutilizar los laberintos del Outer Lands. Decide qué celdas son suyas, qué va en la sala de la llave y adónde lleva el portal. También puede construir sus chunks con un generador propio (`generateChunk`).
  - El vacío de Susurros ahora se registra por acá (`VoidMazeWorld`).
  - Los addons usan las celdas desde `MazeWorlds.ADDON_START`.
- **`thaumcraft.api.casters.CasterModifiers`:** descuento de vis, multiplicador de poder y de enfriamiento que no vienen del equipo.
- **`thaumcraft.api.events.WarpEventCheck`:** un evento cancelable antes de cada chequeo de eventos de warp.
- **Investigaciones de otros mods:** `ResearchManager` ahora encuentra los archivos de investigación de otros mods (antes solo veía los de Thaumcraft).
- **Arreglo:** `PacketWarpMessage` impedía arrancar un servidor dedicado (nombraba al jugador del cliente).

## Pantallas

- **`GateScreen`:** la base de las tres (`TerminalScreen`, `ShopScreen` y `PerkChoiceScreen`). Dibujan sobre un lienzo de 480×270 que se achica si la ventana es más chica.
- **Texturas:** `tools/gen_gate_gui.py` las arma con el obsidiantile, el metal del vacío y el cielo de investigación de Thaumcraft.
- **Íconos de los perks:** cada `Perk` tiene un aspecto, y se dibuja su símbolo.
- **Límite:** el anillo tiene 16 lugares. Con más de 16 perks no malditos, los que sobran no se ofrecen como inicial.

## Lo que falta

- Texturas propias para el sello y la moneda, que usan los objetos eldritch. Las de la puerta y sus bloques salen de `tools/gen_gate_textures.py`.
- Probarlo jugando. En un servidor dedicado arranca, carga la investigación y crea la dimensión. Lo más incierto: caer bien al lado del portal, que el jefe del último laberinto se cuente bien y el balance de precios y perks.
- Los ítems de Curios se caen al morir: solo se conserva el inventario normal.
