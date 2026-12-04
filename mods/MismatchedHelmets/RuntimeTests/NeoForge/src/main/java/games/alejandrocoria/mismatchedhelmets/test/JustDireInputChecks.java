package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHeldToggleCompatibility;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireInputNetwork;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireInputNetwork.InputRequest;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireSettingsNetwork;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.JustDireSettingsChecks.HEAD;
import static games.alejandrocoria.mismatchedhelmets.test.JustDireSettingsChecks.enabled;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class JustDireInputChecks {
    private JustDireInputChecks() {
    }

    static void verify(MinecraftServer server) {
        var player = RepairFixtures.player(server);
        var inventory = player.getInventory();
        var worn = helmet(Ability.MINDFOG, 71, false, true);
        var stored = helmet(Ability.MINDFOG, 71, false, false);
        var held = helmet(Ability.MINDFOG, 71, false, true);
        inventory.setItem(HEAD, worn);
        inventory.setItem(2, stored);
        inventory.setItem(0, held);

        var prepare = new InputRequest(1, 71, false, JustDireSettingsNetwork.NONE, List.of());
        var batch = JustDireInputNetwork.handle(player, prepare);
        require(batch.slots().equals(List.of(2, HEAD)), "Server did not distinguish equipped and stored bindings");
        var replacement = stored.copy();
        inventory.setItem(2, replacement);
        JustDireSettingsChecks.charge(player, HEAD, 25);
        var apply = new InputRequest(1, 71, false, batch.token(), batch.slots());
        JustDireInputNetwork.handle(player, apply);
        JustDireInputNetwork.handle(player, apply);
        require(!enabled(worn, Ability.MINDFOG) && enabled(replacement, Ability.MINDFOG) && enabled(held, Ability.MINDFOG),
                "A valid edit was lost to charging or a replay/replacement was edited");

        var offhand = helmet(Ability.WATERBREATHING, 4, true, false);
        inventory.setItem(Inventory.SLOT_OFFHAND, offhand);
        batch = JustDireInputNetwork.handle(player, new InputRequest(2, 4, true, JustDireSettingsNetwork.NONE, List.of()));
        require(batch.slots().equals(List.of(Inventory.SLOT_OFFHAND)), "Extra mouse button did not address the offhand");
        JustDireInputNetwork.handle(player, new InputRequest(2, 4, true, batch.token(), List.of(0, Inventory.SLOT_OFFHAND)));
        JustDireInputNetwork.handle(player, new InputRequest(2, 4, true, batch.token(), batch.slots()));
        require(enabled(offhand, Ability.WATERBREATHING), "An expanded or previously rejected batch changed a root");
        require(JustDireInputNetwork.handle(player, new InputRequest(3, 1, true, JustDireSettingsNetwork.NONE, List.of())).slots().isEmpty(),
                "Ordinary right click became a binding");

        require(!JustDireHeldToggleCompatibility.toggle(player, InteractionHand.OFF_HAND), "Offhand bypassed the main-hand choice");
        require(JustDireHeldToggleCompatibility.toggle(player, InteractionHand.MAIN_HAND) && !globallyEnabled(held)
                && globallyEnabled(offhand), "Held toggle edited the wrong helmet");
        inventory.setItem(0, JustDireSettingsChecks.helmet());
        require(!JustDireHeldToggleCompatibility.toggle(player, InteractionHand.OFF_HAND) && globallyEnabled(offhand),
                "Mixed held toggle bypassed native JDT priority");
        inventory.setItem(0, ItemStack.EMPTY);
        require(JustDireHeldToggleCompatibility.toggle(player, InteractionHand.OFF_HAND) && !globallyEnabled(offhand), "Offhand fallback failed");
        sharedActiveBinding(RepairFixtures.player(server));
        lavaBindings(RepairFixtures.player(server));
    }

    private static void lavaBindings(ServerPlayer player) {
        var inventory = player.getInventory();
        var worn = JustDireHelmetLavaChecks.hybrid(false, true);
        var stored = JustDireHelmetLavaChecks.hybrid(true, true);
        bind(worn, Ability.LAVAREPAIR, 4, true, true);
        bind(stored, Ability.LAVAREPAIR, 4, true, true);
        var ineligible = MixedHelmetFactory.createPair(JustDireSettingsChecks.helmet(), new ItemStack(Items.IRON_HELMET)).primary();
        bind(ineligible, Ability.LAVAREPAIR, 4, true, false);
        inventory.setItem(HEAD, worn);
        inventory.setItem(2, stored);
        inventory.setItem(3, ineligible);

        var prepared = JustDireInputNetwork.handle(player, new InputRequest(1, 4, true, JustDireSettingsNetwork.NONE, List.of()));
        require(prepared.slots().equals(List.of(HEAD)), "Equipped-only Lava bind selected stored or ineligible helmets");
        JustDireInputNetwork.handle(player, new InputRequest(1, 4, true, prepared.token(), prepared.slots()));
        require(!enabled(worn, Ability.LAVAREPAIR) && enabled(stored, Ability.LAVAREPAIR), "Mouse bind edited the wrong Lava switch");

        stored.remove(JustDireDataComponents.ABILITY_BINDINGS);
        bind(stored, Ability.LAVAREPAIR, 71, false, false);
        stored.set(JustDireDataComponents.TOOL_ENABLED, false);
        prepared = JustDireInputNetwork.handle(player, new InputRequest(2, 71, false, JustDireSettingsNetwork.NONE, List.of()));
        require(prepared.slots().equals(List.of(2)), "Inventory-enabled Lava bind did not address the stored helmet");
        var expected = stored.copy();
        ToggleableTool.setSetting(expected, Ability.LAVAREPAIR.getName(), false);
        JustDireInputNetwork.handle(player, new InputRequest(2, 71, false, prepared.token(), prepared.slots()));
        require(ItemStack.matches(expected, stored), "Lava binding with the global switch off changed anything except its own switch");
    }

    private static void sharedActiveBinding(ServerPlayer player) {
        int key = 75;
        var inventory = player.getInventory();
        player.setPos(.5, 80, .5);
        player.setYRot(0);
        player.setXRot(0);
        player.level().getChunkAt(BlockPos.containing(player.position()));
        var target = JustDireStupefyChecks.spawnTarget(player);
        try {
            int sequence = 0;
            for (int energy : new int[]{52_000, 55_000, 105_000, 155_000}) {
                var source = JustDirePassivesChecks.installed("eclipsealloy", Ability.DEBUFFREMOVER);
                source.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.STUPEFY), true);
                source.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.NOAI), true);
                var pair = MixedHelmetFactory.createPair(source, new ItemStack(Items.IRON_HELMET));
                for (var root : List.of(source, pair.primary(), pair.inverse())) {
                    bind(root, Ability.NOAI, key, false, true);
                    bind(root, Ability.DEBUFFREMOVER, key, false, true);
                    bind(root, Ability.STUPEFY, key, false, true);
                    JustDirePassivesChecks.setCharge(root, energy);
                    inventory.setItem(HEAD, root);
                    target.setTarget(player);
                    player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600));
                    InputRequest apply = null;
                    if (root == source) {
                        ((ToggleableTool) source.getItem()).useAbility(player.level(), player, source, key, false);
                    } else {
                        var batch = JustDireInputNetwork.handle(player, new InputRequest(++sequence, key, false,
                                JustDireSettingsNetwork.NONE, List.of()));
                        require(batch.slots().equals(List.of(HEAD)), "A shared active bind did not select the worn helmet");
                        apply = new InputRequest(sequence, key, false, batch.token(), batch.slots());
                        JustDireInputNetwork.handle(player, apply);
                    }

                    boolean remove = energy >= 55_000;
                    boolean noAi = energy >= 155_000;
                    int remaining = energy - 5_000 - (remove ? 50_000 : 0) - (noAi ? 100_000 : 0);
                    require(target.getTarget() == null && ToggleableTool.getCooldown(root, Ability.STUPEFY, true) == 100
                                    && ToggleableTool.getCooldown(root, Ability.DEBUFFREMOVER, false) == (remove ? 400 : -1)
                                    && ToggleableTool.getCooldown(root, Ability.NOAI, false) == (noAi ? 2400 : -1)
                                    && player.hasEffect(MobEffects.WEAKNESS) != remove
                                    && root.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0) == remaining,
                            "Shared bind did not follow native Stupefy, Debuff Remover and No AI order and live FE");
                    if (apply != null) {
                        root.remove(JustDireDataComponents.ABILITY_COOLDOWNS);
                        JustDirePassivesChecks.setCharge(root, 155_000);
                        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600));
                        var before = root.copy();
                        JustDireInputNetwork.handle(player, apply);
                        require(ItemStack.matches(before, root) && player.hasEffect(MobEffects.WEAKNESS), "Replayed input paid for a second removal");
                    }
                }
            }
        } finally {
            target.discard();
        }
    }

    static ItemStack helmet(Ability ability, int key, boolean mouse, boolean equipped) {
        var source = JustDirePassivesChecks.installed("eclipsealloy", ability);
        bind(source, ability, key, mouse, equipped);
        return MixedHelmetFactory.createPair(source, new ItemStack(Items.IRON_HELMET)).primary();
    }

    static void bind(ItemStack stack, Ability ability, int key, boolean mouse, boolean equipped) {
        var records = new ArrayList<>(stack.getOrDefault(JustDireDataComponents.ABILITY_BINDINGS, List.of()));
        records.add(new ToolRecords.AbilityBinding(ability.getName(), key, mouse, equipped));
        stack.set(JustDireDataComponents.ABILITY_BINDINGS, List.copyOf(records));
        stack.set(JustDireDataComponents.ABILITY_BINDING_MODES.get(ability), 2);
    }

    static boolean globallyEnabled(ItemStack stack) {
        return stack.getOrDefault(JustDireDataComponents.TOOL_ENABLED, true);
    }
}
