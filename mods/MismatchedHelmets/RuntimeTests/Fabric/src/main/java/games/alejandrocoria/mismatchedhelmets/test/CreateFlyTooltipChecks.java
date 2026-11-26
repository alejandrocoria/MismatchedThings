package games.alejandrocoria.mismatchedhelmets.test;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.foundation.item.TooltipModifier;
import com.zurrtum.create.client.infrastructure.config.AllConfigs;
import games.alejandrocoria.mismatchedthings.api.tooltip.TooltipSeparator;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class CreateFlyTooltipChecks {
    public static Boolean shiftDown;

    private CreateFlyTooltipChecks() {
    }

    static void verify(Minecraft client) {
        var iron = new ItemStack(Items.IRON_HELMET);
        for (var source : List.of(EquippedScene.trimmedCardboard(client),
                new ItemStack(AllItems.COPPER_DIVING_HELMET), new ItemStack(AllItems.NETHERITE_DIVING_HELMET))) {
            var roots = List.of(EquippedScene.mix(source, iron), EquippedScene.mix(iron, source));
            tooltips(client, source, iron, roots);
        }
    }

    private static void tooltips(Minecraft client, ItemStack nativeStack, ItemStack iron, List<ItemStack> roots) {
        var sourceId = BuiltInRegistries.ITEM.getKey(nativeStack.getItem()).toString();
        var config = AllConfigs.client().tooltips;
        boolean priorConfig = config.get();
        try {
            config.set(true);
            shiftDown = false;
            var collapsed = nativeDescription(client, nativeStack);
            shiftDown = true;
            var expanded = nativeDescription(client, nativeStack);
            require(!collapsed.equals(expanded), "Create's tooltip did not respond to Shift for " + sourceId);
            for (boolean shifted : List.of(false, true)) {
                shiftDown = shifted;
                var expected = shifted ? expanded : collapsed;
                for (boolean enabled : List.of(true, false, true)) {
                    config.set(enabled);
                    require((Collections.indexOfSubList(tooltip(client, nativeStack, TooltipFlag.NORMAL), expected) >= 0) == enabled,
                            "The native reference did not follow the tooltip config");
                    for (int side = 0; side < roots.size(); side++) {
                        for (var flag : List.of(TooltipFlag.NORMAL, TooltipFlag.ADVANCED)) {
                            verifyDescription(tooltip(client, roots.get(side), flag), expected, sourceId, side, flag.isAdvanced(), enabled);
                        }
                    }
                }
            }
            var hidden = nativeStack.copy();
            hidden.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, TooltipDisplay.DEFAULT.hiddenComponents()));
            require(Collections.indexOfSubList(tooltip(client, EquippedScene.mix(hidden, iron), TooltipFlag.NORMAL), expanded) < 0,
                    "A hidden source leaked the native description for " + sourceId);
        } finally {
            config.set(priorConfig);
            shiftDown = null;
        }
    }

    private static void verifyDescription(List<Component> lines, List<Component> expected, String sourceId, int side,
                                          boolean advanced, boolean enabled) {
        int start = Collections.indexOfSubList(lines, expected);
        if (!enabled) {
            require(start == -1, "A mixed helmet ignored Create's disabled tooltip option");
            return;
        }
        int firstDivider = lines.indexOf(TooltipSeparator.INSTANCE);
        int secondDivider = lines.lastIndexOf(TooltipSeparator.INSTANCE);
        require(start > 0 && firstDivider >= 0 && secondDivider > firstDivider
                        && (side == 0 ? start + expected.size() <= firstDivider
                                      : start > firstDivider && start + expected.size() <= secondDivider)
                        && start == Collections.lastIndexOfSubList(lines, expected),
                "The native description was missing, duplicated or moved outside its source for " + sourceId);
        if (advanced) {
            var id = Component.literal(sourceId).withStyle(ChatFormatting.DARK_GRAY);
            require(lines.get(start - 1).equals(id), "The source ID no longer precedes the Create description");
        }
    }

    private static List<Component> nativeDescription(Minecraft client, ItemStack stack) {
        var modifier = TooltipModifier.REGISTRY.get(stack.getItem());
        require(modifier != null, "No native tooltip modifier for " + stack);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.empty());
        modifier.modify(lines, client.player);
        require(lines.size() > 1, "No native tooltip lines for " + stack);
        return List.copyOf(lines.subList(1, lines.size()));
    }

    private static List<Component> tooltip(Minecraft client, ItemStack stack, TooltipFlag flag) {
        return stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, flag);
    }

}
