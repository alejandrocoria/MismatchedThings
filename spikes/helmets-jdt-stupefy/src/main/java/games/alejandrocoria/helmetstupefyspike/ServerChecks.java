package games.alejandrocoria.helmetstupefyspike;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.AbilityMethods;
import com.direwolf20.justdirethings.common.items.interfaces.PoweredItem;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords.AbilityCooldown;
import com.mojang.authlib.GameProfile;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static games.alejandrocoria.helmetstupefyspike.Candidate.ABILITY;
import static games.alejandrocoria.helmetstupefyspike.StupefySpike.nativeStack;
import static games.alejandrocoria.helmetstupefyspike.StupefySpike.require;

final class ServerChecks {
    private ServerChecks() {
    }

    static String verify(MinecraftServer server) {
        var player = player(server);
        var level = server.overworld();
        level.getChunkAt(BlockPos.containing(player.position()));
        var mob = EntityType.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        require(mob != null, "Could not create real raycast target");
        mob.setNoAi(true);
        mob.setPos(0.5, 80, 3.5);
        mob.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(20);
        require(level.addFreshEntity(mob), "Could not insert real raycast target");

        var report = new StringBuilder();
        var sounds = new Sounds();
        NeoForge.EVENT_BUS.addListener(sounds);
        try {
            for (String tier : List.of("blazegold", "celestigem", "eclipsealloy")) {
                verifyTier(player, mob, tier, sounds, report);
            }
            coexist(player, mob);
        } finally {
            NeoForge.EVENT_BUS.unregister(sounds);
            mob.discard();
        }
        return report.append("Both orientations and real target-event coexistence with Mind Fog passed.\n").toString();
    }

    private static void verifyTier(ServerPlayer player, Mob mob, String tier, Sounds sounds, StringBuilder report) {
        var donor = nativeStack(tier + "_helmet", ABILITY);
        var nativeTool = (ToggleableTool) donor.getItem();
        int startCharge = donor.getItem() instanceof PoweredItem powered
                ? Math.min(powered.getMaxEnergy(), ABILITY.getFeCost() * 3) : 0;
        var control = donor.copy();
        var nativeOutcome = run(player, mob, control, false, startCharge, sounds);
        var pair = MixedHelmetFactory.createPair(donor, new ItemStack(Items.IRON_HELMET));
        for (var root : List.of(pair.primary(), pair.inverse())) {
            var history = root.get(HelmetsContent.mixedHelmetDataType());
            var left = history.left().source();
            var right = history.right().source();
            var outcome = run(player, mob, root, true, startCharge, sounds);
            require(nativeOutcome.equals(outcome), "Mixed outcome differs from " + tier + ": " + nativeOutcome + " vs " + outcome);
            require(ItemStack.matches(left, history.left().source()) && ItemStack.matches(right, history.right().source()),
                    "Cast or expiry changed the source snapshots");
        }

        var params = nativeTool.getAbilityParams(ABILITY);
        if (startCharge > 0) {
            for (int offered : new int[]{ABILITY.getFeCost() - 1, ABILITY.getFeCost()}) {
                var nativeCheck = gate(player, mob, donor.copy(), false, offered);
                var mixed = MixedHelmetFactory.createPair(donor, new ItemStack(Items.IRON_HELMET)).inverse();
                require(nativeCheck.equals(gate(player, mob, mixed, true, offered)), "FE boundary differed at " + offered);
                report.append(tier).append(" at ").append(offered).append(" FE: ").append(nativeCheck).append('\n');
            }
        }
        report.append(tier).append(": ").append(nativeOutcome)
                .append(" native active/inactive=").append(params.activeCooldown).append('/').append(params.cooldown)
                .append(", slider=").append(params.minSlider).append("..").append(params.maxSlider).append('\n');
    }

    private static Outcome run(ServerPlayer player, Mob mob, ItemStack root, boolean mixed, int initial, Sounds sounds) {
        setCharge(root, initial);
        player.setItemSlot(EquipmentSlot.HEAD, root);
        target(mob, player, true);
        var level = (ServerLevel) player.level();
        var wall = new BlockPos(0, 81, 2);
        require(level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState()), "Could not install line-of-sight obstacle");
        var before = root.copy();
        try {
            require(!cast(player, root, mixed) && ItemStack.matches(root, before) && mob.getTarget() == player,
                    "A blocked native raycast charged or changed the target");
        } finally {
            level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
        }

        sounds.events.clear();
        require(cast(player, root, mixed) && mob.getTarget() == null
                        && AbilityMethods.getStupefyTargets(root).equals(List.of(mob.getStringUUID())),
                "Native raycast did not clear and record the mob");
        int active = ToggleableTool.getCooldown(root, ABILITY, true);
        require(active > 0 && !cast(player, root, mixed), "A second cast bypassed the active clock");
        int fe = initial - Candidate.charge(root);
        int durability = root.getDamageValue() - before.getDamageValue();
        target(mob, player, false);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.MAINHAND, root);
        tick(player, root, mixed, EquipmentSlot.MAINHAND);
        require(ToggleableTool.getCooldown(root, ABILITY, true) == active, "Stupefy clock ran outside HEAD");
        target(mob, player, true);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, root);
        target(mob, player, false);

        root.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new AbilityCooldown("stupefy", 1, true)));
        for (int i = 0; i < 3 && ToggleableTool.getCooldown(root, ABILITY, true) >= 0; i++) {
            tick(player, root, mixed, EquipmentSlot.HEAD);
        }
        int inactive = ToggleableTool.getCooldown(root, ABILITY, false);
        require(inactive > 0 && AbilityMethods.getStupefyTargets(root).isEmpty(),
                "The active clock did not release the UUID and enter cooldown");
        target(mob, player, true);
        require(!cast(player, root, mixed), "A second cast bypassed the inactive clock");
        root.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new AbilityCooldown("stupefy", 1, false)));
        for (int i = 0; i < 3 && ToggleableTool.getAnyCooldown(root, ABILITY) >= 0; i++) {
            tick(player, root, mixed, EquipmentSlot.HEAD);
        }
        require(ToggleableTool.getAnyCooldown(root, ABILITY) < 0
                        && sounds.events.equals(List.of("cast", "active end", "ready")),
                "Native sound/expiry order differed: " + sounds.events);
        return new Outcome(fe, durability, active, inactive, List.copyOf(sounds.events));
    }

    private static Gate gate(ServerPlayer player, Mob mob, ItemStack root, boolean mixed, int charge) {
        setCharge(root, charge);
        player.setItemSlot(EquipmentSlot.HEAD, root);
        target(mob, player, true);
        boolean cast = cast(player, root, mixed);
        mob.setTarget(player);
        return new Gate(cast, Candidate.charge(root), mob.getTarget() == player);
    }

    private static void coexist(ServerPlayer player, Mob mob) {
        var lower = nativeStack("blazegold_helmet", ABILITY);
        var upper = nativeStack("eclipsealloy_helmet", Ability.MINDFOG);
        var pair = MixedHelmetFactory.createPair(lower, upper);
        for (var root : List.of(pair.primary(), pair.inverse())) {
            setCharge(root, ABILITY.getFeCost() * 3);
            player.setItemSlot(EquipmentSlot.HEAD, root);
            mob.setPos(0.5, 80, 6.5);
            target(mob, player, false);
            mob.setPos(0.5, 80, 3.5);
            target(mob, player, true);
            require(Candidate.cast(player), "Combined target view did not cast");
            target(mob, player, false);
            mob.setPos(0.5, 80, 6.5);
            root.set(JustDireDataComponents.ABILITY_TOGGLES.get(ABILITY), false);
            target(mob, player, false);
            mob.setPos(0.5, 80, 3.5);
            target(mob, player, true);
        }
    }

    private static void setCharge(ItemStack root, int charge) {
        if (charge > 0) {
            root.set(JustDireDataComponents.FORGE_ENERGY, charge);
        }
    }

    private static boolean cast(ServerPlayer player, ItemStack root, boolean mixed) {
        if (mixed) {
            return Candidate.cast(player);
        }
        int previous = ToggleableTool.getAnyCooldown(root, ABILITY);
        require(!AbilityMethods.stupefy(player.level(), player, root), "Native Stupefy unexpectedly reported success");
        return previous < 0 && ToggleableTool.getCooldown(root, ABILITY, true) >= 0;
    }

    private static void tick(ServerPlayer player, ItemStack root, boolean mixed, EquipmentSlot slot) {
        if (mixed) {
            Candidate.tick(player, root);
        } else {
            root.inventoryTick((ServerLevel) player.level(), player, slot);
        }
    }

    private static void target(Mob mob, ServerPlayer player, boolean allowed) {
        mob.setTarget(null);
        mob.setTarget(player);
        require((mob.getTarget() == player) == allowed, "Unexpected target-event result: " + allowed);
    }

    private static ServerPlayer player(MinecraftServer server) {
        var player = new ServerPlayer(server, server.overworld(), new GameProfile(UUID.randomUUID(), "stupefy-spike"),
                ClientInformation.createDefault());
        new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false));
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(0.5, 80, 0.5);
        player.setYRot(0);
        player.setXRot(0);
        return player;
    }

    private record Outcome(int fe, int durability, int active, int inactive, List<String> sounds) {
    }

    private record Gate(boolean cast, int remainingFe, boolean reacquired) {
    }

    private static final class Sounds implements Consumer<PlayLevelSoundEvent.AtPosition> {
        private final List<String> events = new ArrayList<>();

        @Override
        public void accept(PlayLevelSoundEvent.AtPosition event) {
            var sound = event.getSound();
            if (sound == null) {
                return;
            }
            if (sound.value().equals(SoundEvents.ILLUSIONER_CAST_SPELL)) {
                events.add("cast");
            } else if (sound.value().equals(SoundEvents.CONDUIT_DEACTIVATE)) {
                events.add("active end");
            } else if (sound.value().equals(SoundEvents.ENDER_EYE_DEATH)) {
                events.add("ready");
            }
        }
    }
}
