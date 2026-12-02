package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.compatibility.forbiddenarcanus.ForbiddenModifiers;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.ForbiddenArcanusHelmetChecks.id;
import static games.alejandrocoria.mismatchedhelmets.test.ForbiddenArcanusHelmetChecks.item;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class ForbiddenModifierHelmetChecks {
    private static final ForbiddenModifiers ETERNAL = new ForbiddenModifiers(true, false);
    private static final ForbiddenModifiers SOULBOUND = new ForbiddenModifiers(false, true);
    private static final ForbiddenModifiers BOTH = ETERNAL.union(SOULBOUND);

    private ForbiddenModifierHelmetChecks() {
    }

    static void verify(MinecraftServer server) {
        var player = RepairFixtures.player(server);
        var eternal = install(player, item("draco_arcanus_helmet"), "eternal", false);
        var soulbound = install(player, item("tyr_helmet"), "soulbound", false);
        var iron = new ItemStack(Items.IRON_HELMET);
        for (var state : List.of(ETERNAL, SOULBOUND, BOTH)) {
            var left = state.eternal() ? eternal : iron;
            var right = state.soulbound() ? soulbound : iron;
            var menu = new WorkbenchMenu(301, player.getInventory());
            menu.getSlot(0).set(left.copy());
            menu.getSlot(1).set(right.copy());
            var first = menu.getSlot(2).getItem().copy();
            var second = menu.getSlot(3).getItem().copy();
            require(ItemStack.matches(second, menu.getSlot(3).safeTake(1, 1, player))
                            && menu.isCommitted() && !menu.getSlot(0).hasItem() && !menu.getSlot(1).hasItem(),
                    "Workbench failed to extract and pay for the modifier pair");
            menu.removed(player);
            for (var root : List.of(first, second)) {
                checkState(root, state);
                var data = MixedHelmetStructure.validData(root).orElseThrow();
                require(ItemStack.matches(data.left().source(), root == first ? left : right)
                                && ItemStack.matches(data.right().source(), root == first ? right : left),
                        "Modifier inheritance altered source history");
            }
        }

        var pair = ForbiddenArcanusHelmetChecks.pair(server, item("tyr_helmet"), iron);
        var primaryBefore = pair.primary().copy();
        var inverseBefore = pair.inverse().copy();
        checkPurchased(player, pair.primary(), "eternal", "soulbound", true);
        var dual = checkPurchased(player, pair.inverse(), "soulbound", "eternal", false);
        require(ItemStack.matches(primaryBefore, pair.primary()) && ItemStack.matches(inverseBefore, pair.inverse()),
                "Paid modifiers changed an original workbench output");

        var worn = dual.copy();
        player.setItemSlot(EquipmentSlot.HEAD, worn);
        worn.hurtAndBreak(10_000, player, EquipmentSlot.HEAD);
        require(ItemStack.matches(worn, dual), "Eternal did not prevent real durability loss");
        checkDeath(server, dual, true);
        checkDeath(server, primaryBefore, false);
    }

    private static ItemStack checkPurchased(ServerPlayer player, ItemStack root, String first, String second, boolean shift) {
        var named = root.copy();
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Smithing control"));
        named.setDamageValue(11);
        var installed = install(player, named, first, shift);
        checkState(installed, first.equals("eternal") ? ETERNAL : SOULBOUND);
        var dual = install(player, installed, second, !shift);
        checkState(dual, BOTH);
        checkSourcesAndName(root, named, dual);
        require(SmithingChecks.preview(modifierMenu(player, dual, second)).isEmpty(), "Duplicate modifier created a result");

        var trimming = SmithingChecks.ready(player, new ItemStack(Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE), dual.copy(),
                new ItemStack(Items.AMETHYST_SHARD));
        var trimmed = SmithingChecks.take(player, trimming, false);
        checkState(trimmed, BOTH);
        var trimmedData = MixedHelmetStructure.validData(trimmed).orElseThrow();
        require(trimmedData.left().source().has(DataComponents.TRIM) && trimmedData.right().source().has(DataComponents.TRIM),
                "Modifier support interfered with source-wise trimming");
        checkCodecs(player.level().getServer(), trimmed);
        return trimmed;
    }

    private static void checkSourcesAndName(ItemStack original, ItemStack named, ItemStack modified) {
        var originalData = MixedHelmetStructure.validData(original).orElseThrow();
        var modifiedData = MixedHelmetStructure.validData(modified).orElseThrow();
        require(originalData.equals(modifiedData) && modified.getHoverName().equals(named.getHoverName()),
                "Paid modifier changed source history or a custom name");
    }

    private static ItemStack install(ServerPlayer player, ItemStack root, String kind, boolean shift) {
        var menu = modifierMenu(player, root, kind);
        var preview = SmithingChecks.preview(menu).copy();
        var recipe = SmithingChecks.recipeUsed(menu);
        require(!preview.isEmpty() && recipe != null && recipe.id().identifier().equals(id("apply_modifier/" + kind)),
                "Missing native smithing recipe for " + kind + " on " + root);
        int templates = menu.getSlot(SmithingMenu.TEMPLATE_SLOT).getItem().getCount();
        int additions = menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem().getCount();
        int credits = SmithingCredits.count(player, recipe.id().identifier());
        var result = SmithingChecks.take(player, menu, shift);
        require(ItemStack.matches(result, preview), "Extraction disagreed with the preview of " + kind + " on " + root);
        require(!menu.getSlot(SmithingMenu.BASE_SLOT).hasItem()
                        && menu.getSlot(SmithingMenu.TEMPLATE_SLOT).getItem().getCount() == templates - 1
                        && menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem().getCount() == additions - 1,
                "Wrong payment for " + kind + " on " + root);
        require(SmithingCredits.count(player, recipe.id().identifier()) == credits + 1
                        && SmithingChecks.take(player, menu, shift).isEmpty(),
                "Modifier did not award exactly one recipe or left a second output for " + kind);
        return result;
    }

    private static SmithingMenu modifierMenu(ServerPlayer player, ItemStack root, String kind) {
        return SmithingChecks.ready(player, item("apply_modifier_smithing_template").copyWithCount(2), root.copy(),
                item(kind.equals("eternal") ? "eternal_stella" : "soul_binding_crystal").copyWithCount(2));
    }

    private static void checkState(ItemStack root, ForbiddenModifiers expected) {
        require(MixedHelmetStructure.validData(root).isPresent()
                        && root.getOrDefault(HelmetsContent.forbiddenModifiersType(), ForbiddenModifiers.EMPTY).equals(expected),
                "Invalid helmet structure or wrong root flags: " + root);
        var nativeType = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(id("modifier"));
        var nativeHolder = (Holder<?>) root.get(nativeType);
        require(nativeHolder != null && nativeHolder.unwrapKey().orElseThrow().identifier()
                        .equals(id(expected.soulbound() ? "soulbound" : "eternal")),
                "Wrong native modifier projection: " + root);
        require(expected.eternal() ? !root.has(DataComponents.MAX_DAMAGE) && !root.has(DataComponents.DAMAGE)
                        : root.isDamageableItem(), "Wrong live durability for " + expected);
    }

    private static void checkCodecs(MinecraftServer server, ItemStack root) {
        var ops = RegistryOps.create(NbtOps.INSTANCE, server.registryAccess());
        var loaded = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, root).getOrThrow()).getOrThrow();
        require(ItemStack.matches(root, loaded), "Persistent codec changed paid modifiers or sources");
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
        try {
            ItemStack.STREAM_CODEC.encode(buffer, root);
            require(ItemStack.matches(root, ItemStack.STREAM_CODEC.decode(buffer)), "Network codec changed paid modifiers or sources");
        } finally {
            buffer.release();
        }
    }

    private static void checkDeath(MinecraftServer server, ItemStack helmet, boolean retained) {
        var player = RepairFixtures.player(server);
        var channel = new EmbeddedChannel(player.connection.getConnection());
        player.connection.markClientLoaded();
        try {
            player.setPos(.5, 65, .5);
            player.setItemSlot(EquipmentSlot.HEAD, helmet.copy());
            player.getInventory().setItem(0, new ItemStack(Items.APPLE));
            require(player.hurtServer(server.overworld(), player.damageSources().fellOutOfWorld(), 10_000)
                            && player.isDeadOrDying(), "Soulbound control did not die");
            var respawned = server.getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
            try {
                var head = respawned.getItemBySlot(EquipmentSlot.HEAD);
                require(retained ? ItemStack.matches(head, helmet) : head.isEmpty(), "Wrong helmet after native respawn");
                require(!respawned.getInventory().contains(new ItemStack(Items.APPLE)), "Soulbound returned ordinary inventory");
            } finally {
                server.getPlayerList().remove(respawned);
            }
        } finally {
            channel.finishAndReleaseAll();
        }
    }
}
