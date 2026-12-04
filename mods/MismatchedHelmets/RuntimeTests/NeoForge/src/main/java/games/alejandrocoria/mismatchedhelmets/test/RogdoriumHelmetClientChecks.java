package games.alejandrocoria.mismatchedhelmets.test;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

import java.util.ArrayList;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class RogdoriumHelmetClientChecks {
    private RogdoriumHelmetClientChecks() {
    }

    static void verify(Minecraft client) {
        var source = new ItemStack(Items.IRON_HELMET);
        var other = new ItemStack(Items.DIAMOND_HELMET);
        RogdoriumHelmetChecks.charge(source, 1201, 3600);
        RogdoriumHelmetChecks.charge(other, 300, 3600);
        require(infusionLines(client, source, TooltipFlag.NORMAL).size() == 1, "Native source lacks its infusion line");
        for (var root : List.of(EquippedScene.mix(source, other), EquippedScene.mix(other, source))) {
            require(RogdoriumHelmetChecks.infusion(root).infusionAmount() == 750, "Client preview has the wrong shared charge");
            for (int charge : new int[]{0, 750, 3600}) {
                var control = source.copy();
                RogdoriumHelmetChecks.charge(control, charge, 3600);
                RogdoriumHelmetChecks.charge(root, charge, 3600);
                for (var flag : List.of(TooltipFlag.NORMAL, TooltipFlag.ADVANCED)) {
                    var expected = infusionLines(client, control, flag);
                    require(expected.size() == (charge == 0 ? 0 : 1)
                                    && infusionLines(client, root, flag).equals(expected),
                            "Root infusion tooltip differs from the native line or exposes historical charge");
                }
                for (int damage : new int[]{0, 1}) {
                    control.setDamageValue(damage);
                    root.setDamageValue(damage);
                    var expected = bar(client, control);
                    require(expected.size() == (charge == 0 ? 0 : 1) && bar(client, root).equals(expected),
                            "Mixed bar differs from native with damage " + damage + " at charge " + charge);
                }
            }
        }
    }

    private static List<Component> infusionLines(Minecraft client, ItemStack stack, TooltipFlag flag) {
        var before = stack.copy();
        var tooltip = stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, flag);
        require(ItemStack.matches(before, stack), "Infusion tooltip changed the stack");
        return tooltip.stream().filter(RogdoriumHelmetClientChecks::isInfusion).toList();
    }

    private static boolean isInfusion(Component line) {
        return line.getContents() instanceof TranslatableContents text && text.getKey().equals("tooltip.undergarden.rogdorium_infusion")
                || line.getSiblings().stream().anyMatch(RogdoriumHelmetClientChecks::isInfusion);
    }

    private static List<Rectangle> bar(Minecraft client, ItemStack stack) {
        var before = stack.copy();
        var state = new GuiRenderState();
        new GuiGraphicsExtractor(client, state, 0, 0).itemDecorations(client.font, stack, 20, 20);
        var bars = new ArrayList<Rectangle>();
        state.forEachElement(element -> {
            if (element instanceof ColoredRectangleRenderState rectangle && rectangle.col1() == -8540239) {
                var bounds = rectangle.bounds();
                bars.add(new Rectangle(bounds.left(), bounds.top(), bounds.width(), bounds.height()));
            }
        }, GuiRenderState.TraverseRange.ALL);
        require(ItemStack.matches(before, stack), "Native item decorator changed the stack");
        return bars;
    }

    private record Rectangle(int x, int y, int width, int height) {
    }
}
