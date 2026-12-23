package thaumcraftcreate.essentia;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.tiles.TileThaumcraft;

/**
 * Holds one kind of essentia, counted in millibuckets so that pipes can move any amount of it.
 * Liquefying, it draws essentia at one end like a jar does and pipes can only take fluid from the other.
 * Precipitating, pipes can only put fluid in and the essentia is there for tubes and jars to draw.
 */
public class EssentiaTransfuserBlockEntity extends TileThaumcraft implements IAspectContainer, IEssentiaTransport {
    public static final int CAPACITY = 1000;
    /** As strong as a centrifuge's: enough to empty jars, labelled ones too. */
    private static final int SUCTION = 128;

    @Nullable
    private Aspect aspect;
    private int millibuckets;
    private int count;
    /** Pipes change the contents every tick; clients hear about it four times a second. */
    private boolean needsSync;
    private final IFluidHandler fluidHandler = new Handler();

    public EssentiaTransfuserBlockEntity(BlockPos pos, BlockState state) {
        super(CCEssentia.TRANSFUSER_BE.get(), pos, state);
    }

    @Override
    protected void readSyncNBT(CompoundTag tag, HolderLookup.Provider registries) {
        aspect = Aspect.getAspect(tag.getString("Aspect"));
        millibuckets = aspect == null ? 0 : tag.getInt("Amount");
    }

    @Override
    protected void writeSyncNBT(CompoundTag tag, HolderLookup.Provider registries) {
        if (aspect == null) return;
        tag.putString("Aspect", aspect.getTag());
        tag.putInt("Amount", millibuckets);
    }

    // ---- contents ----

    @Nullable
    public Aspect getAspect() {
        return aspect;
    }

    /** Whole points of essentia inside. */
    public int getPoints() {
        return millibuckets / CCEssentia.MB_PER_POINT;
    }

    public float getFill() {
        return millibuckets / (float) CAPACITY;
    }

    int getComparatorLevel() {
        return Mth.lerpDiscrete(getFill(), 0, 15);
    }

    private boolean isLiquefying() {
        return getBlockState().getValue(EssentiaTransfuserBlock.LIQUEFYING);
    }

    private Direction essentiaSide() {
        return getBlockState().getValue(EssentiaTransfuserBlock.FACING);
    }

    private void setContents(@Nullable Aspect newAspect, int amount) {
        aspect = amount > 0 ? newAspect : null;
        millibuckets = amount;
        needsSync = true;
        setChanged();
    }

    private int roomFor(Aspect incoming) {
        if (aspect == null || aspect == incoming) return CAPACITY - millibuckets;
        // Less than a point of another essentia can never leave as essentia, so it gives way.
        return !isLiquefying() && getPoints() == 0 ? CAPACITY : 0;
    }

    private void add(Aspect incoming, int amount) {
        setContents(incoming, (aspect == incoming ? millibuckets : 0) + amount);
    }

    // ---- essentia into fluid ----

    static void serverTick(Level level, BlockPos pos, BlockState state, EssentiaTransfuserBlockEntity te) {
        if (++te.count % 5 != 0) return;
        if (te.isLiquefying()) te.drawEssentia();
        if (te.needsSync) {
            te.needsSync = false;
            te.syncTile(false);
        }
    }

    /** The same way a jar fills itself, see TileJarFillable.fillJar. */
    private void drawEssentia() {
        Direction side = essentiaSide();
        Direction back = side.getOpposite();
        int suction = getSuctionAmount(side);
        BlockEntity te = ThaumcraftApiHelper.getConnectableTile(level, worldPosition, side);
        if (suction <= 0 || !(te instanceof IEssentiaTransport source) || !source.canOutputTo(back)
                || source.getSuctionAmount(back) >= suction || suction < source.getMinimumSuction()) {
            return;
        }
        Aspect wanted = aspect != null ? aspect : source.getEssentiaAmount(back) > 0 ? source.getEssentiaType(back) : null;
        if (wanted == null) return;
        int taken = source.takeEssentia(wanted, 1, back);
        if (taken > 0) add(wanted, taken * CCEssentia.MB_PER_POINT);
    }

    // ---- fluid side ----

    /** The capability: there is one at the fluid end only (and for whoever asks without a side). */
    @Nullable
    IFluidHandler getFluidHandler(@Nullable Direction side) {
        return side == null || side == essentiaSide().getOpposite() ? fluidHandler : null;
    }

    private class Handler implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return aspect == null ? FluidStack.EMPTY : CCEssentia.fluid(aspect, millibuckets);
        }

        @Override
        public int getTankCapacity(int tank) {
            return CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return CCEssentia.aspectOf(stack) != null;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            Aspect incoming = CCEssentia.aspectOf(resource);
            if (incoming == null || isLiquefying() || gettingPower()) return 0;
            int filled = Math.min(resource.getAmount(), roomFor(incoming));
            if (filled > 0 && action.execute()) add(incoming, filled);
            return filled;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return aspect != null && CCEssentia.aspectOf(resource) == aspect ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (aspect == null || !isLiquefying() || gettingPower()) return FluidStack.EMPTY;
            int drained = Math.min(maxDrain, millibuckets);
            if (drained <= 0) return FluidStack.EMPTY;
            FluidStack out = CCEssentia.fluid(aspect, drained);
            if (action.execute()) setContents(aspect, millibuckets - drained);
            return out;
        }
    }

    // ---- IEssentiaTransport ----

    @Override
    public boolean isConnectable(Direction face) {
        return face == essentiaSide();
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return isConnectable(face) && isLiquefying();
    }

    @Override
    public boolean canOutputTo(Direction face) {
        return isConnectable(face) && !isLiquefying() && !gettingPower();
    }

    @Override
    public void setSuction(@Nullable Aspect aspect, int amount) {
    }

    @Nullable
    @Override
    public Aspect getSuctionType(Direction face) {
        return isLiquefying() ? aspect : null;
    }

    @Override
    public int getSuctionAmount(Direction face) {
        return isLiquefying() && !gettingPower() && millibuckets + CCEssentia.MB_PER_POINT <= CAPACITY ? SUCTION : 0;
    }

    @Override
    public int takeEssentia(Aspect wanted, int amount, Direction face) {
        return canOutputTo(face) && takeFromContainer(wanted, amount) ? amount : 0;
    }

    @Override
    public int addEssentia(Aspect incoming, int amount, Direction face) {
        return canInputFrom(face) && !gettingPower() ? amount - addToContainer(incoming, amount) : 0;
    }

    @Nullable
    @Override
    public Aspect getEssentiaType(Direction face) {
        return getPoints() > 0 ? aspect : null;
    }

    @Override
    public int getEssentiaAmount(Direction face) {
        return getPoints();
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    // ---- IAspectContainer: also what goggles, Jade and display links show ----

    @Override
    public AspectList getAspects() {
        return getPoints() > 0 ? new AspectList().add(aspect, getPoints()) : new AspectList();
    }

    @Override
    public void setAspects(AspectList aspects) {
    }

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return roomFor(tag) >= CCEssentia.MB_PER_POINT;
    }

    @Override
    public int addToContainer(Aspect tag, int amount) {
        int added = Math.min(amount, roomFor(tag) / CCEssentia.MB_PER_POINT);
        if (added > 0) add(tag, added * CCEssentia.MB_PER_POINT);
        return amount - Math.max(added, 0);
    }

    @Override
    public boolean takeFromContainer(Aspect tag, int amount) {
        if (amount <= 0 || !doesContainerContainAmount(tag, amount)) return false;
        setContents(aspect, millibuckets - amount * CCEssentia.MB_PER_POINT);
        return true;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amount) {
        return containerContains(tag) >= amount;
    }

    @Override
    public int containerContains(Aspect tag) {
        return tag == aspect ? getPoints() : 0;
    }
}
