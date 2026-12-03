package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.AbilityMethods;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords.AbilityCooldown;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireInputNetwork;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireInputNetwork.InputRequest;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireSettingsNetwork;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireStupefy;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetRecomposer;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;

import static games.alejandrocoria.mismatchedhelmets.test.JustDirePassivesChecks.installed;
import static games.alejandrocoria.mismatchedhelmets.test.JustDirePassivesChecks.setCharge;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class JustDireStupefyChecks {
    private static final Ability STUPEFY = Ability.STUPEFY;
    private static final int HEAD = JustDireInputNetwork.headSlot();
    private static IntUnaryOperator debit;
    private static List<Smoke> smoke;

    private JustDireStupefyChecks() {
    }

    public static int probeDebit(int amount) {
        return debit == null ? amount : debit.applyAsInt(amount);
    }

    static Mob spawnTarget(ServerPlayer player) {
        var level = player.level();
        var target = EntityType.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        require(target != null, "Missing Stupefy client target");
        var aim = player.getEyePosition().add(player.getViewVector(1).scale(3));
        target.setPos(aim.x, aim.y - target.getEyeHeight(), aim.z);
        target.setNoAi(true);
        target.setNoGravity(true);
        target.setPersistenceRequired();
        require(level.addFreshEntity(target), "Could not insert Stupefy client target");
        target.setTarget(player);
        return target;
    }

    static void verify(MinecraftServer server) {
        var player = RepairFixtures.player(server);
        player.setPos(0.5, 80, 0.5);
        player.setYRot(0);
        player.setXRot(0);
        var level = player.level();
        level.getChunkAt(BlockPos.containing(player.position()));
        var mob = EntityType.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        require(mob != null, "Missing Stupefy raycast fixture");
        mob.setNoAi(true);
        mob.setPos(0.5, 80, 3.5);
        mob.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(20);
        require(level.addFreshEntity(mob), "Could not insert the Stupefy raycast fixture");
        try {
            compareTiers(player, mob);
            budgeting(player, mob);
            slotAndTargetEvent(player, mob);
            inputAuthorization(player, mob);
            clockInheritance(server);
            verifyFeedback(player, mob);
        } finally {
            debit = null;
            mob.discard();
        }
    }

    private static void verifyFeedback(ServerPlayer player, Mob mob) {
        var source = installed("eclipsealloy", STUPEFY);
        var pair = MixedHelmetFactory.createPair(source, new ItemStack(Items.IRON_HELMET));
        for (int particles : new int[]{0, 1}) {
            var root = (particles == 0 ? pair.primary() : pair.inverse()).copy();
            var nativeFeedback = feedback(player, mob, source.copy(), false, particles);
            var mixedFeedback = feedback(player, mob, root, true, particles);
            require(nativeFeedback.equals(mixedFeedback) && nativeFeedback.sounds.stream().map(Sound::event).toList()
                            .equals(List.of(SoundEvents.ILLUSIONER_CAST_SPELL, SoundEvents.CONDUIT_DEACTIVATE, SoundEvents.ENDER_EYE_DEATH)),
                    "Stupefy did not emit each native sound exactly once: " + mixedFeedback);
            require(mixedFeedback.smoke.size() == (particles == 0 ? 1 : 0), "Stupefy ignored the native particle switch");
        }
    }

    private static Feedback feedback(ServerPlayer player, Mob mob, ItemStack root, boolean mixed, int particles) {
        setCharge(root, 15_000);
        ToggleableTool.setCustomSetting(root, "stupefy", particles);
        player.setItemSlot(EquipmentSlot.HEAD, root);
        target(mob, player, true);
        var sounds = new ArrayList<Sound>();
        Consumer<PlayLevelSoundEvent.AtPosition> capture = event -> {
            var holder = event.getSound();
            if (holder != null && List.of(SoundEvents.ILLUSIONER_CAST_SPELL, SoundEvents.CONDUIT_DEACTIVATE, SoundEvents.ENDER_EYE_DEATH)
                    .contains(holder.value())) {
                sounds.add(new Sound(holder.value(), event.getSource(), event.getOriginalVolume(), event.getOriginalPitch()));
            }
        };
        NeoForge.EVENT_BUS.addListener(capture);
        smoke = new ArrayList<>();
        try {
            require(cast(player, root, mixed) && !cast(player, root, mixed), "Feedback fixture cast or repeat failed");
            root.inventoryTick(player.level(), player, EquipmentSlot.HEAD);
            clock(root, 1, true);
            root.inventoryTick(player.level(), player, EquipmentSlot.HEAD);
            root.inventoryTick(player.level(), player, EquipmentSlot.HEAD);
            clock(root, 1, false);
            root.inventoryTick(player.level(), player, EquipmentSlot.HEAD);
            root.inventoryTick(player.level(), player, EquipmentSlot.HEAD);
            return new Feedback(List.copyOf(sounds), List.copyOf(smoke));
        } finally {
            smoke = null;
            NeoForge.EVENT_BUS.unregister(capture);
        }
    }

    public static void observeParticle(ParticleOptions particle, double x, double y, double z, int count,
                                       double dx, double dy, double dz, double speed) {
        if (smoke != null && particle == ParticleTypes.WHITE_SMOKE) {
            smoke.add(new Smoke(x, y, z, count, dx, dy, dz, speed));
        }
    }

    private static void compareTiers(ServerPlayer player, Mob mob) {
        for (String tier : List.of("blazegold", "celestigem", "eclipsealloy")) {
            var donor = installed(tier, STUPEFY);
            int budget = tier.equals("blazegold") ? 0 : 10_000;
            var nativeOutcome = exercise(player, mob, donor.copy(), false, budget);
            var mix = MixedHelmetFactory.createPair(donor, new ItemStack(Items.IRON_HELMET));
            for (var root : List.of(mix.primary(), mix.inverse())) {
                var history = root.get(HelmetsContent.mixedHelmetDataType());
                var left = history.left().source();
                var right = history.right().source();
                var mixedOutcome = exercise(player, mob, root, true, budget);
                require(nativeOutcome.equals(mixedOutcome), "Mixed Stupefy differs from " + tier + ": " + mixedOutcome);
                require(ItemStack.matches(left, history.left().source()) && ItemStack.matches(right, history.right().source()),
                        "Stupefy changed the source snapshots");
            }
        }
    }

    private static Outcome exercise(ServerPlayer player, Mob mob, ItemStack root, boolean mixed, int budget) {
        if (budget > 0) {
            setCharge(root, budget);
        }
        player.setItemSlot(EquipmentSlot.HEAD, root);
        target(mob, player, true);
        var before = root.copy();
        var wall = new BlockPos(0, 81, 2);
        player.level().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        try {
            require(!cast(player, root, mixed) && ItemStack.matches(before, root) && mob.getTarget() == player,
                    "An obstructed cast was not inert");
        } finally {
            player.level().setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
        }
        mob.setPos(8.5, 80, 3.5);
        try {
            require(!cast(player, root, mixed) && ItemStack.matches(before, root) && mob.getTarget() == player,
                    "A cast with no target was not inert");
        } finally {
            mob.setPos(0.5, 80, 3.5);
        }

        require(cast(player, root, mixed) && mob.getTarget() == null
                        && AbilityMethods.getStupefyTargets(root).equals(List.of(mob.getStringUUID())),
                "Stupefy did not record and clear the real target");
        int active = ToggleableTool.getCooldown(root, STUPEFY, true);
        require(active == 100 && !cast(player, root, mixed), "An active clock accepted another cast");
        int spent = budget - charge(root);
        int damage = root.getDamageValue() - before.getDamageValue();
        target(mob, player, false);
        clock(root, 1, true);
        root.inventoryTick(player.level(), player, EquipmentSlot.HEAD);
        require(AbilityMethods.getStupefyTargets(root).isEmpty(), "The active phase retained its target");
        int inactive = ToggleableTool.getCooldown(root, STUPEFY, false);
        require(inactive > 0 && !cast(player, root, mixed), "The inactive phase did not prevent a cast");
        target(mob, player, true);
        clock(root, 1, false);
        var other = new AbilityCooldown("noai", 12, false);
        if (mixed) {
            root.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(other, new AbilityCooldown("stupefy", 1, false)));
        }
        root.inventoryTick(player.level(), player, EquipmentSlot.HEAD);
        require(ToggleableTool.getAnyCooldown(root, STUPEFY) == -1
                        && (!mixed || root.getOrDefault(JustDireDataComponents.ABILITY_COOLDOWNS, List.of()).equals(List.of(other))),
                "Stupefy did not expire independently of other clocks");
        return new Outcome(spent, damage, active, inactive);
    }

    private static void budgeting(ServerPlayer player, Mob mob) {
        var donor = installed("eclipsealloy", STUPEFY);
        var root = MixedHelmetFactory.createPair(donor, new ItemStack(Items.IRON_HELMET)).inverse();
        int cost = STUPEFY.getFeCost();
        setCharge(root, cost - 1);
        player.setItemSlot(EquipmentSlot.HEAD, root);
        target(mob, player, true);
        var before = root.copy();
        require(!cast(player, root, true) && ItemStack.matches(before, root) && mob.getTarget() == player,
                "Stupefy charged an underfunded helmet");
        setCharge(root, cost);
        require(cast(player, root, true) && charge(root) == 0 && mob.getTarget() == null, "An exactly funded cast did not pay");
        target(mob, player, true);
        setCharge(root, cost);
        target(mob, player, false);

        var unbreaking = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING);
        var nativeRoot = donor.copy();
        nativeRoot.enchant(unbreaking, 3);
        var discounted = MixedHelmetFactory.createPair(donor, new ItemStack(Items.IRON_HELMET)).primary();
        discounted.enchant(unbreaking, 3);
        setCharge(nativeRoot, cost);
        setCharge(discounted, cost);
        player.setItemSlot(EquipmentSlot.HEAD, nativeRoot);
        require(cast(player, nativeRoot, false), "The native discounted cast did not run");
        player.setItemSlot(EquipmentSlot.HEAD, discounted);
        require(cast(player, discounted, true) && charge(nativeRoot) == charge(discounted) && charge(discounted) > 0,
                "The mixed debit differed from the native Unbreaking discount");

        var fresh = MixedHelmetFactory.createPair(donor, new ItemStack(Items.IRON_HELMET)).primary();
        var replacement = fresh.copy();
        setCharge(fresh, cost * 2);
        var funded = fresh.copy();
        player.setItemSlot(EquipmentSlot.HEAD, fresh);
        target(mob, player, true);
        try {
            debit = requested -> requested - 1;
            require(!cast(player, fresh, true) && ItemStack.matches(funded, fresh) && mob.getTarget() == player,
                    "A short extraction was not rolled back");
            debit = requested -> {
                player.setItemSlot(EquipmentSlot.HEAD, replacement);
                return requested;
            };
            require(!cast(player, fresh, true) && ItemStack.matches(funded, fresh) && mob.getTarget() == player
                            && player.getItemBySlot(EquipmentSlot.HEAD) == replacement
                            && ToggleableTool.getAnyCooldown(replacement, STUPEFY) == -1,
                    "Replacing the root during extraction leaked an action or a debit");
        } finally {
            debit = null;
        }

        var worn = MixedHelmetFactory.createPair(installed("blazegold", STUPEFY), new ItemStack(Items.IRON_HELMET)).primary();
        worn.setDamageValue(worn.getMaxDamage() - STUPEFY.getDurabilityCost());
        player.setItemSlot(EquipmentSlot.HEAD, worn);
        require(cast(player, worn, true) && worn.isEmpty() && mob.getTarget() == null,
                "A final durability cast should consume the worn helmet and clear the target");
        target(mob, player, true);
    }

    private static void slotAndTargetEvent(ServerPlayer player, Mob mob) {
        var pair = MixedHelmetFactory.createPair(installed("blazegold", STUPEFY), installed("eclipsealloy", Ability.MINDFOG));
        var root = pair.inverse();
        setCharge(root, 15_000);
        player.getInventory().setItem(2, root);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        target(mob, player, true);
        require(JustDireStupefy.activate(player, 2, root) && charge(root) == 10_000 && mob.getTarget() == null,
                "The internally authorized stored cast did not use the effective powered tier");
        root.inventoryTick(player.level(), player, null);
        require(ToggleableTool.getCooldown(root, STUPEFY, true) == 100, "A stored clock advanced");
        target(mob, player, true);
        player.getInventory().setItem(2, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, root);
        target(mob, player, false);
        player.setItemSlot(EquipmentSlot.HEAD, pair.primary());
        target(mob, player, true);
        player.setItemSlot(EquipmentSlot.HEAD, root);
        ToggleableTool.setSetting(root, "stupefy", false);
        target(mob, player, true);
        mob.setPos(0.5, 80, 6.5);
        target(mob, player, false);
        root.inventoryTick(player.level(), player, EquipmentSlot.HEAD);
        require(ToggleableTool.getCooldown(root, STUPEFY, true) == 99, "Worn clocks must progress through toggle changes");
    }

    private static void clockInheritance(MinecraftServer server) {
        var first = installed("celestigem", STUPEFY);
        clock(first, 80, true);
        first.set(JustDireDataComponents.STUPEFY_TARGETS, List.of("native target"));
        var second = installed("eclipsealloy", STUPEFY);
        clock(second, 270, false);
        var pair = MixedHelmetFactory.createPair(first, second);
        for (var root : List.of(pair.primary(), pair.inverse())) {
            require(ToggleableTool.getCooldown(root, STUPEFY, false) == 280
                            && ToggleableTool.getCooldown(root, STUPEFY, true) == -1
                            && AbilityMethods.getStupefyTargets(root).isEmpty(),
                    "Both outputs must inherit the wait without the native target");
        }
        var root = pair.primary();
        clock(root, 23, true);
        root.set(JustDireDataComponents.STUPEFY_TARGETS, List.of("live root target"));
        var transformed = MixedHelmetRecomposer.recompose(root, second, first, server.registryAccess());
        require(ToggleableTool.getCooldown(transformed, STUPEFY, true) == 23
                        && AbilityMethods.getStupefyTargets(transformed).equals(List.of("live root target")),
                "Recomposition lost live target state");
        root.remove(JustDireDataComponents.ABILITY_COOLDOWNS);
        root.remove(JustDireDataComponents.STUPEFY_TARGETS);
        var ready = MixedHelmetRecomposer.recompose(root, second, first, server.registryAccess());
        require(ToggleableTool.getAnyCooldown(ready, STUPEFY) == -1 && AbilityMethods.getStupefyTargets(ready).isEmpty(),
                "Recomposition reimported old target state");

        clock(first, Integer.MAX_VALUE, true);
        var longWait = MixedHelmetFactory.createPair(first, second).primary();
        require(ToggleableTool.getCooldown(longWait, STUPEFY, false) == Integer.MAX_VALUE,
                "Composition overflowed a long native clock");

        first.set(JustDireDataComponents.ABILITY_COOLDOWNS,
                List.of(new AbilityCooldown("stupefy", 2, true), new AbilityCooldown("stupefy", 2, false)));
        try {
            MixedHelmetFactory.createPair(first, second);
        } catch (IllegalArgumentException expected) {
            require(expected.getMessage().contains(STUPEFY.getName() + " cooldown"), "Unexpected composition refusal: " + expected);
            return;
        }
        throw new AssertionError("Composition accepted duplicate Stupefy cooldowns");
    }

    private static void inputAuthorization(ServerPlayer player, Mob mob) {
        mob.setPos(0.5, 80, 3.5);
        int key = 74;
        var worn = JustDireInputChecks.helmet(STUPEFY, key, false, true);
        worn.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.MINDFOG), true);
        JustDireInputChecks.bind(worn, Ability.MINDFOG, key, false, true);
        setCharge(worn, 20_000);
        player.setItemSlot(EquipmentSlot.HEAD, worn);
        target(mob, player, true);

        var accepted = inputBatch(player, 1, key);
        JustDireInputNetwork.handle(player, accepted);
        require(charge(worn) == 15_000 && ToggleableTool.getCooldown(worn, STUPEFY, true) == 100
                        && !ToggleableTool.getSetting(worn, "mindfog") && mob.getTarget() == null,
                "A shared binding did not toggle the passive and pay for one cast");
        worn.remove(JustDireDataComponents.ABILITY_COOLDOWNS);
        worn.remove(JustDireDataComponents.STUPEFY_TARGETS);
        target(mob, player, true);
        var before = worn.copy();
        JustDireInputNetwork.handle(player, accepted);
        require(ItemStack.matches(before, worn) && mob.getTarget() == player, "A consumed token cast again after the clock cleared");

        var stale = inputBatch(player, 2, key);
        var replacement = worn.copy();
        player.setItemSlot(EquipmentSlot.HEAD, replacement);
        JustDireInputNetwork.handle(player, stale);
        require(ItemStack.matches(before, replacement) && mob.getTarget() == player, "Stupefy cast on a replacement root");

        ToggleableTool.setSetting(replacement, "stupefy", false);
        JustDireInputNetwork.handle(player, inputBatch(player, 3, key));
        require(charge(replacement) == 15_000 && ToggleableTool.getAnyCooldown(replacement, STUPEFY) == -1
                        && ToggleableTool.getSetting(replacement, "mindfog") && mob.getTarget() == player,
                "A disabled Stupefy cast or blocked the other bound ability");
    }

    private static InputRequest inputBatch(ServerPlayer player, int sequence, int key) {
        var response = JustDireInputNetwork.handle(player,
                new InputRequest(sequence, key, false, JustDireSettingsNetwork.NONE, List.of()));
        require(response.slots().equals(List.of(HEAD)), "Stupefy input selected an unexpected slot");
        return new InputRequest(sequence, key, false, response.token(), response.slots());
    }

    private static boolean cast(ServerPlayer player, ItemStack root, boolean mixed) {
        if (mixed) {
            return JustDireStupefy.activate(player, HEAD, root);
        }
        int previous = ToggleableTool.getAnyCooldown(root, STUPEFY);
        AbilityMethods.stupefy(player.level(), player, root);
        return previous < 0 && ToggleableTool.getCooldown(root, STUPEFY, true) >= 0;
    }

    private static void clock(ItemStack root, int ticks, boolean active) {
        root.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new AbilityCooldown("stupefy", ticks, active)));
    }

    private static int charge(ItemStack root) {
        return root.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0);
    }

    private static void target(Mob mob, ServerPlayer player, boolean allowed) {
        mob.setTarget(null);
        mob.setTarget(player);
        require((mob.getTarget() == player) == allowed, "Unexpected Stupefy target-event result: " + allowed);
    }

    private record Outcome(int fe, int durability, int active, int inactive) {
    }

    private record Sound(SoundEvent event, SoundSource source, float volume, float pitch) {
    }

    private record Smoke(double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
    }

    private record Feedback(List<Sound> sounds, List<Smoke> smoke) {
    }
}
