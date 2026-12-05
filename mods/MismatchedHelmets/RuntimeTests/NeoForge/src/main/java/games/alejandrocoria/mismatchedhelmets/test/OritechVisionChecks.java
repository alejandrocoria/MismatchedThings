package games.alejandrocoria.mismatchedhelmets.test;

import com.mojang.authlib.GameProfile;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.data.SuspendedHelmetData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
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

final class OritechVisionChecks {
    private static boolean ran;

    private OritechVisionChecks() {
    }

    static void tick(MinecraftServer server) {
        if (!server.isDedicatedServer() || ran) {
            return;
        }
        ran = true;
        try {
            verify(server);
            Files.writeString(Path.of("structure.ok"), "Native Oritech Exo helmet equipment and Night Vision passed\n");
        } catch (ReflectiveOperationException | IOException failure) {
            throw new IllegalStateException("Oritech Night Vision checks failed", failure);
        } finally {
            server.halt(false);
        }
    }

    private static void verify(MinecraftServer server) throws ReflectiveOperationException {
        var scan = LivingEntity.class.getDeclaredMethod("detectEquipmentUpdates");
        scan.setAccessible(true);
        // The equipment scan posts the actual event without ticking the unrelated Oritech zipline attachment.
        var player = subject(server, "ExoVision");
        var exo = new ItemStack(BuiltInRegistries.ITEM.get(Identifier.parse("oritech:exo_helmet")).orElseThrow());
        var iron = new ItemStack(Items.IRON_HELMET);
        var pair = MixedHelmetFactory.createPair(exo, iron);
        var doubleExo = MixedHelmetFactory.createPair(exo, exo).primary();

        head(player, scan, exo, true);
        checkNativeVision(player);
        potion(player);
        head(player, scan, ItemStack.EMPTY, false);

        if (!System.getProperty("helmets.test.oritechVisionFault", "").isEmpty()) {
            head(player, scan, pair.primary(), false);
            head(player, scan, pair.inverse(), false);
            head(player, scan, exo, true);
            head(player, scan, doubleExo, false);
            head(player, scan, exo, true);
            head(player, scan, ItemStack.EMPTY, false);
            return;
        }

        var plain = MixedHelmetFactory.createPair(iron, new ItemStack(Items.GOLDEN_HELMET)).primary();
        var malformed = pair.primary().copy();
        malformed.remove(DataComponents.EQUIPPABLE);
        var suspended = pair.primary().copy();
        suspended.set(HelmetsContent.createSuspendedDataType(),
                SuspendedHelmetData.of(new CompoundTag(), new CompoundTag(), new CompoundTag()));
        head(player, scan, plain, false);
        head(player, scan, malformed, false);
        head(player, scan, suspended, false);
        player.setItemSlot(EquipmentSlot.MAINHAND, pair.primary().copy());
        player.getInventory().setItem(10, pair.inverse().copy());
        scan.invoke(player);
        require(!player.hasEffect(MobEffects.NIGHT_VISION), "Held or stored Exo helmet supplied Night Vision");

        head(player, scan, pair.primary(), true);
        checkNativeVision(player);
        var effect = player.getEffect(MobEffects.NIGHT_VISION);
        head(player, scan, pair.inverse(), true);
        head(player, scan, doubleExo, true);
        head(player, scan, exo, true);
        head(player, scan, pair.primary(), true);
        player.getItemBySlot(EquipmentSlot.HEAD).set(DataComponents.CUSTOM_NAME, Component.literal("Changed Exo"));
        scan.invoke(player);
        require(player.getEffect(MobEffects.NIGHT_VISION) == effect, "An Exo-to-Exo change restarted Night Vision");
        head(player, scan, plain, false);

        potion(player);
        head(player, scan, pair.inverse(), true);
        require(player.getEffect(MobEffects.NIGHT_VISION).getAmplifier() == 1, "Existing stronger potion was replaced on equip");
        head(player, scan, ItemStack.EMPTY, false);

        head(player, scan, doubleExo, true);
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, server.registryAccess());
        player.saveWithoutId(saved);
        var restored = subject(server, "ExoRestored");
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), saved.buildResult()));
        require(ItemStack.matches(doubleExo, restored.getItemBySlot(EquipmentSlot.HEAD)), "Restored helmet lost its Exo sources");
        restored.removeEffect(MobEffects.NIGHT_VISION);
        scan.invoke(restored);
        checkNativeVision(restored);
        head(restored, scan, ItemStack.EMPTY, false);
    }

    private static ServerPlayer subject(MinecraftServer server, String name) {
        return FakePlayerFactory.get(server.overworld(), new GameProfile(UUID.randomUUID(), name));
    }

    private static void head(ServerPlayer player, Method scan, ItemStack stack, boolean vision) throws ReflectiveOperationException {
        player.setItemSlot(EquipmentSlot.HEAD, stack.copy());
        scan.invoke(player);
        require(player.hasEffect(MobEffects.NIGHT_VISION) == vision, "Unexpected Night Vision for " + stack);
    }

    private static void checkNativeVision(ServerPlayer player) {
        var vision = player.getEffect(MobEffects.NIGHT_VISION);
        require(vision != null && vision.getAmplifier() == 0 && vision.getDuration() == Integer.MAX_VALUE
                        && !vision.isVisible() && !vision.showIcon(), "Exo did not supply the native hidden effect");
    }

    private static void potion(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 1));
    }
}
