package thaumcraft.common.container;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.registry.TCMenus;
import thaumcraft.common.tiles.crafting.TileInfusionGuide;
import thaumcraft.common.tiles.crafting.TileInfusionMatrix;

/**
 * The infusion guide's book: how much of each aspect the matrix nearby can draw, refreshed once a second. The recipes,
 * the research and the items are already known to the client. No slots. Not in Thaumcraft.
 */
public class ContainerInfusionGuide extends AbstractContainerMenu {
    /** Every aspect, in registration order, the same on both sides. */
    public static final List<Aspect> ORDER = List.copyOf(Aspect.aspects.values());

    public final BlockPos pos;
    private final Level level;
    /** Totals per aspect in ORDER, each sent as two 15-bit halves. */
    private final int[] amounts = new int[ORDER.size()];
    private int ticks;

    public ContainerInfusionGuide(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos());
    }

    public ContainerInfusionGuide(int id, Inventory inventory, BlockPos pos) {
        super(TCMenus.INFUSION_GUIDE.get(), id);
        this.pos = pos;
        this.level = inventory.player.level();
        for (int i = 0; i < amounts.length; i++) {
            half(i, 0);
            half(i, 15);
        }
        if (!level.isClientSide) refresh();
    }

    private void half(int i, int shift) {
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return (amounts[i] >> shift) & 0x7FFF;
            }

            @Override
            public void set(int v) {
                amounts[i] = (amounts[i] & ~(0x7FFF << shift)) | ((v & 0x7FFF) << shift);
            }
        });
    }

    private void refresh() {
        TileInfusionMatrix matrix = TileInfusionGuide.findMatrix(level, pos);
        AspectList found = matrix == null ? new AspectList() : TileInfusionGuide.essentiaFor(matrix, null);
        for (int i = 0; i < amounts.length; i++) {
            amounts[i] = found.getAmount(ORDER.get(i));
        }
    }

    public int amount(Aspect aspect) {
        int i = ORDER.indexOf(aspect);
        return i < 0 ? 0 : amounts[i];
    }

    @Override
    public void broadcastChanges() {
        if (!level.isClientSide && ++ticks % 20 == 0) refresh();
        super.broadcastChanges();
    }

    public void confirm(ServerPlayer player, ResourceLocation recipe) {
        if (level.getBlockEntity(pos) instanceof TileInfusionGuide guide && guide.place(player, recipe)) {
            player.closeContainer();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return level.getBlockState(pos).is(ConfigBlocks.infusionGuide.get())
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
