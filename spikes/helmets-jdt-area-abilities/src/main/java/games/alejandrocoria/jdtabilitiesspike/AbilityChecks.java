package games.alejandrocoria.jdtabilitiesspike;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.AbilityMethods;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords.AbilityCooldown;
import com.mojang.authlib.GameProfile;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static games.alejandrocoria.jdtabilitiesspike.AbilitySpike.require;

final class AbilityChecks {
    private static final Ability DEBUFF = Ability.DEBUFFREMOVER;
    private static final Ability NO_AI = Ability.NOAI;
    private static final AbilityCooldown UNRELATED_CLOCK = new AbilityCooldown("stupefy", 73, false);
    private static final List<Holder<MobEffect>> HARMFUL = List.of(MobEffects.WEAKNESS, MobEffects.SLOWNESS, MobEffects.BLINDNESS);
    private static final List<SoundEvent> SOUNDS = List.of(SoundEvents.WANDERING_TRADER_DRINK_MILK,
            SoundEvents.ENCHANTMENT_TABLE_USE, SoundEvents.SCULK_SHRIEKER_SHRIEK);

    private AbilityChecks() {
    }

    static UUID verify(MinecraftServer server) {
        var player = new ServerPlayer(server, server.overworld(), new GameProfile(UUID.randomUUID(), "jdt-ability-spike"),
                ClientInformation.createDefault());
        new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false));
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(8.5, 80, 8.5);
        var level = player.level();

        require(DEBUFF.getFeCost() == 50_000 && NO_AI.getFeCost() == 100_000, "JDT changed the per-target prices");
        verifyDebuff(player, 0, 50_000, 0);
        verifyDebuff(player, 3, 49_999, 0);
        verifyDebuff(player, 1, 50_000, 1);
        verifyDebuff(player, 3, 125_000, 2);
        verifyDebuff(player, 3, 150_000, 3);
        player.setGameMode(GameType.CREATIVE);
        verifyDebuff(player, 3, 50_000, 3);
        player.setGameMode(GameType.SURVIVAL);
        player.removeAllEffects();

        verifyNoAi(player, List.of(), 100_000, 0);
        var mobs = List.of(spawn(player, EntityType.PIG, 12.5, 12.5), spawn(player, EntityType.COW, 9, 8.5),
                spawn(player, EntityType.PIG, 7, 8), spawn(player, EntityType.WARDEN, 8.5, 7),
                spawn(player, EntityType.PIG, 15.5, 8.5));
        // There is no line-of-sight test. The first pig is also farther than five blocks diagonally.
        var wall = new BlockPos(10, 81, 10);
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        try {
            verifyNoAi(player, mobs, 99_999, 0);
            verifyNoAi(player, mobs, 250_000, 2);
            verifyNoAi(player, mobs, 300_000, 3);
            verifyAlreadyDisabled(player, mobs);
            var saved = mobs.getFirst();
            require(saved.isNoAi(), "No AI fixture must be disabled before saving");
            mobs.stream().filter(mob -> mob != saved).forEach(Mob::discard);
            return saved.getUUID();
        } finally {
            level.removeBlock(wall, false);
        }
    }

    static boolean verifyReopened(MinecraftServer server, UUID id) {
        var level = server.overworld();
        var entity = level.getEntity(id);
        if (entity == null) {
            return false;
        }
        require(entity instanceof Mob mob && mob.isAlive() && mob.isNoAi(), "World reload lost the original mob's No AI state");
        entity.discard();
        level.setChunkForced(0, 0, false);
        return true;
    }

    private static void verifyDebuff(ServerPlayer player, int harmful, int charge, int removedCount) {
        for (var fixture : helmets(DEBUFF)) {
            player.removeAllEffects();
            HARMFUL.subList(0, harmful).forEach(effect -> player.addEffect(new MobEffectInstance(effect, 600)));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 600));
            player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600));
            var expected = player.getActiveEffectsMap().keySet().stream()
                    .filter(effect -> effect.value().getCategory() == MobEffectCategory.HARMFUL).limit(removedCount).toList();
            var sounds = cast(player, fixture, DEBUFF, charge);
            require(HARMFUL.subList(0, harmful).stream().filter(effect -> !player.hasEffect(effect)).count() == removedCount
                            && expected.stream().noneMatch(player::hasEffect)
                            && player.hasEffect(MobEffects.SPEED) && player.hasEffect(MobEffects.GLOWING),
                    "Debuff Remover did not remove the affordable harmful effects in native map order");
            int spent = player.isCreative() ? 0 : removedCount * 50_000;
            var expectedSounds = charge < 50_000 ? List.of() : List.of(SoundEvents.WANDERING_TRADER_DRINK_MILK);
            require(sounds.equals(expectedSounds), "Debuff Remover changed its empty-cast or paid sound behavior");
            verifyState(fixture, DEBUFF, charge - spent, charge >= 50_000 ? 400 : -1);
            if (charge >= 50_000) {
                verifyCooldownGate(player, fixture, DEBUFF, 400);
            }
        }
    }

    private static void verifyNoAi(ServerPlayer player, List<Mob> mobs, int charge, int paidCount) {
        for (var fixture : helmets(NO_AI)) {
            mobs.forEach(mob -> mob.setNoAi(false));
            var order = player.level().getEntitiesOfClass(Mob.class, new AABB(player.position(), player.position()).inflate(5),
                    AbilityMethods::isValidNOAIEntity);
            require(order.size() == (mobs.isEmpty() ? 0 : 3), "Unexpected native No AI query fixtures: " + order);
            var affected = order.subList(0, paidCount);
            var sounds = cast(player, fixture, NO_AI, charge);
            require(mobs.stream().allMatch(mob -> mob.isNoAi() == affected.contains(mob)),
                    "No AI differs from the native query order, bounds or deny tag");
            var expectedSounds = charge < 100_000 ? List.of() : List.of(SoundEvents.ENCHANTMENT_TABLE_USE, SoundEvents.SCULK_SHRIEKER_SHRIEK);
            require(sounds.equals(expectedSounds), "No AI changed its empty-cast or paid sounds");
            verifyState(fixture, NO_AI, charge - 100_000 * paidCount, charge >= 100_000 ? 2400 : -1);
            if (charge >= 100_000) {
                verifyCooldownGate(player, fixture, NO_AI, 2400);
            }
        }
    }

    private static void verifyAlreadyDisabled(ServerPlayer player, List<Mob> mobs) {
        for (var fixture : helmets(NO_AI)) {
            require(mobs.subList(0, 3).stream().allMatch(Mob::isNoAi), "Expected disabled mobs for a new cast");
            ToggleableTool.setCustomSetting(fixture.stack, NO_AI.getName(), 1);
            cast(player, fixture, NO_AI, 300_000);
            verifyState(fixture, NO_AI, 0, 2400);
            require(mobs.subList(0, 3).stream().allMatch(Mob::isNoAi), "A later cast toggled off existing No AI");
        }
    }

    private static void verifyCooldownGate(ServerPlayer player, Fixture fixture, Ability ability, int cooldown) {
        int restoredCharge = ability.getFeCost() * 3;
        fixture.stack.set(JustDireDataComponents.FORGE_ENERGY, restoredCharge);
        require(captureSounds(() -> invoke(player, fixture, ability)).isEmpty(), "A waiting cooldown allowed another cast");
        verifyState(fixture, ability, restoredCharge, cooldown);
    }

    private static List<Fixture> helmets(Ability ability) {
        var item = BuiltInRegistries.ITEM.get(Identifier.fromNamespaceAndPath("justdirethings", "eclipsealloy_helmet")).orElseThrow();
        var original = new ItemStack(item);
        original.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(ability), true);
        var mixed = MixedHelmetFactory.createPair(original, new ItemStack(Items.IRON_HELMET));
        return List.of(new Fixture(original, false), new Fixture(mixed.primary(), true), new Fixture(mixed.inverse(), true));
    }

    private static List<SoundEvent> cast(ServerPlayer player, Fixture fixture, Ability ability, int charge) {
        fixture.stack.set(JustDireDataComponents.FORGE_ENERGY, charge);
        fixture.stack.set(JustDireDataComponents.ABILITY_COOLDOWNS, new ArrayList<>(List.of(UNRELATED_CLOCK)));
        player.setItemSlot(EquipmentSlot.HEAD, fixture.stack);
        return captureSounds(() -> invoke(player, fixture, ability));
    }

    private static void invoke(ServerPlayer player, Fixture fixture, Ability ability) {
        if (fixture.mixed) {
            var data = MixedHelmetStructure.validData(fixture.stack).orElseThrow();
            var left = data.left().source().copy();
            var right = data.right().source().copy();
            Candidate.cast(player, fixture.stack, ability);
            var after = MixedHelmetStructure.validData(fixture.stack).orElseThrow();
            require(ItemStack.matches(left, after.left().source()) && ItemStack.matches(right, after.right().source()),
                    "The candidate mutated a source snapshot");
        } else {
            runNative(player, fixture.stack, ability);
        }
    }

    static void runNative(ServerPlayer player, ItemStack stack, Ability ability) {
        boolean result = ability == DEBUFF ? AbilityMethods.debuffRemover(player.level(), player, stack)
                : AbilityMethods.noAI(player.level(), player, stack);
        require(!result, "A JDT action returned success. Check its new dispatch contract");
    }

    private static List<SoundEvent> captureSounds(Runnable action) {
        var sounds = new ArrayList<SoundEvent>();
        Consumer<PlayLevelSoundEvent.AtPosition> listener = event -> {
            var sound = event.getSound();
            if (sound != null && SOUNDS.contains(sound.value())) {
                sounds.add(sound.value());
            }
        };
        NeoForge.EVENT_BUS.addListener(listener);
        try {
            action.run();
            return sounds;
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
        }
    }

    private static void verifyState(Fixture fixture, Ability ability, int charge, int cooldown) {
        var stack = fixture.stack;
        require(Candidate.charge(stack) == charge && stack.getDamageValue() == 0,
                "Incorrect per-target FE settlement for " + ability + " on " + stack.getItem() + ": " + Candidate.charge(stack));
        require(ToggleableTool.getCooldown(stack, ability, false) == cooldown
                        && ToggleableTool.getCooldown(stack, ability, true) < 0
                        && stack.getOrDefault(JustDireDataComponents.ABILITY_COOLDOWNS, List.of()).contains(UNRELATED_CLOCK),
                "Incorrect cooldown or an unrelated clock changed for " + ability + " on " + stack.getItem());
    }

    private static Mob spawn(ServerPlayer player, EntityType<? extends Mob> type, double x, double z) {
        var mob = type.create(player.level(), EntitySpawnReason.COMMAND);
        require(mob != null, "Could not construct No AI fixture");
        mob.setPos(x, 80, z);
        mob.setNoGravity(true);
        mob.setPersistenceRequired();
        require(player.level().addFreshEntity(mob), "Could not add No AI fixture");
        return mob;
    }

    private record Fixture(ItemStack stack, boolean mixed) {
    }
}
