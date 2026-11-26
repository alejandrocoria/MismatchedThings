package games.alejandrocoria.mismatchedhelmets.test;

import com.autovw.advancednetherite.api.impl.IAdvancedHooks;
import com.autovw.advancednetherite.common.AdvancedUtil;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.data.HelmetHalf;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class AdvancedNetheriteChecks {
    private static final List<String> TIERS = List.of("iron", "gold", "emerald", "diamond");

    private AdvancedNetheriteChecks() {
    }

    static void verify(MinecraftServer server) {
        var player = RepairFixtures.player(server);
        var iron = new ItemStack(Items.IRON_HELMET);
        for (String tier : TIERS) {
            var source = helmet(tier);
            require(HelmetHalf.isEligibleSource(source), "Advanced Netherite helmet was not admitted: " + tier);
            var expected = effectsFor(tier);
            require(effects(player, source).equals(expected), "Native helmet control failed: " + tier);

            var menu = new WorkbenchMenu(1, player.getInventory());
            menu.getSlot(0).set(source.copy());
            menu.getSlot(1).set(iron.copy());
            for (int slot : List.of(2, 3)) {
                var mixed = menu.getSlot(slot).getItem().copy();
                var data = MixedHelmetStructure.validData(mixed).orElseThrow();
                ItemStack advancedSide = slot == 2 ? data.left().source() : data.right().source();
                require(advancedSide.is(source.getItem()) && mixed.getItem() instanceof IAdvancedHooks,
                        "Mixed helmet lost the source or optional hook: " + tier + "/" + slot);
                require(effects(player, mixed).equals(expected), "Wrong mixed helmet pacification: " + tier + "/" + slot);
            }
        }

        var union = MixedHelmetFactory.createPair(helmet("iron"), helmet("emerald"));
        for (var mixed : List.of(union.primary(), union.inverse())) {
            require(effects(player, mixed).equals(new Effects(false, true, true)),
                    "Opposite sources did not combine their independent wearer effects");
        }
        var bare = new ItemStack(BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID));
        require(effects(player, bare).equals(new Effects(false, false, false)),
                "A helmet without valid sources acquired pacification");
        player.setItemSlot(EquipmentSlot.MAINHAND, helmet("diamond"));
        require(effects(player, ItemStack.EMPTY).equals(new Effects(false, false, false)),
                "An unequipped helmet provided a wearer effect");

        verifySmithing(server);
    }

    private static void verifySmithing(MinecraftServer server) {
        var player = RepairFixtures.player(server);
        var vanilla = new ItemStack(Items.IRON_HELMET);
        for (int index = 0; index < TIERS.size(); index++) {
            String tier = TIERS.get(index);
            ItemStack base = index == 0 ? new ItemStack(Items.NETHERITE_HELMET) : helmet(TIERS.get(index - 1));
            var pair = MixedHelmetFactory.createPair(base, vanilla);
            var ingot = nativeItem(tier, "ingot");
            for (boolean inverse : List.of(false, true)) {
                var root = inverse ? pair.inverse() : pair.primary();
                root.set(DataComponents.CUSTOM_NAME, Component.literal("Kept on upgrade"));
                root.setDamageValue(6);
                var before = root.copy();
                var menu = new SmithingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
                menu.getSlot(0).set(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 2));
                menu.getSlot(1).set(root.copy());
                menu.getSlot(2).set(new ItemStack(ingot.getItem(), 2));
                menu.createResult();

                var preview = menu.getSlot(3).getItem().copy();
                var data = MixedHelmetStructure.validData(preview).orElseThrow();
                var upgraded = inverse ? data.right().source() : data.left().source();
                var unchanged = inverse ? data.left().source() : data.right().source();
                require(upgraded.is(helmet(tier).getItem()) && ItemStack.matches(unchanged, vanilla)
                                && preview.getDamageValue() == root.getDamageValue()
                                && preview.getHoverName().equals(root.getHoverName()),
                        "Tier upgrade changed the wrong source or lost live state: " + tier);
                var taken = menu.getSlot(3).safeTake(1, 1, player);
                require(ItemStack.matches(preview, taken) && !taken.isEmpty()
                                && !menu.getSlot(1).hasItem() && menu.getSlot(0).getItem().getCount() == 1
                                && menu.getSlot(2).getItem().getCount() == 1 && ItemStack.matches(root, before),
                        "Tier upgrade payment or pickup failed: " + tier);
                require(effects(player, taken).equals(effectsFor(tier)),
                        "Tier upgrade did not refresh the wearer's effects: " + tier);
            }
        }
    }

    static ItemStack helmet(String tier) {
        return nativeItem(tier, "helmet");
    }

    private static ItemStack nativeItem(String tier, String kind) {
        var id = Identifier.parse("advancednetherite:netherite_" + tier + "_" + kind);
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(id).orElseThrow());
    }

    private static Effects effectsFor(String tier) {
        return new Effects(tier.equals("gold") || tier.equals("diamond"),
                tier.equals("emerald") || tier.equals("diamond"), tier.equals("iron") || tier.equals("diamond"));
    }

    private static Effects effects(ServerPlayer player, ItemStack head) {
        player.setItemSlot(EquipmentSlot.HEAD, head);
        return new Effects(PiglinAi.isWearingSafeArmor(player),
                AdvancedUtil.isWearingEndermanPassiveArmor(player), AdvancedUtil.isWearingPhantomPassiveArmor(player));
    }

    private record Effects(boolean piglins, boolean endermen, boolean phantoms) {
    }
}
