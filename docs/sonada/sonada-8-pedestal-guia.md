# Versión soñada 8: pedestal guía

No está en Thaumcraft. Es un bloque que muestra las infusiones que conocés y pone los ingredientes en los pedestales del altar.

## Qué hace

- **Bloque** (`infusion_guide`): una matriz rúnica chica partida en dos, con un nitor en el medio y un libro abierto flotando arriba. Alrededor giran las esencias de la última receta.
- **Dónde va**: a 10 bloques o menos de la matriz (8 en altura). Si hay varias, usa la más cercana.
- **Ventana** (clic derecho): un libro con números y colores. Verde alcanza, naranja alcanza en parte, rojo no hay. El texto completo sale al pasar el mouse.
  - Izquierda: las infusiones investigadas, con cuántos ingredientes tenés (`6/7`). Primero las que están listas. **✓ Listas** muestra solo esas.
  - Derecha: cómo quedan los ingredientes, la **inestabilidad escrita** con su color, cuántos pedestales hacen falta y cuánta esencia hay en los frascos.
- **Confirmar**:
  1. La ventana se cierra.
  2. Los ítems salen de tu inventario, dan una vuelta al libro y vuelan a los pedestales.
  3. Si faltan ingredientes, pone los que tenés y marca los otros con un fantasma y un recuadro rojo.
- **Esencias**: solo se indican, el bloque no las mueve. Arriba del frasco más cercano de cada una sale cuánto hay y cuánto pide la receta (`12/25`) y cuánto falta (`-13`). Si no hay ninguno, el cartel sale arriba del libro.
- Los carteles se borran cuando arranca la infusión, o con Shift + clic derecho con la mano vacía.

## Receta

Mesa de trabajo arcana, 50 de vis y un cristal de cada primordial. Se ve en la investigación de infusión, después de fabricar la matriz.

| | | |
|---|---|---|
| Ladrillo arcano | Libro | Ladrillo arcano |
| | Nitor (cualquier color) | |
| Ladrillo arcano | | Ladrillo arcano |

## Detalles

- Los ítems que ya están donde sirven se quedan. Los que no son de la receta vuelven a tu inventario, porque la matriz los contaría como ingredientes.
- Reparte los ítems en pedestales opuestos, para no sumar inestabilidad.
- Cuenta la esencia igual que la matriz: frascos a 12 bloques y espejos de esencia.
- Mientras vuelan, los ítems son del bloque: se guardan con el mundo, y si lo rompés, caen ahí.
- Las infusiones de encantamiento usan la primera herramienta que sirva de tu inventario.

## Código

- `InfusionPlan`: decide de dónde sale cada ingrediente. Lo usan la ventana y el servidor, así cuentan lo mismo.
- `TileInfusionGuide`: busca la matriz, reparte, hace volar los ítems y mantiene los carteles.
- `ContainerInfusionGuide` y `PacketInfusionGuideToServer`: mandan las esencias al cliente y la receta confirmada al servidor.
- `GuiInfusionGuide` y `TileInfusionGuideRenderer`: la ventana y el dibujo en el mundo.
- `tools/gen_infusion_guide.py` genera la textura del libro y el sello naranja.
