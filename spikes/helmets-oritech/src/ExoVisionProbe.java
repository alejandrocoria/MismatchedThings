package games.alejandrocoria.mismatchedhelmets.test;

import com.mojang.authlib.GameProfile;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class ExoVisionProbe {
    private static final Identifier EXO = Identifier.parse("oritech:exo_helmet");
    private static Mode mode = Mode.STOCK;

    private enum Mode { STOCK, NATIVE_CALLBACKS, CONTINUITY }

    private ExoVisionProbe() {
    }

    public static boolean isExo(ItemStack stack) {
        return EXO.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public static ItemStack nativeHelmet() {
        return new ItemStack(BuiltInRegistries.ITEM.get(EXO).orElseThrow());
    }

    public static Item receiver(EquipmentSlot slot, ItemStack stack, Item original) {
        if (mode != Mode.STOCK && slot == EquipmentSlot.HEAD && mixedExo(stack)) {
            return BuiltInRegistries.ITEM.getValue(EXO);
        }
        return original;
    }

    public static boolean preserveVision(EquipmentSlot slot, ItemStack from, ItemStack to) {
        if (mode != Mode.CONTINUITY || slot != EquipmentSlot.HEAD) {
            return false;
        }
        boolean oldMixed = mixedExo(from);
        boolean newMixed = mixedExo(to);
        return oldMixed && (newMixed || isExo(to)) || newMixed && isExo(from);
    }

    private static boolean mixedExo(ItemStack stack) {
        return MixedHelmetStructure.validData(stack)
                .map(data -> isExo(data.left().source()) || isExo(data.right().source())).orElse(false);
    }

    static void run(MinecraftServer server) {
        try {
            verify(server);
            Files.writeString(Path.of("structure.ok"), "Oritech Exo Helmet equipment transition probe passed\n");
        } catch (ReflectiveOperationException | IOException failure) {
            throw new IllegalStateException("Oritech gameplay probe failed", failure);
        } finally {
            server.halt(false);
        }
    }

    private static void verify(MinecraftServer server) throws ReflectiveOperationException, IOException {
        var scan = LivingEntity.class.getDeclaredMethod("detectEquipmentUpdates");
        scan.setAccessible(true);
        var player = subject(server, "ExoVision");
        var ordinary = new ItemStack(Items.IRON_HELMET);
        var exo = nativeHelmet();
        var pair = MixedHelmetFactory.createPair(exo, ordinary);
        var doubleExo = MixedHelmetFactory.createPair(exo, exo).primary();
        var plain = MixedHelmetFactory.createPair(ordinary, new ItemStack(Items.GOLDEN_HELMET)).primary();

        head(player, scan, exo, true);
        checkNativeVision(player);
        head(player, scan, pair.primary(), false);
        head(player, scan, exo, true);
        head(player, scan, ItemStack.EMPTY, false);
        head(player, scan, pair.inverse(), false);
        head(player, scan, ItemStack.EMPTY, false);

        try {
            mode = Mode.NATIVE_CALLBACKS;
            player.setItemSlot(EquipmentSlot.MAINHAND, pair.primary().copy());
            player.getInventory().setItem(10, pair.inverse().copy());
            scan.invoke(player);
            require(!player.hasEffect(MobEffects.NIGHT_VISION), "Held or stored Exo gave Night Vision");
            head(player, scan, pair.primary(), true);
            checkNativeVision(player);
            var previous = player.getEffect(MobEffects.NIGHT_VISION);
            player.getItemBySlot(EquipmentSlot.HEAD).set(DataComponents.CUSTOM_NAME, Component.literal("Changed Exo"));
            scan.invoke(player);
            checkNativeVision(player);
            require(player.getEffect(MobEffects.NIGHT_VISION) != previous, "Raw dispatch did not restart vision on a component change");
            head(player, scan, pair.inverse(), true);
            head(player, scan, doubleExo, true);
            head(player, scan, exo, true);
            head(player, scan, pair.primary(), true);
            head(player, scan, plain, false);

            // Unequip clears even a stronger foreign potion through the actual Oritech callback.
            potion(player);
            head(player, scan, pair.primary(), true);
            require(player.getEffect(MobEffects.NIGHT_VISION).getAmplifier() == 1, "Foreign potion control was replaced early");
            head(player, scan, ItemStack.EMPTY, false);
            potion(player);
            head(player, scan, exo, true);
            head(player, scan, ItemStack.EMPTY, false);

            mode = Mode.CONTINUITY;
            head(player, scan, pair.primary(), true);
            var vision = player.getEffect(MobEffects.NIGHT_VISION);
            player.getItemBySlot(EquipmentSlot.HEAD).set(DataComponents.CUSTOM_NAME, Component.literal("Recomposed Exo"));
            scan.invoke(player);
            require(player.getEffect(MobEffects.NIGHT_VISION) == vision, "An equipped component change restarted Exo vision");
            head(player, scan, pair.inverse(), true);
            head(player, scan, exo, true);
            head(player, scan, pair.primary(), true);
            require(player.getEffect(MobEffects.NIGHT_VISION) == vision, "An Exo-to-Exo swap restarted vision");

            var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, server.registryAccess());
            player.saveWithoutId(saved);
            var restored = subject(server, "ExoRestored");
            restored.load(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), saved.buildResult()));
            require(mixedExo(restored.getItemBySlot(EquipmentSlot.HEAD)), "Restored equipment lost the Exo source");
            restored.removeEffect(MobEffects.NIGHT_VISION);
            scan.invoke(restored);
            checkNativeVision(restored);
            head(restored, scan, ItemStack.EMPTY, false);
        } finally {
            mode = Mode.STOCK;
        }

        Files.writeString(Path.of("exo-vision.ok"), "Native and mixed equip transitions, foreign potion removal, "
                + "same-eligibility continuity, and saved player load with first equipment scan passed\n");
    }

    private static ServerPlayer subject(MinecraftServer server, String name) {
        return FakePlayerFactory.get(server.overworld(), new GameProfile(UUID.randomUUID(), name));
    }

    private static void head(ServerPlayer player, Method scan, ItemStack item, boolean vision) throws ReflectiveOperationException {
        player.setItemSlot(EquipmentSlot.HEAD, item.copy());
        scan.invoke(player);
        require(player.hasEffect(MobEffects.NIGHT_VISION) == vision, "Unexpected Night Vision for " + mode + ": " + item);
    }

    private static void checkNativeVision(ServerPlayer player) {
        var vision = player.getEffect(MobEffects.NIGHT_VISION);
        require(vision != null && vision.getAmplifier() == 0 && vision.getDuration() == Integer.MAX_VALUE
                        && !vision.isVisible() && !vision.showIcon(), "Exo callback did not apply the native hidden effect");
    }

    private static void potion(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 1));
    }
}
