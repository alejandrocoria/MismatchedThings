package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.AbilityMethods;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords;
import com.mojang.blaze3d.platform.InputConstants;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireRefundCompatibility;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class JustDireLifecycleChecks {
    static final int SLOT = 2;
    static final int CHARGE = 163_750;
    static final int PAID_CHARGE = 8_750;
    private static final BlockPos STORAGE = new BlockPos(0, 65, 0);
    private static final String RUN = System.getProperty("helmets.test.jdtLifecycle");
    private static Stage stage = Stage.START;
    private static ItemStack expected;
    private static Mob target;
    private static CompoundTag witness;
    private static UUID savedMob;
    private static UUID savedLavaDrop;
    private static ItemEntity lavaDrop;
    private static ItemStack repaired;
    private static int lavaStarted;

    private JustDireLifecycleChecks() {
    }

    static Path report(String name) {
        return Path.of("..", name);
    }

    static void tick(MinecraftServer server) {
        try {
            if (!RUN.equals("server")) {
                if (stage == Stage.START && verifyStored(server)) {
                    if (RUN.equals("restored")) {
                        var root = lavaDrop.getItem().copy();
                        lavaDrop.discard();
                        repaired = root.copy();
                        repaired.setDamageValue(0);
                        beginDrop(server, root);
                        stage = Stage.WAIT_FRESH_REPAIR;
                    } else {
                        finish(server, "The world preserved the edited JDT helmet, the No AI mob and the interrupted Lava Repair drop");
                    }
                } else if (stage == Stage.WAIT_FRESH_REPAIR) {
                    require(lavaDrop.isAlive() && server.getTickCount() - lavaStarted < 180, "The fresh drop did not repair after reinstalling JDT");
                    if (!lavaDrop.getItem().isDamaged()) {
                        require(ItemStack.matches(repaired, lavaDrop.getItem()) && lavaSourceIs(server, Blocks.OBSIDIAN),
                                "The restored ritual did not consume its source or changed unrelated root state");
                        lavaDrop.discard();
                        finish(server, "The world restored both helmets and the No AI mob. A fresh drop repaired with the saved Lava preferences");
                    }
                }
                return;
            }

            var players = server.getPlayerList().getPlayers();
            switch (stage) {
                case START -> {
                    require(ModList.get().isLoaded("justdirethings"), "The connected fixture requires JDT");
                    Files.writeString(report("server.ready"), "Ready for the dedicated JDT client\n");
                    stage = Stage.WAIT_PLAYER;
                }
                case WAIT_PLAYER -> {
                    if (!players.isEmpty()) {
                        var player = players.getFirst();
                        var root = Native.helmet();
                        player.getInventory().setItem(SLOT, root);
                        JustDireSettingsChecks.charge(player, SLOT, CHARGE);
                        expected = Native.edited(player.getInventory().getItem(SLOT));
                        player.inventoryMenu.broadcastChanges();
                        stage = Stage.WAIT_EDIT;
                    }
                }
                case WAIT_EDIT -> {
                    require(!players.isEmpty(), "The client disconnected before the server received its edit");
                    var player = players.getFirst();
                    var root = player.getInventory().getItem(SLOT);
                    if (Native.hasSettings(root)) {
                        require(ItemStack.matches(root, expected), "The edit changed charge, source history or another setting");
                        target = JustDireStupefyChecks.spawnTarget(player);
                        target.setNoAi(false);
                        target.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                        require(target.getTarget() == player, "The lifecycle target did not acquire the player before Stupefy");
                        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600));
                        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 600));
                        Files.writeString(report("edited.ready"), "The dedicated server applied the native screen edits\n");
                        stage = Stage.WAIT_CAST;
                    }
                }
                case WAIT_CAST -> {
                    require(!players.isEmpty(), "The client disconnected before the shared cast");
                    var player = players.getFirst();
                    var root = player.getInventory().getItem(SLOT);
                    if (Native.hasCast(root)) {
                        Native.finishCast(expected, target);
                        require(ItemStack.matches(root, expected) && target.getTarget() == null && target.isNoAi()
                                        && !player.hasEffect(MobEffects.WEAKNESS) && player.hasEffect(MobEffects.SPEED),
                                "The shared cast changed the wrong effects, target, charge or cooldowns");
                        var level = server.overworld();
                        level.setBlockAndUpdate(STORAGE, Blocks.BARREL.defaultBlockState());
                        storage(server).setItem(0, root.copy());
                        var chunk = target.chunkPosition();
                        level.setChunkForced(chunk.x(), chunk.z(), true);
                        witness = new CompoundTag();
                        witness.put("helmet", encode(server, root));
                        witness.putString("mob", target.getStringUUID());
                        Files.writeString(report("cast.ready"), "The dedicated server saved the shared cast and the affected mob UUID\n");
                        stage = Stage.WAIT_LOGOUT;
                    }
                }
                case WAIT_LOGOUT -> {
                    if (players.isEmpty()) {
                        Files.writeString(report("reconnect.ready"), "The first connection logged out\n");
                        stage = Stage.WAIT_RECONNECT;
                    }
                }
                case WAIT_RECONNECT -> {
                    if (!players.isEmpty()) {
                        var player = players.getFirst();
                        var root = player.getInventory().getItem(SLOT);
                        require(ItemStack.matches(root, expected) && target.isAlive() && target.isNoAi(),
                                "The paused cast, native settings or mob state changed across reconnect");
                        player.getInventory().setItem(SLOT, ItemStack.EMPTY);
                        player.setItemSlot(EquipmentSlot.HEAD, root);
                        player.inventoryMenu.broadcastChanges();
                        stage = Stage.WAIT_RESUME;
                    }
                }
                case WAIT_RESUME -> {
                    require(!players.isEmpty(), "The client disconnected before the equipped cooldowns resumed");
                    var root = players.getFirst().getItemBySlot(EquipmentSlot.HEAD);
                    if (Native.hasResumed(root)) {
                        require(ItemStack.matches(root, Native.afterWornTick(expected)), "Wearing the saved helmet changed more than its cooldowns");
                        Files.writeString(report("worn.ready"), "All three saved cooldowns resumed when worn\n");
                        stage = Stage.WAIT_FINISH;
                    }
                }
                case WAIT_FINISH -> {
                    if (players.isEmpty()) {
                        var chunk = ChunkPos.containing(JustDireHelmetLavaChecks.SOURCE);
                        server.overworld().setChunkForced(chunk.x(), chunk.z(), true);
                        lavaStarted = server.getTickCount();
                        stage = Stage.WAIT_LAVA_CHUNK;
                    }
                }
                case WAIT_LAVA_CHUNK -> {
                    require(server.getTickCount() - lavaStarted < 120, "The Lava fixture chunk did not start ticking");
                    if (server.overworld().areEntitiesActuallyLoadedAndTicking(ChunkPos.containing(JustDireHelmetLavaChecks.SOURCE))) {
                        beginDrop(server, Native.lavaHelmet());
                        stage = Stage.WAIT_LAVA_ASCENT;
                    }
                }
                case WAIT_LAVA_ASCENT -> {
                    require(lavaDrop.isAlive() && server.getTickCount() - lavaStarted < 60, "The Lava fixture did not begin to rise");
                    if (lavaDrop.getY() >= JustDireHelmetLavaChecks.SOURCE.getY() + 1) {
                        require(lavaDrop.getItem().isDamaged() && lavaSourceIs(server, Blocks.LAVA), "The ritual completed before the save");
                        // Keep the stopped item afloat so falling into lava cannot start a fresh ritual on reopen.
                        lavaDrop.setNoGravity(true);
                        lavaDrop.setDeltaMovement(0, 0, 0);
                        witness.put("lava", encode(server, lavaDrop.getItem()));
                        witness.putString("lavaEntity", lavaDrop.getStringUUID());
                        NbtIo.writeCompressed(witness, report("original.nbt"));
                        finish(server, "The dedicated server verified the worn cooldowns and saved a real drop mid-ritual");
                    }
                }
                case WAIT_FRESH_REPAIR, DONE -> {
                }
            }
        } catch (IOException failure) {
            throw new IllegalStateException("Helmets JDT lifecycle fixture failed", failure);
        }
    }

    private static void beginDrop(MinecraftServer server, ItemStack root) {
        var level = server.overworld();
        lavaDrop = JustDireHelmetLavaChecks.spawn(level, root);
        require(level.addFreshEntity(lavaDrop), "The Lava fixture could not spawn the dropped helmet");
        lavaStarted = server.getTickCount();
    }

    private static boolean lavaSourceIs(MinecraftServer server, Block block) {
        return server.overworld().getBlockState(JustDireHelmetLavaChecks.SOURCE).is(block);
    }

    private static boolean verifyStored(MinecraftServer server) throws IOException {
        if (witness == null) {
            witness = NbtIo.readCompressed(report("original.nbt"), NbtAccounter.unlimitedHeap());
            savedMob = UUID.fromString(witness.getString("mob").orElseThrow());
            savedLavaDrop = UUID.fromString(witness.getString("lavaEntity").orElseThrow());
        }
        var level = server.overworld();
        var entity = level.getEntity(savedMob);
        var drop = level.getEntity(savedLavaDrop);
        if (entity == null || drop == null) {
            require(server.getTickCount() < 400, "The saved No AI mob or Lava drop did not load");
            return false;
        }
        require(entity instanceof Mob mob && mob.isAlive() && mob.isNoAi(), "Reopening changed the original mob's No AI flag");
        require(drop instanceof ItemEntity item && item.isAlive() && item.isNoGravity(), "The interrupted Lava drop changed entity state");
        lavaDrop = (ItemEntity) drop;

        boolean absent = RUN.equals("absent");
        require(ModList.get().isLoaded("justdirethings") != absent, "The expected JDT installation did not match the run");
        var root = storage(server).getItem(0);
        var original = witness.getCompound("helmet").orElseThrow();
        var savedDrop = witness.getCompound("lava").orElseThrow();
        if (absent) {
            verifyParked(root, original);
            verifyParked(lavaDrop.getItem(), savedDrop);
            // Force the suspended stack through the world's save before restoring JDT.
            storage(server).setChanged();
        } else {
            if (lavaStarted == 0) {
                lavaStarted = server.getTickCount();
            }
            require(lavaSourceIs(server, Blocks.LAVA) && lavaDrop.getItem().isDamaged()
                    && lavaDrop.getY() > JustDireHelmetLavaChecks.SOURCE.getY() + 0.5, "A saved episode resumed without a new drop");
            if (server.getTickCount() - lavaStarted < 100) {
                return false;
            }
            var energy = ItemAccess.forStack(root).getCapability(Capabilities.Energy.ITEM);
            require(MixedHelmetStructure.validData(root).isPresent() && Native.hasCast(root)
                            && energy != null && energy.getAmountAsLong() == PAID_CHARGE && energy.getCapacityAsLong() == 500_000
                            && encode(server, root).equals(original),
                    "Reopening the world lost JDT charge, settings or source data");
            require(MixedHelmetStructure.validData(lavaDrop.getItem()).isPresent() && encode(server, lavaDrop.getItem()).equals(savedDrop),
                    "Reopening changed the Lava drop's damage, charge, settings or source histories");
        }
        return true;
    }

    private static void verifyParked(ItemStack root, CompoundTag original) {
        var archive = HelmetsContent.suspendedHelmetData(root).orElseThrow();
        require(MixedHelmetStructure.canEquip(root) && MixedHelmetStructure.validData(root).isEmpty()
                        && ItemAccess.forStack(root).getCapability(Capabilities.Energy.ITEM) == null
                        && !archive.conflicted() && !archive.quarantined(),
                "Removing JDT did not leave an inert, equipable helmet");
        var patch = original.getCompoundOrEmpty("components");
        var parked = archive.original();
        for (String key : patch.keySet()) {
            if (key.startsWith("justdirethings:") || key.equals(HelmetsContent.MIXED_HELMET_DATA_ID.toString())
                    || key.equals("mismatchedhelmets:jdt_refundable_upgrades")) {
                require(patch.get(key).equals(parked.get(key)), "Removing JDT changed archived " + key);
            }
        }
    }

    private static BarrelBlockEntity storage(MinecraftServer server) {
        var level = server.overworld();
        level.getChunkAt(STORAGE);
        return (BarrelBlockEntity) level.getBlockEntity(STORAGE);
    }

    private static CompoundTag encode(MinecraftServer server, ItemStack root) {
        var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        return (CompoundTag) ItemStack.CODEC.encodeStart(ops, root).getOrThrow();
    }

    private static void finish(MinecraftServer server, String result) throws IOException {
        Files.writeString(report(RUN + ".ok"), result + "\n");
        stage = Stage.DONE;
        server.halt(false);
    }

    // Only the phases with JDT installed load native component types.
    static final class Native {
        private static final ToolRecords.AbilityBinding BINDING =
                new ToolRecords.AbilityBinding("mindfog", InputConstants.KEY_G, false, true);
        private static final ToolRecords.AbilityBinding STUPEFY_BINDING =
                new ToolRecords.AbilityBinding("stupefy", InputConstants.KEY_J, false, false);
        private static final ToolRecords.AbilityBinding DEBUFF_BINDING =
                new ToolRecords.AbilityBinding("debuffremover", InputConstants.KEY_J, false, false);
        private static final ToolRecords.AbilityBinding NO_AI_BINDING =
                new ToolRecords.AbilityBinding("noai", InputConstants.KEY_J, false, false);
        private static final List<ToolRecords.AbilityBinding> EDITED_BINDINGS = List.of(STUPEFY_BINDING, BINDING, DEBUFF_BINDING, NO_AI_BINDING);

        private Native() {
        }

        static ItemStack helmet() {
            var donor = JustDireSettingsChecks.helmet();
            JustDireInputChecks.bind(donor, Ability.STUPEFY, STUPEFY_BINDING.key(), false, false);
            var root = MixedHelmetFactory.createPair(donor, new ItemStack(Items.DIAMOND_HELMET)).primary();
            var credits = root.get(JustDireRefundCompatibility.component());
            require(credits != null && credits.names().contains(Ability.STUPEFY.getName()), "The saved helmet has no Stupefy credit");
            return root;
        }

        static ItemStack lavaHelmet() {
            var root = JustDireHelmetLavaChecks.hybrid(true, true);
            JustDireInputChecks.bind(root, Ability.LAVAREPAIR, 4, true, false);
            root.setDamageValue(30);
            return root;
        }

        static ItemStack edited(ItemStack root) {
            var copy = root.copy();
            copy.set(JustDireDataComponents.ABILITY_TOGGLES.get(Ability.MINDFOG), false);
            copy.set(JustDireDataComponents.ABILITY_BINDINGS, EDITED_BINDINGS);
            for (var ability : List.of(Ability.MINDFOG, Ability.DEBUFFREMOVER, Ability.NOAI)) {
                copy.set(JustDireDataComponents.ABILITY_BINDING_MODES.get(ability), 2);
            }
            ToggleableTool.setCustomSetting(copy, "stupefy", 1);
            ToggleableTool.setCustomSetting(copy, "noai", 1);
            require(hasSettings(copy), "The charged in-game fixture could not be built");
            return copy;
        }

        static void finishCast(ItemStack root, Mob target) {
            JustDirePassivesChecks.setCharge(root, PAID_CHARGE);
            root.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(
                    new ToolRecords.AbilityCooldown("stupefy", 100, true),
                    new ToolRecords.AbilityCooldown("debuffremover", 400, false),
                    new ToolRecords.AbilityCooldown("noai", 2400, false)));
            root.set(JustDireDataComponents.STUPEFY_TARGETS, List.of(target.getStringUUID()));
        }

        static boolean hasSettings(ItemStack root) {
            return !JustDireSettingsChecks.enabled(root, Ability.MINDFOG)
                    && root.getOrDefault(JustDireDataComponents.ABILITY_BINDING_MODES.get(Ability.MINDFOG), 0) == 2
                    && root.getOrDefault(JustDireDataComponents.ABILITY_BINDING_MODES.get(Ability.DEBUFFREMOVER), 0) == 2
                    && root.getOrDefault(JustDireDataComponents.ABILITY_BINDING_MODES.get(Ability.NOAI), 0) == 2
                    && root.getOrDefault(JustDireDataComponents.ABILITY_BINDINGS, List.of()).equals(EDITED_BINDINGS)
                    && ToggleableTool.getCustomSetting(root, "stupefy") == 1 && ToggleableTool.getCustomSetting(root, "noai") == 1;
        }

        static boolean hasCast(ItemStack root) {
            return hasSettings(root) && root.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0) == PAID_CHARGE
                    && ToggleableTool.getCooldown(root, Ability.STUPEFY, true) == 100
                    && ToggleableTool.getCooldown(root, Ability.DEBUFFREMOVER, false) == 400
                    && ToggleableTool.getCooldown(root, Ability.NOAI, false) == 2400
                    && AbilityMethods.getStupefyTargets(root).size() == 1;
        }

        static ItemStack afterWornTick(ItemStack before) {
            var copy = before.copy();
            List<ToolRecords.AbilityCooldown> clocks = before.getOrDefault(JustDireDataComponents.ABILITY_COOLDOWNS, List.of());
            copy.set(JustDireDataComponents.ABILITY_COOLDOWNS, clocks.stream()
                    .map(clock -> new ToolRecords.AbilityCooldown(clock.abilityName(), clock.cooldownTicks() - 1, clock.isactive())).toList());
            return copy;
        }

        static boolean hasResumed(ItemStack root) {
            return hasSettings(root) && root.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0) == PAID_CHARGE
                    && runningBelow(root, Ability.STUPEFY, true, 100)
                    && runningBelow(root, Ability.DEBUFFREMOVER, false, 400)
                    && runningBelow(root, Ability.NOAI, false, 2400);
        }

        private static boolean runningBelow(ItemStack root, Ability ability, boolean active, int initial) {
            int remaining = ToggleableTool.getCooldown(root, ability, active);
            return remaining > 0 && remaining < initial;
        }
    }

    private enum Stage {
        START, WAIT_PLAYER, WAIT_EDIT, WAIT_CAST, WAIT_LOGOUT, WAIT_RECONNECT, WAIT_RESUME, WAIT_FINISH,
        WAIT_LAVA_CHUNK, WAIT_LAVA_ASCENT, WAIT_FRESH_REPAIR, DONE
    }
}
