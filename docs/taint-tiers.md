# Tiers de infestación y estructuras del taint

No están en Thaumcraft. Cada semilla de taint lleva su propia infestación (`TaintColony`), que sube de tier y hace crecer estructuras.

## Tiers

| | 1. Brote | 2. Colonia | 3. Corazón |
|---|---|---|---|
| Bloques infectados | 0 | 400 | 2000 |
| Flux (% del aura base, promedio de 3x3 chunks) | 0 | 12 % | 30 % |
| Además | | 10 min en tier 1 | 10 min en tier 2, un vientre y un ojo vivos |
| Alcance desde la semilla | 32 | 48 | 64 |
| Velocidad (contagio y estructuras) | x1 | x1,5 | x2 |
| Tope de mobs infestados | 4 | 7 | 10 |

- De 3 a 2: matar el corazón. No crece otro por 20 minutos.
- De 2 a 1: romper el vientre y bajar el flux a menos de la mitad del que pide el tier 2.
- Si muere la semilla, el taint se seca como siempre. Con un corazón vivo, la semilla vuelve a crecer a los 30 segundos.

Los números están en la sección `taint_tiers` de la configuración. `enabled = false` deja las semillas como en el original.

`TaintHelper.getTier(level, pos)` da el tier de un lugar: 0 fuera del taint, 1 a 3 adentro.

## Estructuras

Cada una es un plano de bloques de taint (`TaintStructure`) con un núcleo que brilla (`BlockTaintStructure`). Romper el núcleo derrumba el resto.

| Estructura | Tier | Qué hace |
|---|---|---|
| Raíz sorbedora (`siphon`) | 1 | Chupa vis del chunk vecino que más tiene y la devuelve como flux. Si hay un cristal de vis cerca crece encima y se lo come. |
| Mortero de esporas (`mortar`) | 1 | Tira 5 esporas a terreno sano, a entre 8 y 24 bloques. No infecta madera ni nada construido. A veces sale una lepisma o un endermite. |
| Vientre incubador (`womb`) | 2 | Pare mobs infestados del tier de la zona, con jugadores cerca. Zombi, araña y lepisma nacen ya transformados. |
| Ojo vigía (`watcher`) | 2 | Ve jugadores a 24 bloques (32 en tier 3), alerta a los mobs, marca el piso y 1,4 s después saca tentáculos. |
| Costillar guardián (`ribcage`) | 3 | Se cierra 5 s cuando atacan a la semilla y frena el daño. Después queda abierto 5 s. |
| Fuelle de miasma (`bellows`) | 3 | Reparte flux por los chunks de alrededor y envenena a quien esté a menos de 11 bloques. |
| Corazón madre (`heart`) | 3 | Jefe de 300 de vida. Se abre 4 s cada 12; cerrado recibe un quinto del daño. Cura a la semilla y tiende venas hasta cada estructura. |

## Sonidos

- Cada tier tiene su ambiente en loop (`taint_zone1` a `taint_zone3`), que entra y sale de a poco. Al entrar suena un aviso, y cada tanto algo gotea o gime cerca. Usan el volumen "Ambiente".
- El corazón late cada 1,5 s, a la vez que el modelo, y se escucha en todo el alcance del tier 3: más fuerte cuanto más cerca.
- Los avisos duran lo mismo que el ataque que anuncian: 1,4 s el ojo vigía y 1,6 s el mortero.

Salen todos de `tools/gen_taint_zone_sounds.py`, sin grabaciones.

## Probarlo en el juego

- `/thaumcraft taint tier <1-3>`: arma en el momento una infestación de ese tier.
- `/thaumcraft taint grow <estructura>`: hace crecer una estructura.
- `/thaumcraft taint info`: tier, bloques, flux, mobs y estructuras de la semilla más cercana.

Los núcleos también están en el inventario creativo: al ponerlos crece la estructura entera.

Las texturas salen de `tools/gen_taint_structures.py`.
