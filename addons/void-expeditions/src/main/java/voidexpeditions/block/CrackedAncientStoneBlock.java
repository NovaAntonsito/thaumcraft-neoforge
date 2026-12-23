package voidexpeditions.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Ancient stone the void has cracked. Its veins glow (the model does that) and motes of void drift out of them. */
public class CrackedAncientStoneBlock extends Block {
    public CrackedAncientStoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(6) != 0) return;
        Direction d = Direction.getRandom(random);
        BlockPos out = pos.relative(d);
        if (level.getBlockState(out).isSolidRender(level, out)) return;
        double x = pos.getX() + 0.5 + (d.getStepX() != 0 ? d.getStepX() * 0.55 : random.nextDouble() - 0.5);
        double y = pos.getY() + 0.5 + (d.getStepY() != 0 ? d.getStepY() * 0.55 : random.nextDouble() - 0.5);
        double z = pos.getZ() + 0.5 + (d.getStepZ() != 0 ? d.getStepZ() * 0.55 : random.nextDouble() - 0.5);
        level.addParticle(ParticleTypes.REVERSE_PORTAL, x, y, z,
                d.getStepX() * 0.03, d.getStepY() * 0.03 + 0.01, d.getStepZ() * 0.03);
    }
}
