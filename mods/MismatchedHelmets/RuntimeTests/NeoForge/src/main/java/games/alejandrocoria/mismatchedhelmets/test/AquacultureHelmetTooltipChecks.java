package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedthings.api.tooltip.TooltipSeparator;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class AquacultureHelmetTooltipChecks {
    private static Method nativeTooltip;
    public static Boolean leftShift;

    private AquacultureHelmetTooltipChecks() {
    }

    static void verify(Minecraft client) {
        var source = AquacultureHelmetChecks.nativeItem("neptunium_helmet");
        var iron = new ItemStack(Items.IRON_HELMET);
        var pair = List.of(EquippedScene.mix(source, iron), EquippedScene.mix(iron, source));
        try {
            for (var flag : List.of(TooltipFlag.NORMAL, TooltipFlag.ADVANCED)) {
                for (boolean shifted : List.of(false, true)) {
                    leftShift = shifted;
                    var expected = nativeLines(source, flag);
                    require(!expected.isEmpty() && Collections.indexOfSubList(tooltip(client, source, flag), expected) >= 0,
                            "The native handler did not produce visible helmet text");
                    for (int side = 0; side < pair.size(); side++) {
                        var root = pair.get(side);
                        var lines = tooltip(client, root, flag);
                        int index = Collections.indexOfSubList(lines, expected);
                        int first = lines.indexOf(TooltipSeparator.INSTANCE);
                        int second = lines.lastIndexOf(TooltipSeparator.INSTANCE);
                        require(index > 0 && first >= 0 && second > first && index == Collections.lastIndexOfSubList(lines, expected)
                                        && (side == 0 ? index + expected.size() <= first : index > first && index + expected.size() <= second),
                                "Neptune's Gaze text reached the wrong source");
                        if (flag.isAdvanced()) {
                            var id = Component.literal("aquaculture:neptunium_helmet").withStyle(ChatFormatting.DARK_GRAY);
                            require(lines.get(index - 1).equals(id), "The advanced source ID should precede Neptune's Gaze");
                        }
                    }
                }
            }
            var hidden = source.copy();
            hidden.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, TooltipDisplay.DEFAULT.hiddenComponents()));
            require(Collections.indexOfSubList(tooltip(client, EquippedScene.mix(hidden, iron), TooltipFlag.NORMAL),
                    nativeLines(source, TooltipFlag.NORMAL)) < 0, "Hidden source leaked native text");
        } finally {
            leftShift = null;
        }
    }

    private static List<Component> nativeLines(ItemStack source, TooltipFlag flag) {
        try {
            if (nativeTooltip == null) {
                nativeTooltip = Class.forName("com.teammetallurgy.aquaculture.misc.AquaTooltip")
                        .getMethod("onTooltip", ItemTooltipEvent.class);
            }
            List<Component> result = new ArrayList<>();
            nativeTooltip.invoke(null, new ItemTooltipEvent(source.copy(), null, result, flag, Item.TooltipContext.EMPTY));
            return result;
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Native Aquaculture tooltip contract changed", failure);
        }
    }

    private static List<Component> tooltip(Minecraft client, ItemStack stack, TooltipFlag flag) {
        return stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, flag);
    }
}
