package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.client.screens.ToolSettingScreen;
import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.network.data.ToolSettingsGUIPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;

import static games.alejandrocoria.mismatchedhelmets.test.JustDireLifecycleChecks.CHARGE;
import static games.alejandrocoria.mismatchedhelmets.test.JustDireLifecycleChecks.SLOT;
import static games.alejandrocoria.mismatchedhelmets.test.JustDireLifecycleChecks.report;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class JustDireConnectedClientChecks {
    private static Stage stage = Stage.WAIT_ROOT;
    private static int ticks;

    private JustDireConnectedClientChecks() {
    }

    static void tick(Minecraft client) {
        if (stage == Stage.DONE) {
            return;
        }
        require(++ticks < 2400, "Timed out verifying dedicated JDT settings at " + stage);
        require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE
                        && client.options.getSoundSourceVolume(SoundSource.MASTER) == 0.0F,
                "The automatic JDT client became visible or audible");
        require(client.getSingleplayerServer() == null, "The JDT connection test requires a dedicated server");
        if (client.screen instanceof DisconnectedScreen screen) {
            throw new AssertionError("Dedicated JDT connection failed: " + screen.getTitle().getString());
        }
        try {
            switch (stage) {
                case WAIT_ROOT -> {
                    if (client.player != null && client.screen == null
                            && client.player.getInventory().getItem(SLOT).getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0) == CHARGE) {
                        ClientPacketDistributor.sendToServer(ToolSettingsGUIPayload.INSTANCE);
                        stage = Stage.WAIT_SCREEN;
                    }
                }
                case WAIT_SCREEN -> {
                    if (client.screen instanceof ToolSettingScreen screen) {
                        JustDireSettingsClientChecks.select(screen, SLOT);
                        screen.toggleSetting("mindfog");
                        JustDireSettingsClientChecks.capture(screen, Ability.MINDFOG, true);
                        screen.keyPressed(new KeyEvent(GLFW.GLFW_KEY_G, 0, 0));
                        screen.toggleRender("stupefy", 1);
                        screen.toggleRender("noai", 1);
                        bindStoredCast(screen, Ability.DEBUFFREMOVER);
                        bindStoredCast(screen, Ability.NOAI);
                        stage = Stage.WAIT_EDIT;
                    }
                }
                case WAIT_EDIT -> {
                    if (Files.isRegularFile(report("edited.ready")) && client.player != null
                            && JustDireLifecycleChecks.Native.hasSettings(client.player.getInventory().getItem(SLOT))) {
                        client.player.closeContainer();
                        stage = Stage.WAIT_GAMEPLAY;
                    }
                }
                case WAIT_GAMEPLAY -> {
                    if (client.player != null && client.screen == null
                            && client.player.hasEffect(MobEffects.WEAKNESS) && client.player.hasEffect(MobEffects.SPEED)) {
                        NeoForge.EVENT_BUS.post(new InputEvent.Key(new KeyEvent(GLFW.GLFW_KEY_J, 0, 0), GLFW.GLFW_PRESS));
                        stage = Stage.WAIT_CAST;
                    }
                }
                case WAIT_CAST -> {
                    if (Files.isRegularFile(report("cast.ready")) && arrivedWithCast(client)
                            && !client.player.hasEffect(MobEffects.WEAKNESS) && client.player.hasEffect(MobEffects.SPEED)) {
                        client.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
                        stage = Stage.WAIT_RECONNECT;
                    }
                }
                case WAIT_RECONNECT -> {
                    if (Files.isRegularFile(report("reconnect.ready"))) {
                        var address = "127.0.0.1:" + System.getProperty("helmets.test.jdtPort");
                        ConnectScreen.startConnecting(new TitleScreen(), client, ServerAddress.parseString(address),
                                new ServerData("Helmets JDT test", address, ServerData.Type.OTHER), false, null);
                        stage = Stage.WAIT_RESTORED_ROOT;
                    }
                }
                case WAIT_RESTORED_ROOT -> {
                    if (client.screen == null && client.player != null && Files.isRegularFile(report("worn.ready"))
                            && JustDireLifecycleChecks.Native.hasResumed(client.player.getItemBySlot(EquipmentSlot.HEAD))) {
                        client.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
                        Files.writeString(report("client.ok"), "The dedicated client edited the native settings, cast all three abilities and saw their clocks resume\n");
                        stage = Stage.DONE;
                        client.stop();
                    }
                }
                case DONE -> {
                }
            }
        } catch (ReflectiveOperationException | IOException failure) {
            throw new IllegalStateException("Helmets JDT connected client check failed", failure);
        }
    }

    private static void bindStoredCast(ToolSettingScreen screen, Ability ability) throws ReflectiveOperationException {
        JustDireSettingsClientChecks.capture(screen, ability, false);
        screen.keyPressed(new KeyEvent(GLFW.GLFW_KEY_J, 0, 0));
    }

    private static boolean arrivedWithCast(Minecraft client) {
        return client.player != null && JustDireLifecycleChecks.Native.hasCast(client.player.getInventory().getItem(SLOT));
    }

    private enum Stage {
        WAIT_ROOT, WAIT_SCREEN, WAIT_EDIT, WAIT_GAMEPLAY, WAIT_CAST, WAIT_RECONNECT, WAIT_RESTORED_ROOT, DONE
    }
}
