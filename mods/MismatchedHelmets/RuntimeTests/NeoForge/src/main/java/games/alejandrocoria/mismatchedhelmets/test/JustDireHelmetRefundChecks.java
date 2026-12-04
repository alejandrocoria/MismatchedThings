package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords.AbilityBinding;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireInputNetwork;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireInputNetwork.InputRequest;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireSettingsNetwork;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetPair;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.ArmorHurtEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class JustDireHelmetRefundChecks {
    private static final int HEAD = JustDireInputNetwork.headSlot();
    private static final int STORAGE = 2;
    private static final int KEY = 74;
    private final StringBuilder evidence = new StringBuilder();
    private Trial observed;

    private JustDireHelmetRefundChecks() {
    }

    static void verify(MinecraftServer server) {
        var checks = new JustDireHelmetRefundChecks();
        Consumer<EntityJoinLevelEvent> drop = checks::observeDrop;
        Consumer<ArmorHurtEvent> wear = checks::cancelWear;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, drop);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, wear);
        try {
            checks.checkBreaks(server);
            Files.writeString(Path.of("refunds.txt"), checks.evidence);
        } catch (IOException failure) {
            throw new IllegalStateException("Could not write the helmet refund report", failure);
        } finally {
            NeoForge.EVENT_BUS.unregister(drop);
            NeoForge.EVENT_BUS.unregister(wear);
        }
    }

    private void cancelWear(ArmorHurtEvent event) {
        if (observed != null && observed.cancelWear && event.getEntity() == observed.player) {
            event.setCanceled(true);
        }
    }

    private void checkBreaks(MinecraftServer server) {
        server.setDifficulty(Difficulty.NORMAL, true);
        var damagePair = pair("blazegold_helmet");
        var upgrade = nativeItem("upgrade_stupefy");
        equippedHit(server, "HEAD blazegold owner", damagePair.primary(), upgrade, false, false);
        equippedHit(server, "HEAD inverse inherited ability", damagePair.inverse(), null, false, false);
        equippedHit(server, "cancelled HEAD wear", pair("blazegold_helmet").primary(), null, true, false);
        equippedHit(server, "funded HEAD wear", pair("eclipsealloy_helmet").primary(), null, false, true);
        var uninstalled = pair("blazegold_helmet").primary();
        uninstalled.remove(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.STUPEFY));
        equippedHit(server, "credit without installed ability", uninstalled, null, false, false);

        var castPair = pair("blazegold_helmet");
        storedStupefy(server, "stored Stupefy blazegold owner", castPair.primary(), upgrade);
        storedStupefy(server, "stored Stupefy inverse inherited ability", castPair.inverse(), null);
        paidBreak(server, upgrade);
        if (Boolean.getBoolean("helmets.test.jdtWearSiblings")) {
            siblingBreak(server, "Boots", "ferricore_boots", "stepheight", Items.DIAMOND_BOOTS, EquipmentSlot.FEET);
            siblingBreak(server, "Leggings", "ferricore_leggings", "walkspeed", Items.DIAMOND_LEGGINGS, EquipmentSlot.LEGS);
        }
    }

    private void paidBreak(MinecraftServer server, Item upgrade) {
        var player = player(server);
        var mixed = MixedHelmetFactory.createPair(new ItemStack(Items.DIAMOND_HELMET), new ItemStack(nativeItem("blazegold_helmet"))).primary();
        var menu = SmithingChecks.ready(player, ItemStack.EMPTY, mixed, new ItemStack(upgrade));
        var paid = SmithingChecks.take(player, menu, false);
        require(!paid.isEmpty() && !menu.getSlot(2).hasItem(), "The paid refund fixture did not consume its upgrade");
        paid.set(JustDireDataComponents.TOOL_ENABLED, false);
        ToggleableTool.setSetting(paid, Ability.STUPEFY.getName(), false);
        equippedHit(server, "root smithing purchase with switches off", paid, upgrade, false, false);
    }

    private static MixedHelmetPair pair(String nativeName) {
        return MixedHelmetFactory.createPair(installed(nativeName, Ability.STUPEFY), new ItemStack(Items.DIAMOND_HELMET));
    }

    private void equippedHit(MinecraftServer server, String name, ItemStack root, Item refund, boolean cancelWear, boolean funded) {
        var player = player(server);
        root.setDamageValue(root.getMaxDamage() - 1);
        if (funded) {
            root.set(JustDireDataComponents.FORGE_ENERGY, 1000);
        }
        player.setItemSlot(EquipmentSlot.HEAD, root);
        boolean breaks = !cancelWear && !funded;
        run(name, new Trial(root, player, HEAD, cancelWear), breaks, refund, () -> {
            JustDireHelmetWearChecks.incomingHit(player);
            if (!breaks) {
                require(root.getDamageValue() == root.getMaxDamage() - 1, "Protected helmet took durability wear");
                if (funded) {
                    require(root.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0) == 800, "Powered wear did not spend FE");
                }
            }
        });
    }

    private void storedStupefy(MinecraftServer server, String name, ItemStack root, Item refund) {
        var player = player(server);
        player.setYRot(0);
        player.setXRot(0);
        var target = JustDireStupefyChecks.spawnTarget(player);

        String ability = Ability.STUPEFY.getName();
        root.set(JustDireDataComponents.ABILITY_BINDINGS, List.of(new AbilityBinding(ability, KEY, false, false)));
        root.set(JustDireDataComponents.ABILITY_BINDING_MODES.get(Ability.STUPEFY), 2);
        root.setDamageValue(root.getMaxDamage() - Ability.STUPEFY.getDurabilityCost());
        player.getInventory().setItem(STORAGE, root);
        try {
            run(name, new Trial(root, player, STORAGE, false), true, refund, () -> {
                require(target.getTarget() == player && player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                        && player.getInventory().getSelectedItem().isEmpty(), "Stored cast fixture is not isolated");
                var reply = JustDireInputNetwork.handle(player, new InputRequest(1, KEY, false, JustDireSettingsNetwork.NONE, List.of()));
                require(reply.slots().equals(List.of(STORAGE)), "Stupefy did not select the stored helmet");
                var request = new InputRequest(1, KEY, false, reply.token(), reply.slots());
                JustDireInputNetwork.handle(player, request);
                require(target.getTarget() == null, "Stored Stupefy did not execute");
                JustDireInputNetwork.handle(player, request);
            });
        } finally {
            target.discard();
        }
    }

    private void siblingBreak(MinecraftServer server, String product, String nativeName, String ability, Item ordinary, EquipmentSlot slot) {
        var player = player(server);
        var menu = new WorkbenchMenu(41, player.getInventory());
        menu.getSlot(0).set(installed(nativeName, Ability.byName(ability)));
        menu.getSlot(1).set(new ItemStack(ordinary));
        var root = menu.getSlot(2).getItem().copy();
        require(!root.isEmpty(), "Could not build the " + product + " control");
        root.setDamageValue(root.getMaxDamage() - 1);
        player.setItemSlot(slot, root);
        run(product + " production control", new Trial(root, player, slot.getIndex(Inventory.INVENTORY_SIZE), false),
                true, nativeItem("upgrade_" + ability), () -> {
                    int[] breaks = {0};
                    root.hurtAndBreak(1, player.level(), player, item -> breaks[0]++);
                    require(breaks[0] == 1, "The sibling's ordinary break callback changed");
                });
    }

    private void run(String name, Trial trial, boolean breaks, Item refund, Runnable action) {
        observed = trial;
        try {
            action.run();
            require(trial.root.isEmpty() == breaks, name + ": wrong break result");
            require(trial.player.getInventory().getItem(trial.slot).isEmpty() == breaks, name + ": wrong live slot after the action");
            require(trial.drops.size() == (refund == null ? 0 : 1), name + ": wrong upgrade drop count");
            if (refund != null) {
                var entity = trial.drops.getFirst();
                require(entity.getItem().is(refund) && entity.getItem().getCount() == 1, name + ": incorrect refund item " + entity.getItem());
                require(trial.player.level().getEntity(entity.getId()) == entity, name + ": refund entity was not added to the level");
            }
            evidence.append(name).append(": consumed=").append(breaks)
                    .append(", native upgrade drops=").append(trial.drops.size()).append('\n');
        } finally {
            trial.drops.forEach(ItemEntity::discard);
            observed = null;
        }
    }

    private void observeDrop(EntityJoinLevelEvent event) {
        if (observed == null || event.getLevel() != observed.player.level() || !(event.getEntity() instanceof ItemEntity entity)) {
            return;
        }
        var id = BuiltInRegistries.ITEM.getKey(entity.getItem().getItem());
        if (id.getNamespace().equals("justdirethings") && id.getPath().startsWith("upgrade_")) {
            require(observed.root.isEmpty(), "An upgrade was dropped before the old item was consumed");
            observed.drops.add(entity);
        }
    }

    private static ItemStack installed(String nativeName, Ability ability) {
        var root = new ItemStack(nativeItem(nativeName));
        root.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(ability), true);
        return root;
    }

    private static ServerPlayer player(MinecraftServer server) {
        var player = RepairFixtures.player(server);
        // StructureChecks keeps this chunk loaded and tracking entities for its world checks.
        var chunk = GrindstoneChecks.STATION_CHUNK;
        player.setPos(chunk.x() * 16 + 4.5, 90, chunk.z() * 16 + 4.5);
        return player;
    }

    private static Item nativeItem(String name) {
        return BuiltInRegistries.ITEM.get(Identifier.fromNamespaceAndPath("justdirethings", name)).orElseThrow().value();
    }

    private static final class Trial {
        final ItemStack root;
        final ServerPlayer player;
        final int slot;
        final boolean cancelWear;
        final List<ItemEntity> drops = new ArrayList<>();

        Trial(ItemStack root, ServerPlayer player, int slot, boolean cancelWear) {
            this.root = root;
            this.player = player;
            this.slot = slot;
            this.cancelWear = cancelWear;
        }
    }
}
