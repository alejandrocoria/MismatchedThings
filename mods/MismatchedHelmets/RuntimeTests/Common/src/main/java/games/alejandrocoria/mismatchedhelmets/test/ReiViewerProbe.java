package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.client.viewer.rei.WorkbenchReiDisplay;
import games.alejandrocoria.mismatchedthings.api.tooltip.TooltipSeparator;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.REIRuntime;
import me.shedaniel.rei.api.client.gui.compat.GuiGraphics;
import me.shedaniel.rei.api.client.gui.widgets.Slot;
import me.shedaniel.rei.api.client.gui.widgets.Tooltip;
import me.shedaniel.rei.api.client.gui.widgets.TooltipContext;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.view.ViewSearchBuilder;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;
import me.shedaniel.rei.api.common.plugins.PluginManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class ReiViewerProbe implements ViewerProbe {
    @Override
    public boolean ready() {
        return !PluginManager.areAnyReloading();
    }

    @Override
    public List<Cycle> cycles() {
        return search().streamDisplays().map(spec -> spec.provideInternalDisplay())
                .map(display -> new Cycle(stacks(display.getInputEntries().get(0)), stacks(display.getInputEntries().get(1)),
                        stacks(display.getOutputEntries().get(0)), stacks(display.getOutputEntries().get(1))))
                .toList();
    }

    @Override
    public void open() {
        search().open();
    }

    @Override
    public void verifyUsages(List<ItemStack> mixed) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        var recipe = server.submit(() -> server.getRecipeManager().getRecipes().stream()
                .filter(holder -> holder.value() instanceof SmithingTrimRecipe
                        && holder.id().identifier().getPath().startsWith("coast_"))
                .findFirst().orElseThrow()).join();
        try {
            // Static displays can be absent even for ordinary armor in the dev registry.
            // Check the real installed factory with a positive control, without injecting displays.
            var factory = Class.forName("me.shedaniel.rei.plugin.common.displays.DefaultSmithingDisplay");
            var values = (List<?>) factory.getMethod("fromTrimming", RecipeHolder.class).invoke(null, recipe);
            boolean helmetsSeen = false;
            for (Object value : values) {
                var display = (Display) value;
                var inputs = display.getInputEntries().stream().flatMap(List::stream)
                        .filter(entry -> entry.getType() == VanillaEntryTypes.ITEM).map(entry -> entry.<ItemStack>castValue()).toList();
                helmetsSeen |= inputs.stream().anyMatch(stack -> stack.is(Items.IRON_HELMET));
                require(inputs.stream().noneMatch(MixedHelmetStructure::isMixedItem)
                                && display.getOutputEntries().stream().flatMap(List::stream)
                                .filter(entry -> entry.getType() == VanillaEntryTypes.ITEM)
                                .map(entry -> entry.<ItemStack>castValue()).noneMatch(MixedHelmetStructure::isMixedItem),
                        "REI native trim factory included a diagnostic mixed input/output");
            }
            require(helmetsSeen, "REI native trim factory lost ordinary armor controls");
            System.out.println("REI_NATIVE_FACTORY_CONTROL mixed=omitted ordinary=present");
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError("Cannot inspect upstream REI trim factory", failure);
        }
    }

    @Override
    public void verifyOutputTooltips() {
        var client = Minecraft.getInstance();
        var category = CategoryRegistry.getInstance().get(WorkbenchReiDisplay.CATEGORY).getCategory();
        int verified = 0;
        for (var spec : search().streamDisplays().toList()) {
            var display = (WorkbenchReiDisplay) spec.provideInternalDisplay();
            var output = display.getOutputEntries().getFirst().getFirst().<ItemStack>castValue();
            if (!MixedHelmetStructure.isMixedItem(output)) {
                continue;
            }
            var bounds = new Rectangle(24, 24, category.getDisplayWidth(display), category.getDisplayHeight());
            var slots = category.setupDisplay(display, bounds).stream().filter(Slot.class::isInstance).map(Slot.class::cast).toList();
            require(slots.size() == 4, "REI category lost its two input and two output slots");
            for (var slot : slots.subList(2, 4)) {
                var point = new Point(slot.getInnerBounds().getCenterX(), slot.getInnerBounds().getCenterY());
                require(slot.containsMouse(point), "Output tooltip probe did not hover the slot");
                var tooltip = slot.getCurrentTooltip(TooltipContext.of(point, Item.TooltipContext.of(client.level), TooltipFlag.NORMAL));
                require(tooltip != null && tooltip.entries().stream().filter(entry -> entry.isText()
                                && entry.getAsText() == TooltipSeparator.INSTANCE).count() == 2,
                        "REI output tooltip lost the two source boundaries");
                var state = new GuiRenderState();
                var graphics = new GuiGraphics(client, state, point.x, point.y);
                var overlay = REIRuntime.getInstance().getOverlay().orElseThrow();
                try {
                    // Only API classes are compile dependencies; invoke the installed platform renderer.
                    overlay.getClass().getMethod("renderTooltip", GuiGraphics.class, Tooltip.class).invoke(overlay, graphics, tooltip);
                } catch (ReflectiveOperationException failure) {
                    throw new AssertionError("REI output tooltip rendering failed", failure);
                }
                graphics.renderDeferredElements();
                int[] textRows = {0};
                state.forEachText(row -> textRows[0]++);
                require(textRows[0] > 0, "REI skipped extracting the hovered tooltip");
                require(tooltip.entries().stream().noneMatch(entry -> entry.isTooltipComponent()
                                && entry.getAsTooltipComponent() == (Object) TooltipSeparator.INSTANCE),
                        "REI classified a source boundary twice and would append duplicate lines");
                verified++;
            }
        }
        require(verified == 2, "REI did not render both output tooltips");
        HelmetsContent.LOG.info("REI rendered both mixed helmet output tooltips");
    }

    @Override
    public void verifyCategories() {
        var registry = CategoryRegistry.getInstance();
        require(registry.tryGet(WorkbenchReiDisplay.CATEGORY).isPresent(), "Shared REI category is missing");
        for (String owner : List.of("mismatchedhelmets", "mismatchedleggings", "mismatchedboots")) {
            require(registry.tryGet(CategoryIdentifier.of(owner, "mismatched_workbench")).isEmpty(),
                    "Unexpected product-local REI category");
        }
    }

    private static ViewSearchBuilder search() {
        var category = WorkbenchReiDisplay.CATEGORY;
        return ViewSearchBuilder.builder().addCategory(category).filterCategory(category).mergingDisplays(false);
    }

    private static List<ItemStack> stacks(EntryIngredient entries) {
        return entries.stream().map(entry -> entry.<ItemStack>castValue().copy()).toList();
    }
}
