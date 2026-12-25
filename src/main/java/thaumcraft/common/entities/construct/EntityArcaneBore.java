package thaumcraft.common.entities.construct;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.ThaumcraftInvHelper;
import thaumcraft.common.blocks.devices.BlockActivatorRail;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.container.ContainerArcaneBore;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.enchantment.EnumInfusionEnchantment;
import thaumcraft.common.lib.network.fx.PacketFXBoreDig;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.world.aura.AuraHandler;

/**
 * Port of EntityArcaneBore: with a pickaxe and a redstone signal under it, it digs a tunnel ahead, a quarter of a vis
 * per block. The pickaxe sets the size and speed, and its enchantments work.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public class EntityArcaneBore extends EntityPlacedConstruct {
    private static final GameProfile PROFILE = new GameProfile(UUID.nameUUIDFromBytes("FakeThaumcraftBore".getBytes()), "FakeThaumcraftBore");
    private static final EntityDataAccessor<Direction> FACING = SynchedEntityData.defineId(EntityArcaneBore.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Boolean> ACTIVE = SynchedEntityData.defineId(EntityArcaneBore.class, EntityDataSerializers.BOOLEAN);
    private static final byte EVENT_DIGGING = 16;
    private static final byte EVENT_IDLE = 17;
    /** The book: 1 vis every 4 blocks. A cast to byte made it 1 per block in the original. */
    private static final float DIG_COST = 0.25f;
    private static final float MAX_CHARGE = 10.0f;
    private static final int BLOCKS_PER_DURABILITY = 50;

    /** While a bore breaks a block, where its drops go. */
    @Nullable
    private static List<ItemStack> collecting;

    private BlockPos digTarget;
    private BlockPos digTargetPrev;
    private int digDelay;
    private int breakCounter;
    private int soundDelay;
    private int spiral;
    private float currentRadius;
    private float charge;
    /** Client only: whether to show the beam, and the block being dug. */
    public boolean clientDigging;
    private BlockPos fxPos;
    private int fxDelay;
    private int fxTicks;

    public EntityArcaneBore(EntityType<? extends EntityArcaneBore> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 50.0).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FACING, Direction.NORTH);
        builder.define(ACTIVE, false);
    }

    // ---- Ticking ----

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (fxTicks > 0) {
                --fxTicks;
                digFx();
            }
        } else if (isAlive()) {
            serverTick();
        }
    }

    private void serverTick() {
        setYRot(getYHeadRot());
        if (tickCount % 50 == 0) {
            heal(1.0f);
        }
        if (tickCount % 10 == 0 && charge < MAX_CHARGE) {
            charge += AuraHandler.drainVis(level(), blockPosition(), MAX_CHARGE - charge, false);
        }
        BlockState rail = getRail();
        if (rail != null) {
            if (rail.getBlock() instanceof BlockActivatorRail) {
                setActive(!rail.getValue(BlockActivatorRail.POWERED));
            }
        } else if (!isPassenger()) {
            setActive(level().hasNeighborSignal(blockPosition().below()));
        }
        ItemStack pick = getMainHandItem();
        if (!pick.isEmpty()) {
            // Void and other self-repairing pickaxes work on it.
            pick.inventoryTick(level(), this, 0, true);
        }
        if (soundDelay > 0) {
            --soundDelay;
        }
        Direction facing = getFacing();
        if (!isActive() || !validInventory()) {
            digTarget = null;
            getLookControl().setLookAt(getX() + facing.getStepX(), getEyeY() + facing.getStepY(), getZ() + facing.getStepZ(), 10.0f, 90.0f);
            return;
        }
        if (digTarget != null && charge >= DIG_COST) {
            getLookControl().setLookAt(digTarget.getX() + 0.5, digTarget.getY() + 0.5, digTarget.getZ() + 0.5, 10.0f, 90.0f);
            if (digDelay-- <= 0 && dig()) {
                charge -= DIG_COST;
                if (soundDelay <= 0) {
                    soundDelay = 24 + random.nextInt(3);
                    playSound(SoundsTC.RUMBLE.get(), 0.25f, 0.9f + random.nextFloat() * 0.2f);
                }
            }
        }
        if (digTarget == null) {
            findNextBlockToDig();
            if (digTarget != null) {
                level().broadcastEntityEvent(this, EVENT_DIGGING);
                PacketDistributor.sendToPlayersNear((ServerLevel) level(), null, digTarget.getX(), digTarget.getY(), digTarget.getZ(), 32.0,
                        new PacketFXBoreDig(digTarget, getId(), digDelay));
            } else {
                level().broadcastEntityEvent(this, EVENT_IDLE);
                getLookControl().setLookAt(getX() + facing.getStepX(), getEyeY() + facing.getStepY(), getZ() + facing.getStepZ(), 10.0f, 90.0f);
            }
        }
    }

    // ---- The pickaxe ----

    public static boolean isPickaxe(ItemStack stack) {
        return stack.is(ItemTags.PICKAXES) || stack.canPerformAction(ItemAbilities.PICKAXE_DIG);
    }

    /** It stops one use before breaking the pickaxe. */
    public boolean isWornOut() {
        ItemStack pick = getMainHandItem();
        return pick.isDamageableItem() && pick.getDamageValue() + 1 >= pick.getMaxDamage();
    }

    public boolean validInventory() {
        return isPickaxe(getMainHandItem()) && !isWornOut();
    }

    public int getDigRadius() {
        int r = 0;
        ItemStack pick = getMainHandItem();
        if (isPickaxe(pick)) {
            r = pick.getEnchantmentValue() / 3 + EnumInfusionEnchantment.getInfusionEnchantmentLevel(pick, EnumInfusionEnchantment.DESTRUCTIVE) * 2;
        }
        return Math.max(r, 2);
    }

    public int getDigDepth() {
        return getDigRadius() * 8 + EnumInfusionEnchantment.getInfusionEnchantmentLevel(getMainHandItem(), EnumInfusionEnchantment.BURROWING) * 16;
    }

    private int getEnchantment(ResourceKey<Enchantment> enchantment) {
        return getMainHandItem().getEnchantmentLevel(registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment));
    }

    public int getFortune() {
        return validInventory() ? Math.max(getEnchantment(Enchantments.FORTUNE),
                EnumInfusionEnchantment.getInfusionEnchantmentLevel(getMainHandItem(), EnumInfusionEnchantment.SOUNDING)) : 0;
    }

    public int getDigSpeed(BlockState state) {
        return validInventory() ? (int) (getMainHandItem().getDestroySpeed(state) / 2.0f) + getEnchantment(Enchantments.EFFICIENCY) : 0;
    }

    public int getRefining() {
        return EnumInfusionEnchantment.getInfusionEnchantmentLevel(getMainHandItem(), EnumInfusionEnchantment.REFINING);
    }

    public boolean hasSilkTouch() {
        return getEnchantment(Enchantments.SILK_TOUCH) > 0;
    }

    // ---- Digging ----

    /** Breaks the target through a fake player. Whether it did. */
    private boolean dig() {
        BlockPos pos = digTarget;
        digTarget = null;
        ServerLevel level = (ServerLevel) level();
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        FakePlayer player = FakePlayerFactory.get(level, PROFILE);
        player.moveTo(getX(), getY(), getZ(), getYRot(), getXRot());
        player.setItemInHand(InteractionHand.MAIN_HAND, getMainHandItem());
        List<ItemStack> items = new ArrayList<>();
        boolean dug;
        try {
            // Sneaking for the break event: Destructive and Burrowing already count for the size of the tunnel.
            player.setShiftKeyDown(true);
            boolean denied = CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, state).isCanceled();
            player.setShiftKeyDown(false);
            collecting = items;
            dug = !denied && BlockUtils.harvestBlock(level, player, pos, false, false, hasSilkTouch() ? 0 : getFortune(), true);
        } finally {
            collecting = null;
            player.setShiftKeyDown(false);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        if (!dug) {
            // Protected: the original erased it anyway. Look elsewhere.
            nextInSpiral();
            return false;
        }
        // What was inside it, or fell off it.
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.5))) {
            items.add(item.getItem().copy());
            item.discard();
        }
        items.forEach(this::output);
        // Ice leaves water.
        if (!level.getBlockState(pos).isAir()) {
            level.removeBlock(pos, false);
        }
        if (++breakCounter >= BLOCKS_PER_DURABILITY) {
            breakCounter -= BLOCKS_PER_DURABILITY;
            getMainHandItem().hurtAndBreak(1, this, EquipmentSlot.MAINHAND);
        }
        return true;
    }

    /** After everything else changed the drops: Refining and the rare earths are in ToolEvents. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void collectDrops(BlockDropsEvent event) {
        if (collecting != null && event.getBreaker() instanceof FakePlayer player && player.getGameProfile().equals(PROFILE)) {
            for (ItemEntity item : event.getDrops()) {
                collecting.add(item.getItem());
            }
            event.getDrops().clear();
        }
    }

    /** Into an inventory next to it, or thrown out of its back. */
    private void output(ItemStack stack) {
        BlockPos pos = blockPosition();
        for (Direction side : Direction.values()) {
            if (ThaumcraftInvHelper.getItemHandlerAt(level(), pos.relative(side), side.getOpposite()) != null) {
                InventoryUtils.ejectStackAt(level(), pos, side, stack);
                return;
            }
        }
        InventoryUtils.ejectStackAt(level(), pos, getFacing().getOpposite(), stack);
    }

    /** Looks for the first block along the tunnel from the current point of the spiral, then moves to the next point. */
    private void findNextBlockToDig() {
        int radius = getDigRadius();
        if (digTargetPrev == null || distanceToSqr(Vec3.atCenterOf(digTargetPrev)) > (radius + 1) * (radius + 1)) {
            digTargetPrev = blockPosition();
        }
        Direction facing = getFacing();
        int depth = getDigDepth();
        // Never makes chunks load.
        while (depth > 0 && !level().hasChunkAt(digTargetPrev.relative(facing, depth))) {
            depth -= 16;
        }
        BlockHitResult hit = depth <= 0 ? null : firstBlock(Vec3.atCenterOf(digTargetPrev), digTargetPrev.relative(facing, depth));
        if (hit != null) {
            // What is in the way of the beam goes first.
            hit = firstBlock(getEyePosition().add(facing.getStepX(), facing.getStepY(), facing.getStepZ()), hit.getBlockPos());
        }
        if (hit != null) {
            BlockPos pos = hit.getBlockPos();
            BlockState state = level().getBlockState(pos);
            float hardness = state.getDestroySpeed(level(), pos);
            if (hardness >= 0.0f && !pos.equals(blockPosition()) && !pos.equals(blockPosition().below())) {
                int speed = getDigSpeed(state);
                digDelay = Math.max(1, Math.max(10 - speed, (int) (hardness * 2.0f) - speed * 2));
                digTarget = pos;
                return;
            }
        }
        nextInSpiral();
    }

    @Nullable
    private BlockHitResult firstBlock(Vec3 from, BlockPos to) {
        BlockHitResult hit = level().clip(new ClipContext(from, Vec3.atCenterOf(to), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS ? null : hit;
    }

    /** The points of the tunnel's face, in growing circles around the bore's axis. */
    private void nextInSpiral() {
        if (digTargetPrev == null) {
            return;
        }
        int radius = getDigRadius();
        Direction facing = getFacing();
        Vec3 center = new Vec3(getBlockX() + 0.5, getEyeY(), getBlockZ() + 0.5).add(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        BlockPos next;
        do {
            currentRadius = Math.min(currentRadius, radius);
            spiral += (int) (3.0f + Math.max(0.0f, (10.0f - currentRadius) * 2.0f));
            if (spiral >= 360) {
                spiral -= 360;
                if (++currentRadius > radius) {
                    currentRadius = 0.0f;
                }
            }
            double a = currentRadius * Mth.sin(spiral * Mth.DEG_TO_RAD);
            double b = currentRadius * Mth.cos(spiral * Mth.DEG_TO_RAD);
            next = BlockPos.containing(switch (facing.getAxis()) {
                case X -> center.add(0.0, b, a);
                case Y -> center.add(a, 0.0, b);
                case Z -> center.add(a, b, 0.0);
            });
        } while (next.equals(digTargetPrev));
        digTargetPrev = next;
    }

    // ---- Being hit ----

    /** Its owner's hits turn it to face them. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof LivingEntity attacker && isOwner(attacker)) {
            Direction facing = facingTowards(attacker);
            if (!level().isClientSide && facing != Direction.DOWN) {
                setFacing(facing);
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    /** EnumFacing.getDirectionFromEntityLiving. */
    private Direction facingTowards(LivingEntity entity) {
        BlockPos pos = blockPosition();
        if (Math.abs(entity.getX() - (pos.getX() + 0.5)) < 2.0 && Math.abs(entity.getZ() - (pos.getZ() + 0.5)) < 2.0) {
            double eyes = entity.getEyeY();
            if (eyes - pos.getY() > 2.0) {
                return Direction.UP;
            }
            if (pos.getY() - eyes > 0.0) {
                return Direction.DOWN;
            }
        }
        return entity.getDirection().getOpposite();
    }

    @Override
    protected double getHeaviness() {
        return 5.0;
    }

    // ---- The owner ----

    /** It digs the way its owner was looking. */
    @Override
    protected void onPlacedBy(Player player) {
        setFacing(player.getDirection());
        setYHeadRot(getFacing().toYRot());
    }

    @Override
    protected Item getPlacer() {
        return ConfigItems.turretBore.get();
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new ContainerArcaneBore(id, inventory, this);
    }

    // ---- State ----

    public boolean isActive() {
        return entityData.get(ACTIVE);
    }

    public void setActive(boolean active) {
        entityData.set(ACTIVE, active);
    }

    public Direction getFacing() {
        return entityData.get(FACING);
    }

    /** The tunnel starts over from its middle. */
    public void setFacing(Direction facing) {
        if (facing != getFacing()) {
            entityData.set(FACING, facing);
            digTarget = null;
            digTargetPrev = null;
            spiral = 0;
            currentRadius = 0.0f;
        }
    }

    public float getCharge() {
        return charge;
    }

    public void setCharge(float charge) {
        this.charge = charge;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("charge", charge);
        tag.putString("facing", getFacing().getSerializedName());
        tag.putBoolean("active", isActive());
        tag.putInt("dug", breakCounter);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        charge = tag.getFloat("charge");
        Direction facing = Direction.byName(tag.getString("facing"));
        if (facing != null) {
            setFacing(facing);
        }
        setActive(tag.getBoolean("active"));
        breakCounter = tag.getInt("dug");
    }

    // ---- Client ----

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_DIGGING || id == EVENT_IDLE) {
            clientDigging = id == EVENT_DIGGING;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** From PacketFXBoreDig: bits of the block fly to it until it breaks. */
    public void startDigFx(BlockPos pos, int delay) {
        fxPos = pos;
        fxDelay = Math.max(1, delay);
        fxTicks = fxDelay;
    }

    private void digFx() {
        BlockState state = level().getBlockState(fxPos);
        if (!state.isAir()) {
            thaumcraft.client.fx.FXDispatcher.boreDigFx(fxPos.getX(), fxPos.getY(), fxPos.getZ(), this, state, 0, fxDelay);
        }
    }

    public boolean showsBeam() {
        return clientDigging && isActive() && validInventory();
    }

    /** With the beam. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return showsBeam() ? super.getBoundingBoxForCulling().inflate(5.0) : super.getBoundingBoxForCulling();
    }
}
