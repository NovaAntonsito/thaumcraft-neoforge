package thaumcraft.common.registry;

import thaumcraft.common.container.ContainerSpa;
import thaumcraft.common.container.ContainerPotionSprayer;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerArcaneWorkbench;
import thaumcraft.common.container.ContainerResearchTable;
import thaumcraft.common.container.ContainerDeconstructionTable;
import thaumcraft.common.container.ContainerSmelter;
import thaumcraft.common.container.ContainerHandMirror;
import thaumcraft.common.container.ContainerVoidSiphon;
import thaumcraft.common.container.ContainerThaumatorium;

/** Menu types. Replace the GUI ids of 1.12 ProxyGUI (13 = arcane workbench, 9 = essentia smeltery). */
public final class TCMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Thaumcraft.MODID);

    public static final Supplier<MenuType<ContainerArcaneWorkbench>> ARCANE_WORKBENCH = MENUS.register("arcane_workbench",
            () -> IMenuTypeExtension.create(ContainerArcaneWorkbench::new));

    public static final Supplier<MenuType<ContainerSmelter>> SMELTER = MENUS.register("smelter",
            () -> IMenuTypeExtension.create(ContainerSmelter::new));

    public static final Supplier<MenuType<ContainerResearchTable>> RESEARCH_TABLE = MENUS.register("research_table",
            () -> IMenuTypeExtension.create(ContainerResearchTable::new));

    public static final Supplier<MenuType<thaumcraft.common.container.ContainerFocalManipulator>> FOCAL_MANIPULATOR = MENUS.register("focal_manipulator",
            () -> IMenuTypeExtension.create(thaumcraft.common.container.ContainerFocalManipulator::new));

    public static final Supplier<MenuType<ContainerDeconstructionTable>> DECONSTRUCTION_TABLE = MENUS.register("deconstruction_table",
            () -> IMenuTypeExtension.create(ContainerDeconstructionTable::new));

    public static final Supplier<MenuType<ContainerHandMirror>> HAND_MIRROR = MENUS.register("hand_mirror",
            () -> IMenuTypeExtension.create(ContainerHandMirror::new));

    public static final Supplier<MenuType<ContainerVoidSiphon>> VOID_SIPHON = MENUS.register("void_siphon",
            () -> IMenuTypeExtension.create(ContainerVoidSiphon::new));

    public static final Supplier<MenuType<ContainerThaumatorium>> THAUMATORIUM = MENUS.register("thaumatorium",
            () -> IMenuTypeExtension.create(ContainerThaumatorium::new));

    public static final Supplier<MenuType<ContainerSpa>> SPA = MENUS.register("spa",
            () -> IMenuTypeExtension.create(ContainerSpa::new));

    public static final Supplier<MenuType<thaumcraft.common.container.ContainerEssentiaTerminal>> ESSENTIA_TERMINAL = MENUS.register("essentia_terminal",
            () -> IMenuTypeExtension.create(thaumcraft.common.container.ContainerEssentiaTerminal::new));
    public static final Supplier<MenuType<ContainerPotionSprayer>> POTION_SPRAYER = MENUS.register("potion_sprayer",
            () -> IMenuTypeExtension.create(ContainerPotionSprayer::new));

    public static final Supplier<MenuType<thaumcraft.common.container.ContainerGolemBuilder>> GOLEM_BUILDER = MENUS.register("golem_builder",
            () -> IMenuTypeExtension.create(thaumcraft.common.container.ContainerGolemBuilder::new));

    /** ProxyGUI id 18: a seal's settings, opened with the golem bell. */
    public static final Supplier<MenuType<thaumcraft.common.golems.client.gui.SealBaseContainer>> SEAL = MENUS.register("seal",
            () -> IMenuTypeExtension.create(thaumcraft.common.golems.client.gui.SealBaseContainer::new));

    /** ProxyGUI id 20: the golem logistics screen, opened by sneak-clicking with the golem bell. */
    public static final Supplier<MenuType<thaumcraft.common.container.ContainerLogistics>> LOGISTICS = MENUS.register("logistics",
            () -> IMenuTypeExtension.create(thaumcraft.common.container.ContainerLogistics::fromNetwork));

    /** Not in Thaumcraft: the infusion guide's book. */
    public static final Supplier<MenuType<thaumcraft.common.container.ContainerInfusionGuide>> INFUSION_GUIDE = MENUS.register("infusion_guide",
            () -> IMenuTypeExtension.create(thaumcraft.common.container.ContainerInfusionGuide::new));

    /** ProxyGUI ids 16 and 17: the automated crossbows. */
    public static final Supplier<MenuType<thaumcraft.common.container.ContainerTurretBasic>> TURRET_BASIC = MENUS.register("turret_basic",
            () -> IMenuTypeExtension.create(thaumcraft.common.container.ContainerTurretBasic::new));
    public static final Supplier<MenuType<thaumcraft.common.container.ContainerTurretAdvanced>> TURRET_ADVANCED = MENUS.register("turret_advanced",
            () -> IMenuTypeExtension.create(thaumcraft.common.container.ContainerTurretAdvanced::new));
    /** ProxyGUI id 14: the arcane bore. */
    public static final Supplier<MenuType<thaumcraft.common.container.ContainerArcaneBore>> ARCANE_BORE = MENUS.register("arcane_bore",
            () -> IMenuTypeExtension.create(thaumcraft.common.container.ContainerArcaneBore::new));

    private TCMenus() {
    }

    public static final Supplier<MenuType<thaumcraft.common.container.ContainerFocusPouch>> FOCUS_POUCH = MENUS.register("focus_pouch",
            () -> IMenuTypeExtension.create(thaumcraft.common.container.ContainerFocusPouch::new));

    public static final Supplier<MenuType<thaumcraft.common.container.ContainerPech>> PECH = MENUS.register("pech",
            () -> IMenuTypeExtension.create(thaumcraft.common.container.ContainerPech::new));
}
