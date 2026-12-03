package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.AbilityMethods;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords.AbilityCooldown;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetAction;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireInputNetwork;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetRecomposer;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;

import static games.alejandrocoria.mismatchedhelmets.test.JustDirePassivesChecks.installed;
import static games.alejandrocoria.mismatchedhelmets.test.JustDirePassivesChecks.setCharge;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class JustDireDebuffRemoverChecks {
    private static final Ability DEBUFF = Ability.DEBUFFREMOVER;
    private static final int HEAD = JustDireInputNetwork.headSlot();
    private static final AbilityCooldown OTHER = new AbilityCooldown("stupefy", 73, false);
    private static final List<Holder<MobEffect>> HARMFUL = List.of(MobEffects.WEAKNESS, MobEffects.SLOWNESS, MobEffects.BLINDNESS);
    private static IntUnaryOperator extract;

    private JustDireDebuffRemoverChecks() {
    }

    public static int probeDebit(int amount) {
        return extract == null ? amount : extract.applyAsInt(amount);
    }

    static void verify(MinecraftServer server) {
        var player = RepairFixtures.player(server);
        compare(player, 0, 50_000, 0, 50_000, 0);
        compare(player, 3, 49_999, 0, 49_999, 0);
        compare(player, 1, 50_000, 1, 0, 0);
        compare(player, 3, 125_000, 2, 25_000, 0);
        compare(player, 3, 150_000, 3, 0, 0);
        compare(player, 3, 120_000, 3, 15_000, 3);
        compare(player, 3, 35_000, 0, 35_000, 3);
        player.setGameMode(GameType.CREATIVE);
        compare(player, 3, 50_000, 3, 50_000, 0);
        player.setGameMode(GameType.SURVIVAL);
        callbacks(player);
        clocks(player);
    }

    private static void compare(ServerPlayer player, int harmful, int charge, int removed, int remaining, int unbreaking) {
        var source = installed("eclipsealloy", DEBUFF);
        var pair = MixedHelmetFactory.createPair(source, new ItemStack(Items.IRON_HELMET));
        for (var root : List.of(source, pair.primary(), pair.inverse())) {
            boolean mixed = root != source;
            if (unbreaking > 0) {
                root.enchant(player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING), unbreaking);
            }
            var order = prepare(player, root, harmful, charge);
            var before = MixedHelmetStructure.validData(root).orElse(null);
            var sounds = sounds(() -> {
                if (mixed) {
                    require(JustDireHelmetAction.DEBUFF_REMOVER.activate(player, HEAD, root) == (charge >= 50_000), "Unexpected mixed Debuff Remover admission");
                } else {
                    AbilityMethods.debuffRemover(player.level(), player, root);
                }
            });
            require(order.subList(0, removed).stream().noneMatch(player::hasEffect)
                            && order.subList(removed, harmful).stream().allMatch(player::hasEffect)
                            && player.hasEffect(MobEffects.SPEED) && player.hasEffect(MobEffects.GLOWING), "Debuff Remover differed from native effect order");
            var expectedSounds = charge >= 50_000
                    ? List.of(new Sound(SoundEvents.WANDERING_TRADER_DRINK_MILK, SoundSource.PLAYERS, 1F, 1F)) : List.of();
            require(sounds.equals(expectedSounds), "Debuff Remover differed from native cast feedback");
            require(charge(root) == remaining && root.getDamageValue() == 0, "Unexpected Debuff Remover payment: " + charge(root));
            require(ToggleableTool.getCooldown(root, DEBUFF, false) == (charge >= 50_000 ? 400 : -1)
                            && root.getOrDefault(JustDireDataComponents.ABILITY_COOLDOWNS, List.of()).contains(OTHER), "Debuff Remover changed native clock state");
            if (mixed) {
                var after = MixedHelmetStructure.validData(root).orElseThrow();
                require(ItemStack.matches(before.left().source(), after.left().source()) && ItemStack.matches(before.right().source(), after.right().source()),
                        "Debuff Remover mutated a source snapshot");
                if (charge >= 50_000) {
                    setCharge(root, 150_000);
                    require(!JustDireHelmetAction.DEBUFF_REMOVER.activate(player, HEAD, root) && charge(root) == 150_000, "A waiting cast could pay again");
                }
            }
        }
    }

    private static void callbacks(ServerPlayer player) {
        var root = mixed();
        var order = prepare(player, root, 3, 150_000);
        Consumer<MobEffectEvent.Remove> move = event -> {
            if (event.getEntity() == player && event.getEffect().equals(order.getFirst())) {
                require(charge(root) == 100_000 && ToggleableTool.getCooldown(root, DEBUFF, false) == 400,
                        "The effect callback saw an unpaid attempt or an unpublished clock");
                require(!JustDireHelmetAction.DEBUFF_REMOVER.activate(player, HEAD, root), "A removal listener re-entered the active cast");
                player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                player.getInventory().setItem(6, root);
                event.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(move);
        try {
            require(JustDireHelmetAction.DEBUFF_REMOVER.activate(player, HEAD, root) && charge(root) == 100_000
                            && order.stream().allMatch(player::hasEffect) && player.getInventory().getItem(6) == root,
                    "A canceled removal went unpaid or a moved root paid again");
        } finally {
            NeoForge.EVENT_BUS.unregister(move);
            player.getInventory().setItem(6, ItemStack.EMPTY);
        }

        var interrupted = mixed();
        var retryOrder = prepare(player, interrupted, 3, 150_000);
        int[] calls = {0};
        extract = amount -> ++calls[0] == 2 ? amount - 1 : amount;
        try {
            require(JustDireHelmetAction.DEBUFF_REMOVER.activate(player, HEAD, interrupted) && charge(interrupted) == 100_000
                            && !player.hasEffect(retryOrder.getFirst()) && retryOrder.subList(1, 3).stream().allMatch(player::hasEffect)
                            && calls[0] == 2, "A short debit applied a free effect or allowed a later attempt");
        } finally {
            extract = null;
        }
    }

    private static void clocks(ServerPlayer player) {
        var first = installed("eclipsealloy", DEBUFF);
        var second = first.copy();
        first.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.STUPEFY), true);
        first.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new AbilityCooldown(DEBUFF.getName(), 320, false), OTHER));
        second.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new AbilityCooldown(DEBUFF.getName(), 110, false)));
        var pair = MixedHelmetFactory.createPair(first, second);
        for (var member : List.of(pair.primary(), pair.inverse())) {
            require(ToggleableTool.getCooldown(member, DEBUFF, false) == 320 && ToggleableTool.getCooldown(member, Ability.STUPEFY, false) == 73,
                    "Mixed composition did not merge the longest Debuff Remover wait with Stupefy");
        }
        var root = pair.primary();
        root.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new AbilityCooldown(DEBUFF.getName(), 1, false), OTHER));
        var transformed = MixedHelmetRecomposer.recompose(root, second, first, player.registryAccess());
        require(ToggleableTool.getCooldown(transformed, DEBUFF, false) == 1, "Recomposition restarted the Debuff Remover cooldown");

        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.getInventory().setItem(6, root);
        root.getItem().inventoryTick(root, player.level(), player, null);
        require(ToggleableTool.getCooldown(root, DEBUFF, false) == 1, "Stored time advanced the Debuff Remover cooldown");
        player.getInventory().setItem(6, ItemStack.EMPTY);
        var nativeHelmet = installed("eclipsealloy", DEBUFF);
        nativeHelmet.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new AbilityCooldown(DEBUFF.getName(), 1, false)));
        player.setItemSlot(EquipmentSlot.HEAD, nativeHelmet);
        var nativeReady = sounds(() -> {
            ToggleableTool.tickCooldowns(player.level(), nativeHelmet, player);
            ToggleableTool.tickCooldowns(player.level(), nativeHelmet, player);
        });

        player.setItemSlot(EquipmentSlot.HEAD, root);
        setCharge(root, 0);
        ToggleableTool.setSetting(root, DEBUFF.getName(), false);
        var ready = sounds(() -> {
            root.getItem().inventoryTick(root, player.level(), player, EquipmentSlot.HEAD);
            root.getItem().inventoryTick(root, player.level(), player, EquipmentSlot.HEAD);
        });
        require(nativeReady.equals(List.of(new Sound(SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 1F, 1F))) && ready.equals(nativeReady)
                        && ToggleableTool.getAnyCooldown(root, DEBUFF) == -1 && ToggleableTool.getCooldown(root, Ability.STUPEFY, false) == 71,
                "The worn clock or readiness sound differs from the native helmet");
        require(ToggleableTool.getAnyCooldown(MixedHelmetRecomposer.recompose(root, second, first, player.registryAccess()), DEBUFF) == -1,
                "Recomposition revived an expired cooldown");

        var malformed = List.of(new AbilityCooldown(DEBUFF.getName(), 2, false), new AbilityCooldown(DEBUFF.getName(), 2, true));
        root.set(JustDireDataComponents.ABILITY_COOLDOWNS, malformed);
        setCharge(root, 100_000);
        ToggleableTool.setSetting(root, DEBUFF.getName(), true);
        JustDireHelmetAction.tick(root, player, EquipmentSlot.HEAD);
        require(!JustDireHelmetAction.DEBUFF_REMOVER.activate(player, HEAD, root) && charge(root) == 100_000
                        && malformed.equals(root.get(JustDireDataComponents.ABILITY_COOLDOWNS)), "An invalid live clock changed or cast");
        first.set(JustDireDataComponents.ABILITY_COOLDOWNS, malformed);
        try {
            MixedHelmetFactory.createPair(first, second);
        } catch (IllegalArgumentException expected) {
            require(expected.getMessage().contains("debuffremover"), "Unexpected composition refusal: " + expected);
            return;
        }
        throw new AssertionError("Composition accepted duplicate Debuff Remover clocks");
    }

    private static List<Holder<MobEffect>> prepare(ServerPlayer player, ItemStack root, int harmful, int charge) {
        player.removeAllEffects();
        HARMFUL.subList(0, harmful).forEach(effect -> player.addEffect(new MobEffectInstance(effect, 600)));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 600));
        player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600));
        setCharge(root, charge);
        root.set(JustDireDataComponents.ABILITY_COOLDOWNS, new ArrayList<>(List.of(OTHER)));
        player.setItemSlot(EquipmentSlot.HEAD, root);
        return player.getActiveEffectsMap().keySet().stream().filter(effect -> effect.value().getCategory() == MobEffectCategory.HARMFUL).toList();
    }

    private static ItemStack mixed() {
        return MixedHelmetFactory.createPair(installed("eclipsealloy", DEBUFF), new ItemStack(Items.IRON_HELMET)).primary();
    }

    private static int charge(ItemStack stack) {
        return stack.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0);
    }

    private static List<Sound> sounds(Runnable run) {
        var sounds = new ArrayList<Sound>();
        Consumer<PlayLevelSoundEvent.AtPosition> listener = event -> {
            var sound = event.getSound();
            if (sound != null && (sound.value().equals(SoundEvents.WANDERING_TRADER_DRINK_MILK)
                    || sound.value().equals(SoundEvents.ENDER_EYE_DEATH))) {
                sounds.add(new Sound(sound.value(), event.getSource(), event.getOriginalVolume(), event.getOriginalPitch()));
            }
        };
        NeoForge.EVENT_BUS.addListener(listener);
        try {
            run.run();
            return sounds;
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
        }
    }

    private record Sound(SoundEvent event, SoundSource source, float volume, float pitch) {
    }
}
