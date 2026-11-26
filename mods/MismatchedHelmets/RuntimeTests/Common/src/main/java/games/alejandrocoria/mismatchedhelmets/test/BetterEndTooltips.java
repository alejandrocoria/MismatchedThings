package games.alejandrocoria.mismatchedhelmets.test;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class BetterEndTooltips {
    private BetterEndTooltips() {
    }

    static void verify(Minecraft client) {
        var nativeHelmet = BetterEndChecks.item("crystalite_helmet");
        var iron = new ItemStack(Items.IRON_HELMET);
        var helmets = List.of(nativeHelmet, EquippedScene.mix(nativeHelmet, iron), EquippedScene.mix(iron, nativeHelmet));
        var player = client.player;
        var slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        var original = slots.stream().map(player::getItemBySlot).toList();
        var context = Item.TooltipContext.of(client.level);
        var boots = BetterEndChecks.item("crystalite_boots");
        String immunity = Component.translatable("tooltip.armor.crystalite_helmet").getString();
        String bonus = Component.translatable("tooltip.armor.crystalite_set").getString();
        try {
            player.setItemSlot(EquipmentSlot.CHEST, BetterEndChecks.item("crystalite_chestplate"));
            player.setItemSlot(EquipmentSlot.LEGS, BetterEndChecks.item("crystalite_leggings"));
            for (var helmet : helmets) {
                player.setItemSlot(EquipmentSlot.HEAD, helmet);
                for (boolean complete : List.of(false, true)) {
                    player.setItemSlot(EquipmentSlot.FEET, complete ? boots : ItemStack.EMPTY);
                    var expected = complete ? ChatFormatting.BLUE : ChatFormatting.DARK_GRAY;
                    for (var flag : List.of(TooltipFlag.NORMAL, TooltipFlag.ADVANCED)) {
                        var lines = helmet.getTooltipLines(context, player, flag);
                        require(lines.stream().filter(line -> line.getString().equals(immunity)).count() == 1,
                                "The helmet lost or duplicated the native blindness immunity description");
                        var bonuses = lines.stream().filter(line -> line.getString().equals(bonus)).toList();
                        require(bonuses.size() == 1 && bonuses.getFirst().getStyle().getColor() != null
                                        && bonuses.getFirst().getStyle().getColor().getValue() == expected.getColor(),
                                "The Crystalite set tooltip lost its native count or color");
                    }
                }
            }
        } finally {
            for (int index = 0; index < slots.size(); index++) {
                player.setItemSlot(slots.get(index), original.get(index));
            }
        }
    }
}
