package games.alejandrocoria.mismatchedhelmets.tooltip;

import games.alejandrocoria.mismatchedhelmets.data.HelmetHalf;
import games.alejandrocoria.mismatchedhelmets.data.MixedHelmetData;
import games.alejandrocoria.mismatchedthings.api.tooltip.TooltipSeparator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class MixedHelmetTooltipFormatter {
    private static final String LEFT_KEY = "tooltip.mismatchedhelmets.mixed_helmet.left";
    private static final String RIGHT_KEY = "tooltip.mismatchedhelmets.mixed_helmet.right";
    private static final String NAME_WITH_NATURAL_KEY = "tooltip.mismatchedhelmets.mixed_helmet.name_with_natural";
    private static final Identifier ROGDORIUM_INFUSION = Identifier.parse("undergarden:rogdorium_infusion");
    private static final List<DataComponentType<?>> SOURCE_GAMEPLAY_COMPONENTS = List.of(
            DataComponents.DAMAGE,
            DataComponents.MAX_DAMAGE,
            DataComponents.REPAIR_COST,
            DataComponents.REPAIRABLE,
            DataComponents.ATTRIBUTE_MODIFIERS,
            DataComponents.ENCHANTMENTS,
            DataComponents.STORED_ENCHANTMENTS,
            DataComponents.EQUIPPABLE,
            DataComponents.DAMAGE_RESISTANT,
            DataComponents.UNBREAKABLE,
            DataComponents.GLIDER,
            DataComponents.ENCHANTABLE,
            DataComponents.RARITY,
            DataComponents.ENCHANTMENT_GLINT_OVERRIDE);

    private MixedHelmetTooltipFormatter() {
    }

    public static void appendSourceSections(MixedHelmetData data, Item.TooltipContext context,
                                            TooltipFlag flag, Consumer<Component> tooltip) {
        appendSourceSection(LEFT_KEY, data.left(), context, flag, tooltip);
        tooltip.accept(TooltipSeparator.INSTANCE);
        appendSourceSection(RIGHT_KEY, data.right(), context, flag, tooltip);
        tooltip.accept(TooltipSeparator.INSTANCE);
    }

    private static void appendSourceSection(String sideKey, HelmetHalf half, Item.TooltipContext context,
                                            TooltipFlag flag, Consumer<Component> tooltip) {
        ItemStack source = half.source();
        tooltip.accept(Component.empty()
                                .withStyle(ChatFormatting.GRAY)
                                .append(Component.translatable(sideKey).withStyle(ChatFormatting.BOLD))
                                .append(CommonComponents.SPACE)
                                .append(sourceName(source)));

        TooltipDisplay display = source.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
        if (display.hideTooltip()) {
            return;
        }
        for (DataComponentType<?> component : SOURCE_GAMEPLAY_COMPONENTS) {
            display = display.withHidden(component, true);
        }
        // The native root tooltip and item bar describe the live charge.
        var infusion = BuiltInRegistries.DATA_COMPONENT_TYPE.getOptional(ROGDORIUM_INFUSION).orElse(null);
        if (infusion != null) {
            display = display.withHidden(infusion, true);
        }

        if (!flag.isAdvanced()) {
            appendSourceDetails(source, context, display, flag, tooltip);
            return;
        }

        Component id = Component.literal(BuiltInRegistries.ITEM.getKey(source.getItem()).toString())
                                .withStyle(ChatFormatting.DARK_GRAY);
        tooltip.accept(id);

        List<Component> details = new ArrayList<>();
        appendSourceDetails(source, context, display, flag, details::add);
        removeAdvancedStackDiagnostics(source, id, details);
        details.forEach(tooltip);
    }

    private static void appendSourceDetails(ItemStack source, Item.TooltipContext context, TooltipDisplay display,
                                            TooltipFlag flag, Consumer<Component> tooltip) {
        source.addDetailsToTooltip(context, display, null, flag, tooltip);
    }

    private static Component sourceName(ItemStack source) {
        Component customName = source.getCustomName();
        Component naturalName = source.getItemName();
        if (customName == null || customName.equals(naturalName)) {
            return source.getHoverName();
        }
        return Component.translatable(NAME_WITH_NATURAL_KEY, source.getHoverName(),
                naturalName.copy().withStyle(ChatFormatting.DARK_GRAY));
    }

    private static void removeAdvancedStackDiagnostics(ItemStack source, Component id, List<Component> details) {
        // The source ID is already directly under its heading. Component count belongs to the live root.
        int componentCount = source.getComponents().size();
        if (componentCount > 0) {
            Component countLine = Component.translatable("item.components", componentCount)
                                           .withStyle(ChatFormatting.DARK_GRAY);
            for (int index = details.size() - 2; index >= 0; index--) {
                if (details.get(index).equals(id) && details.get(index + 1).equals(countLine)) {
                    details.remove(index + 1);
                    details.remove(index);
                    return;
                }
            }
        }

        int itemIdIndex = details.lastIndexOf(id);
        if (itemIdIndex >= 0) {
            details.remove(itemIdIndex);
        }
    }
}
