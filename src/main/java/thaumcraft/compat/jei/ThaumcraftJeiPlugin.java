package thaumcraft.compat.jei;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.client.gui.GuiArcaneWorkbench;
import thaumcraft.client.gui.GuiTurretAdvanced;
import thaumcraft.common.aspects.ObjectAspects;
import thaumcraft.common.config.ConfigItems;

/**
 * JEI (and EMI, which loads JEI plugins): aspects are ingredients, so they show in the list and can be searched by
 * name. Showing the recipes of an aspect lists every item that has it ("What has Ignis?"); showing its uses lists
 * the compounds it makes. Showing the uses of an item lists its aspects. Not in Thaumcraft.
 */
@JeiPlugin
public class ThaumcraftJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = Thaumcraft.id("jei");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    /** Crystals of different aspects are different items, so the recipe transfer button does not mix them up. */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ConfigItems.crystalEssence.get(), new ISubtypeInterpreter<ItemStack>() {
            @Override
            public Object getSubtypeData(ItemStack stack, UidContext context) {
                AspectList aspects = ConfigItems.crystalEssence.get().getAspects(stack);
                return aspects == null ? null : aspects.getAspects()[0].getTag();
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                return getSubtypeData(stack, context) instanceof String tag ? tag : "";
            }
        });
    }

    @Override
    public void registerIngredients(IModIngredientRegistration registration) {
        registration.register(AspectIngredient.TYPE, List.copyOf(Aspect.aspects.values()), new AspectIngredient.Helper(),
                new AspectIngredient.Renderer());
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new AspectSourcesCategory(gui), new AspectCombinationCategory(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(RecipeTypes.CRAFTING, salisMundus());
        registration.addRecipes(AspectSourcesCategory.TYPE, sources());
        List<AspectCombinationCategory.Combination> combos = new ArrayList<>();
        for (Aspect a : Aspect.getCompoundAspects()) {
            Aspect[] parts = a.getComponents();
            if (parts != null && parts.length == 2) {
                combos.add(new AspectCombinationCategory.Combination(parts[0], parts[1], a));
            }
        }
        registration.addRecipes(AspectCombinationCategory.TYPE, combos);
    }

    /** Pairs of primal aspects, by index. Every choice of three primals takes one from each pair of some row. */
    private static final int[][][] CRYSTAL_PAIRS = {{{0, 1}, {2, 3}, {4, 5}}, {{0, 2}, {1, 4}, {3, 5}}, {{0, 5}, {1, 3}, {2, 4}}};

    /**
     * Salis mundus on the crafting table. JEI leaves out special recipes, so it gets plain shapeless ones. The three
     * crystals must differ: no two slots of a recipe share an aspect, so whatever it shows or transfers works.
     */
    private static List<RecipeHolder<CraftingRecipe>> salisMundus() {
        List<Aspect> primals = Aspect.getPrimalAspects();
        List<RecipeHolder<CraftingRecipe>> recipes = new ArrayList<>();
        for (int[][] pairs : CRYSTAL_PAIRS) {
            NonNullList<Ingredient> inputs = NonNullList.create();
            for (int[] pair : pairs) {
                inputs.add(Ingredient.of(ConfigItems.crystalEssence.get().makeCrystal(primals.get(pair[0]), 1),
                        ConfigItems.crystalEssence.get().makeCrystal(primals.get(pair[1]), 1)));
            }
            inputs.add(Ingredient.of(Items.REDSTONE));
            inputs.add(Ingredient.of(Items.BOWL));
            inputs.add(Ingredient.of(Items.FLINT));
            recipes.add(new RecipeHolder<>(Thaumcraft.id("jei/salismundus_" + (recipes.size() + 1)),
                    new ShapelessRecipe("", CraftingBookCategory.MISC, new ItemStack(ConfigItems.salisMundus.get()), inputs)));
        }
        return recipes;
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ConfigItems.thaumometer.get()), AspectSourcesCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ConfigItems.thaumonomicon.get()), AspectCombinationCategory.TYPE);
    }

    /** Keeps JEI out of the arcane workbench's recipe book and the names of the advanced turret's switches. */
    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(GuiArcaneWorkbench.class, new IGuiContainerHandler<GuiArcaneWorkbench>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(GuiArcaneWorkbench screen) {
                var book = screen.getRecipeBookComponent();
                if (!book.isVisible()) return List.of();
                int[] b = book.bounds();
                return List.of(new Rect2i(b[0], b[1], b[2], b[3]));
            }
        });
        registration.addGuiContainerHandler(GuiTurretAdvanced.class, new IGuiContainerHandler<GuiTurretAdvanced>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(GuiTurretAdvanced screen) {
                return screen.switchAreas();
            }
        });
    }

    /** Every item's aspects, grouped by aspect and sorted by how much each item holds; split into pages. */
    private static List<AspectSourcesCategory.Page> sources() {
        Map<Aspect, List<Map.Entry<ItemStack, Integer>>> byAspect = new LinkedHashMap<>();
        for (Aspect a : Aspect.aspects.values()) {
            byAspect.put(a, new ArrayList<>());
        }
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;
            ItemStack stack = new ItemStack(item);
            AspectList tags;
            try {
                tags = ObjectAspects.get(stack);
            } catch (RuntimeException e) {
                continue;
            }
            if (tags == null) continue;
            for (Aspect a : tags.getAspects()) {
                if (a != null && byAspect.containsKey(a)) {
                    byAspect.get(a).add(Map.entry(stack, tags.getAmount(a)));
                }
            }
        }
        int per = AspectSourcesCategory.COLUMNS * AspectSourcesCategory.ROWS;
        List<AspectSourcesCategory.Page> pages = new ArrayList<>();
        for (Map.Entry<Aspect, List<Map.Entry<ItemStack, Integer>>> e : byAspect.entrySet()) {
            List<Map.Entry<ItemStack, Integer>> list = e.getValue();
            if (list.isEmpty()) continue;
            list.sort(Comparator.comparingInt((Map.Entry<ItemStack, Integer> x) -> -x.getValue()));
            int count = (list.size() + per - 1) / per;
            for (int p = 0; p < count; p++) {
                List<Map.Entry<ItemStack, Integer>> part = list.subList(p * per, Math.min(list.size(), (p + 1) * per));
                pages.add(new AspectSourcesCategory.Page(e.getKey(), part.stream().map(Map.Entry::getKey).toList(),
                        part.stream().map(Map.Entry::getValue).toList(), p, count));
            }
        }
        return pages;
    }
}
