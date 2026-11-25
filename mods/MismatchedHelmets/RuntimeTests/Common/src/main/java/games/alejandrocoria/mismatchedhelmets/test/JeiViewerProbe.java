package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.client.viewer.jei.WorkbenchJeiRecipes;
import games.alejandrocoria.mismatchedthings.api.tooltip.TooltipSeparator;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

@JeiPlugin
public final class JeiViewerProbe implements IModPlugin, ViewerProbe {
    private static IJeiRuntime runtime;

    @Override
    public Identifier getPluginUid() {
        return Identifier.parse("helmets_structure_test:viewer_probe");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime current) {
        runtime = current;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    @Override
    public boolean ready() {
        return runtime != null;
    }

    @Override
    public List<Cycle> cycles() {
        return runtime.getRecipeManager().createRecipeLookup(WorkbenchJeiRecipes.TYPE).get()
                .map(example -> new Cycle(example.leftInputs(), example.rightInputs(),
                        example.primaryOutputs(), example.inverseOutputs())).toList();
    }

    @Override
    public void open() {
        runtime.getRecipesGui().showTypes(List.of(WorkbenchJeiRecipes.TYPE));
    }

    @Override
    public void verifyCategories() {
        var manager = runtime.getRecipeManager();
        require(manager.getRecipeType(Identifier.parse("mismatchedthings:mismatched_workbench")).isPresent(),
                "Shared JEI category is missing");
        for (String owner : List.of("mismatchedhelmets", "mismatchedleggings", "mismatchedboots")) {
            require(manager.getRecipeType(Identifier.fromNamespaceAndPath(owner, "mismatched_workbench")).isEmpty(),
                    "Unexpected product-local JEI category");
        }
    }

    @Override
    public void verifyUsages(List<ItemStack> mixed) {
        var inputs = new ArrayList<>(mixed);
        inputs.add(new ItemStack(Items.IRON_HELMET));
        var focuses = runtime.getJeiHelpers().getFocusFactory();
        for (var stack : inputs) {
            var focus = focuses.createFocus(RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, stack);
            boolean smithing = runtime.getRecipeManager().createRecipeCategoryLookup().limitFocus(List.of(focus)).get()
                    .anyMatch(category -> category.getRecipeType().getUid().toString().equals("minecraft:smithing"));
            require(smithing == stack.is(Items.IRON_HELMET), "JEI generic smithing usage was incorrect for " + stack);
        }
    }

    @Override
    public void verifyOutputTooltips() {
        var manager = runtime.getRecipeManager();
        var example = manager.createRecipeLookup(WorkbenchJeiRecipes.TYPE).get()
                .filter(value -> MixedHelmetStructure.validData(value.primaryOutputs().getFirst()).isPresent())
                .findFirst().orElseThrow();
        var category = manager.getRecipeCategory(WorkbenchJeiRecipes.TYPE);
        var focuses = runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup();
        var layout = manager.createRecipeLayoutDrawable(category, example, focuses).orElseThrow();
        layout.setPosition(0, 0);
        var outputs = layout.getRecipeSlotsView().getSlotViews(RecipeIngredientRole.OUTPUT);
        require(outputs.size() == 2, "JEI category lost a helmet result");

        var client = Minecraft.getInstance();
        for (var view : outputs) {
            var slot = (IRecipeSlotDrawable) view;
            var point = hoverPoint(layout, slot);
            int x = point.x();
            int y = point.y();
            require(slot.getDisplayedItemStack().filter(MixedHelmetStructure::isMixedItem).isPresent(),
                    "JEI output widget did not display a helmet");
            require(slot.getTooltip().stream().filter(TooltipSeparator.class::isInstance).count() == 2,
                    "JEI output tooltip lost source separators");
            var state = new GuiRenderState();
            var graphics = new GuiGraphicsExtractor(client, state, x, y);
            layout.drawOverlays(graphics, x, y);
            graphics.extractDeferredElements(x, y, 0);
            int[] textRows = {0};
            state.forEachText(row -> textRows[0]++);
            require(textRows[0] > 0, "JEI skipped the hovered tooltip");
        }
        HelmetsContent.LOG.info("JEI rendered both mixed helmet output tooltips");
    }

    private static ScreenPosition hoverPoint(IRecipeLayoutDrawable<?> layout, IRecipeSlotDrawable slot) {
        // JEI's background bounds also include decoration outside the ingredient's hit area.
        var bounds = layout.getRect();
        for (int y = bounds.getY(); y < bounds.getY() + bounds.getHeight(); y++) {
            for (int x = bounds.getX(); x < bounds.getX() + bounds.getWidth(); x++) {
                var hit = layout.getSlotUnderMouse(x, y).orElse(null);
                if (hit != null && hit.slot() == slot) {
                    return new ScreenPosition(x, y);
                }
            }
        }
        throw new AssertionError("Could not hover a JEI output slot");
    }
}
