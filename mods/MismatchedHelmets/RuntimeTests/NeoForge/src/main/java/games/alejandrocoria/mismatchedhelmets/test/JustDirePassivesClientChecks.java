package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.setup.JDTRegistration;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static games.alejandrocoria.mismatchedhelmets.test.JustDirePassivesChecks.installed;
import static games.alejandrocoria.mismatchedhelmets.test.JustDirePassivesChecks.setCharge;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class JustDirePassivesClientChecks {
    private static int ticks;
    private static int stage;
    private static boolean finished;
    private static CompletableFuture<Void> pending;

    private JustDirePassivesClientChecks() {
    }

    static void tick(Minecraft client) {
        if (finished) {
            return;
        }
        try {
            require(++ticks < 1800, "Timed out in the JDT lightmap check at stage " + stage);
            require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE
                    && client.options.getSoundSourceVolume(SoundSource.MASTER) == 0, "The JDT lightmap client is visible or audible");
            var player = client.player;
            if (player == null || client.getOverlay() != null || client.screen != null) {
                return;
            }
            if (pending != null) {
                if (!pending.isDone()) {
                    return;
                }
                pending.join();
                pending = null;
            }
            var head = player.getItemBySlot(EquipmentSlot.HEAD);
            switch (stage) {
                case 0 -> server(client, owner -> {
                    owner.getInventory().clearContent();
                    owner.removeEffect(MobEffects.NIGHT_VISION);
                    var helmet = installed("eclipsealloy", Ability.NIGHTVISION);
                    setCharge(helmet, 25);
                    owner.setItemSlot(EquipmentSlot.HEAD, helmet);
                });
                case 1 -> {
                    if (!head.is(installed("eclipsealloy", Ability.NIGHTVISION).getItem()) || charge(head) != 25) { return; }
                    intensity(client, 1.0F, false);
                    server(client, owner -> owner.setItemSlot(EquipmentSlot.HEAD, mixed(24, false)));
                }
                case 2 -> {
                    if (!MixedHelmetStructure.isMixedItem(head) || charge(head) != 24) { return; }
                    intensity(client, 0.0F, false);
                    server(client, owner -> JustDireSettingsChecks.charge(owner, JustDireSettingsChecks.HEAD, 1));
                }
                case 3 -> {
                    if (charge(head) != 25) { return; }
                    intensity(client, 1.0F, false);
                    server(client, owner -> ToggleableTool.setSetting(owner.getItemBySlot(EquipmentSlot.HEAD), "nightvision", false));
                }
                case 4 -> {
                    if (ToggleableTool.getSetting(head, "nightvision")) { return; }
                    require(charge(head) == 25, "Night Vision spent FE after enabling");
                    intensity(client, 0.0F, false);
                    server(client, owner -> owner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 120, 0)));
                }
                case 5 -> {
                    if (!player.hasEffect(MobEffects.NIGHT_VISION)) { return; }
                    intensity(client, GameRenderer.getNightVisionScale(player, 0), true);
                    server(client, owner -> {
                        owner.removeEffect(MobEffects.NIGHT_VISION);
                        owner.setItemSlot(EquipmentSlot.LEGS, phaseLeggings(owner));
                    });
                }
                case 6 -> {
                    if (player.hasEffect(MobEffects.NIGHT_VISION) || player.getAttributeValue(JDTRegistration.PHASE) == 0) { return; }
                    intensity(client, 1.0F, false);
                    server(client, owner -> {
                        owner.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
                        owner.setItemSlot(EquipmentSlot.HEAD, mixed(25, true));
                    });
                }
                case 7 -> {
                    if (player.getAttributeValue(JDTRegistration.PHASE) != 0 || !head.has(HelmetsContent.mixedHelmetDataType())
                            || !head.get(HelmetsContent.mixedHelmetDataType()).left().source().is(Items.IRON_HELMET)) { return; }
                    intensity(client, 1.0F, false);
                    server(client, owner -> {
                        owner.setItemSlot(EquipmentSlot.MAINHAND, owner.getItemBySlot(EquipmentSlot.HEAD));
                        owner.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    });
                }
                case 8 -> {
                    if (!head.is(Items.IRON_HELMET)) { return; }
                    intensity(client, 0.0F, false);
                    server(client, owner -> {
                        var neptunium = BuiltInRegistries.ITEM.get(Identifier.parse("aquaculture:neptunium_helmet")).orElseThrow().value();
                        owner.setItemSlot(EquipmentSlot.HEAD, MixedHelmetFactory.createPair(new ItemStack(neptunium), new ItemStack(Items.IRON_HELMET)).primary());
                        owner.teleportTo(2.5, 80, 2.5);
                    });
                }
                case 9 -> {
                    if (!player.hasEffect(MobEffects.NIGHT_VISION)) { return; }
                    intensity(client, GameRenderer.getNightVisionScale(player, 0), true);
                    Files.writeString(Path.of("passives.ok"), "Native and mixed Night Vision, live FE, Phase, potions and Aquaculture passed\n");
                    finished = true;
                    client.stop();
                }
                default -> throw new IllegalStateException("Unexpected JDT lightmap stage " + stage);
            }
        } catch (Exception | AssertionError failure) {
            HelmetsContent.LOG.error("JDT lightmap client failed at stage {}", stage, failure);
            finished = true;
            client.stop();
        }
    }

    private static ItemStack mixed(int charge, boolean inverse) {
        var pair = MixedHelmetFactory.createPair(installed("eclipsealloy", Ability.NIGHTVISION), new ItemStack(Items.IRON_HELMET));
        var root = inverse ? pair.inverse() : pair.primary();
        setCharge(root, charge);
        return root;
    }

    private static int charge(ItemStack stack) {
        return stack.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0);
    }

    private static void intensity(Minecraft client, float expected, boolean potion) {
        var state = new LightmapRenderState();
        var extractor = new LightmapRenderStateExtractor(client.gameRenderer, client);
        extractor.tick();
        extractor.extract(state, 0);
        require(state.needsUpdate && Math.abs(state.nightVisionEffectIntensity - expected) < 0.0001F
                && client.player.hasEffect(MobEffects.NIGHT_VISION) == potion,
                "Lightmap intensity was " + state.nightVisionEffectIntensity + ", expected " + expected);
    }

    private static ItemStack phaseLeggings(ServerPlayer player) {
        var source = JustDireSettingsChecks.nativeStack("eclipsealloy_leggings");
        source.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.PHASE), true);
        var menu = new WorkbenchMenu(80, player.getInventory());
        menu.getSlot(0).set(source);
        menu.getSlot(1).set(new ItemStack(Items.DIAMOND_LEGGINGS));
        var root = menu.getSlot(2).getItem().copy();
        require(!root.isEmpty(), "Phase fixture did not use actual mixed Leggings");
        setCharge(root, 50);
        return root;
    }

    private static void server(Minecraft client, Consumer<ServerPlayer> action) {
        var server = client.getSingleplayerServer();
        pending = server.submit(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
        stage++;
    }
}
