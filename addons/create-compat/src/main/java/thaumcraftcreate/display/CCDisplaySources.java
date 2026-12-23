package thaumcraftcreate.display;

import java.util.List;
import java.util.function.Supplier;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.registry.TCBlockEntities;
import thaumcraftcreate.ThaumcraftCreate;
import thaumcraftcreate.essentia.CCEssentia;

/** What a display link can read from Thaumcraft's blocks. */
public final class CCDisplaySources {
    private static final DeferredRegister<DisplaySource> SOURCES =
            DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE, ThaumcraftCreate.MODID);

    public static final DeferredHolder<DisplaySource, EssentiaDisplaySource> ESSENTIA = SOURCES.register("essentia", EssentiaDisplaySource::new);
    public static final DeferredHolder<DisplaySource, AuraDisplaySource> AURA = SOURCES.register("aura", AuraDisplaySource::new);

    public static void register(IEventBus modEventBus) {
        SOURCES.register(modEventBus);
        modEventBus.addListener(CCDisplaySources::commonSetup);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            List<Supplier<? extends BlockEntityType<?>>> holders = List.of(TCBlockEntities.JAR, TCBlockEntities.JAR_VOID, TCBlockEntities.ALEMBIC,
                    TCBlockEntities.CENTRIFUGE, TCBlockEntities.TUBE_BUFFER, TCBlockEntities.CRUCIBLE, TCBlockEntities.ESSENTIA_TERMINAL,
                    CCEssentia.TRANSFUSER_BE);
            holders.forEach(type -> DisplaySource.BY_BLOCK_ENTITY.add(type.get(), ESSENTIA.get()));
            DisplaySource.BY_BLOCK.add(ConfigBlocks.dioptra.get(), AURA.get());
            DisplaySource.BY_BLOCK.add(ConfigBlocks.visBattery.get(), AURA.get());
        });
    }

    private CCDisplaySources() {
    }
}
