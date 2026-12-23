package thaumcraftcreate.display;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.entity.BlockEntity;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.common.tiles.essentia.TileAlembic;
import thaumcraft.common.tiles.essentia.TileEssentiaTerminal;
import thaumcraft.common.tiles.essentia.TileJarFillable;

/** The essentia a block holds, a line for each aspect, most first. An essentia terminal lists its whole network. */
public class EssentiaDisplaySource extends DisplaySource {
    @Override
    public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        BlockEntity te = context.getSourceBlockEntity();
        AspectList essentia = essentiaIn(te);
        if (essentia == null) return EMPTY;
        List<MutableComponent> lines = new ArrayList<>();
        for (Aspect aspect : essentia.getAspectsSortedByAmount()) {
            if (aspect == null || essentia.getAmount(aspect) <= 0) continue;
            if (lines.size() == stats.maxRows()) break;
            String amount = Integer.toString(essentia.getAmount(aspect));
            int capacity = capacityOf(te);
            lines.add(Component.literal(aspect.getName() + " " + (capacity > 0 ? amount + "/" + capacity : amount)));
        }
        return lines.isEmpty() ? List.of(Component.translatable("thaumcraftcreate.display.empty")) : lines;
    }

    private static AspectList essentiaIn(BlockEntity te) {
        if (te instanceof TileEssentiaTerminal) {
            AspectList total = new AspectList();
            for (TileJarFillable jar : TileEssentiaTerminal.findJars(te.getLevel(), te.getBlockPos())) {
                total.add(jar.getAspects());
            }
            return total;
        }
        return te instanceof IAspectContainer container ? container.getAspects() : null;
    }

    /** Only for what holds a single aspect. */
    private static int capacityOf(BlockEntity te) {
        if (te instanceof TileJarFillable) return TileJarFillable.CAPACITY;
        if (te instanceof TileAlembic alembic) return alembic.maxAmount;
        return 0;
    }
}
