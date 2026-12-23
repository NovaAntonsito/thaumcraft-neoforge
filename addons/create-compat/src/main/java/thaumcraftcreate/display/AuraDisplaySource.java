package thaumcraftcreate.display;

import java.util.List;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;
import thaumcraft.api.aura.AuraHelper;

/** The vis and the flux of the chunk the block is in, a line each. */
public class AuraDisplaySource extends DisplaySource {
    @Override
    public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        Level level = context.level();
        BlockPos pos = context.getSourcePos();
        return List.of(
                Component.translatable("thaumcraftcreate.display.vis", Math.round(AuraHelper.getVis(level, pos)), AuraHelper.getAuraBase(level, pos)),
                Component.translatable("thaumcraftcreate.display.flux", Math.round(AuraHelper.getFlux(level, pos))));
    }
}
