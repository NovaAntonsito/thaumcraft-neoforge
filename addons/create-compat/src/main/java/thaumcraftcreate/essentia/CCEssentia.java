package thaumcraftcreate.essentia;

import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;
import com.simibubi.create.api.effect.OpenPipeEffectHandler;
import com.simibubi.create.content.fluids.VirtualFluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.config.ConfigItems;
import thaumcraftcreate.ThaumcraftCreate;

/**
 * Liquid essentia, for Create's pipes and tanks: one fluid whose {@link #ASPECT} component says which essentia it
 * is, so different aspects never mix. The essentia transfuser turns essentia into it and back.
 */
public final class CCEssentia {
    /** Millibuckets of fluid in one point of essentia: a full warded jar is two and a half buckets. */
    public static final int MB_PER_POINT = 10;

    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ThaumcraftCreate.MODID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ThaumcraftCreate.MODID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ThaumcraftCreate.MODID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ThaumcraftCreate.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumcraftCreate.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ThaumcraftCreate.MODID);

    /** The aspect's tag, "ignis". Not the Aspect itself: components need equals and hashCode, which it doesn't define. */
    public static final Supplier<DataComponentType<String>> ASPECT = COMPONENTS.registerComponentType("aspect",
            builder -> builder.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final DeferredHolder<FluidType, EssentiaFluidType> ESSENTIA_TYPE = FLUID_TYPES.register("essentia", EssentiaFluidType::new);
    // It only exists inside pipes and tanks: no block and no bucket.
    public static final DeferredHolder<Fluid, VirtualFluid> ESSENTIA = FLUIDS.register("essentia", () -> VirtualFluid.createSource(properties()));
    public static final DeferredHolder<Fluid, VirtualFluid> FLOWING_ESSENTIA =
            FLUIDS.register("flowing_essentia", () -> VirtualFluid.createFlowing(properties()));

    public static final DeferredBlock<EssentiaTransfuserBlock> TRANSFUSER = BLOCKS.register("essentia_transfuser", EssentiaTransfuserBlock::new);
    public static final DeferredItem<BlockItem> TRANSFUSER_ITEM = ITEMS.registerSimpleBlockItem(TRANSFUSER);
    public static final Supplier<BlockEntityType<EssentiaTransfuserBlockEntity>> TRANSFUSER_BE = BLOCK_ENTITIES.register("essentia_transfuser",
            () -> BlockEntityType.Builder.of(EssentiaTransfuserBlockEntity::new, TRANSFUSER.get()).build(null));

    private static BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(ESSENTIA_TYPE, ESSENTIA, FLOWING_ESSENTIA);
    }

    public static void register(IEventBus modEventBus) {
        FLUID_TYPES.register(modEventBus);
        FLUIDS.register(modEventBus);
        COMPONENTS.register(modEventBus);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        modEventBus.addListener(CCEssentia::commonSetup);
        modEventBus.addListener(CCEssentia::addToCreativeTab);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, TRANSFUSER_BE.get(), (te, side) -> te.getFluidHandler(side));
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        // Spilled out of an open pipe it goes into the aura as flux, like the essentia of a broken jar.
        event.enqueueWork(() -> OpenPipeEffectHandler.REGISTRY.register(ESSENTIA.get(), (level, area, fluid) ->
                AuraHelper.polluteAura(level, BlockPos.containing(area.getCenter()), fluid.getAmount() / (float) MB_PER_POINT, false)));
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == ConfigItems.TABTC.getKey()) event.accept(TRANSFUSER_ITEM.get());
    }

    public static FluidStack fluid(Aspect aspect, int millibuckets) {
        FluidStack stack = new FluidStack(ESSENTIA.get(), millibuckets);
        stack.set(ASPECT.get(), aspect.getTag());
        return stack;
    }

    /** The aspect of a stack of liquid essentia, or null for any other fluid. */
    @Nullable
    public static Aspect aspectOf(FluidStack stack) {
        String tag = stack.is(ESSENTIA.get()) ? stack.get(ASPECT.get()) : null;
        return tag == null ? null : Aspect.getAspect(tag);
    }

    private CCEssentia() {
    }
}
