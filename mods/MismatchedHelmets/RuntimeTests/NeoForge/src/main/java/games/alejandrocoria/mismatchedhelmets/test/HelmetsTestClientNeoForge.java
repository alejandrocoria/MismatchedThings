package games.alejandrocoria.mismatchedhelmets.test;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class HelmetsTestClientNeoForge {
    private static BackupConfirmScreen confirmed;

    private HelmetsTestClientNeoForge() {
    }

    static void register() {
        if ("client".equals(System.getProperty("helmets.test.jdtLifecycle"))) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> JustDireConnectedClientChecks.tick(Minecraft.getInstance()));
        } else if (Boolean.getBoolean("helmets.test.jdtSettings")) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> JustDireSettingsClientChecks.tick(Minecraft.getInstance()));
        } else if (Boolean.getBoolean("helmets.test.jdtPresentation")) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> JustDirePresentationChecks.tick(Minecraft.getInstance()));
        } else if (Boolean.getBoolean("helmets.test.jdtLava")) {
            JustDireHelmetLavaClientChecks.register();
        } else if (Boolean.getBoolean("helmets.test.jdtPassives")) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
                var client = Minecraft.getInstance();
                if (!confirmExperimentalWorld(client)) {
                    JustDirePassivesClientChecks.tick(client);
                }
            });
        } else if (Boolean.getBoolean("helmets.test.equipped")) {
            boolean allTheModium = Boolean.getBoolean("helmets.test.allthemodium");
            boolean aquaculture = Boolean.getBoolean("helmets.test.aquaculture");
            boolean neoVitae = Boolean.getBoolean("helmets.test.neoVitae");
            boolean undergarden = Boolean.getBoolean("helmets.test.undergarden");
            boolean rootsClassic = Boolean.getBoolean("helmets.test.rootsClassic");
            boolean forbiddenArcanus = Boolean.getBoolean("helmets.test.forbiddenarcanus");
            boolean iceAndFire = Boolean.getBoolean("helmets.test.iceandfire");
            boolean oritech = Boolean.getBoolean("helmets.test.oritech");
            if (allTheModium || aquaculture || neoVitae || undergarden || rootsClassic || forbiddenArcanus || iceAndFire || oritech) {
                NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
                    var client = Minecraft.getInstance();
                    if (!confirmExperimentalWorld(client)) {
                        EquippedClient.tick(client, runningClient -> {
                            if (allTheModium) {
                                AllTheModiumHelmetClientChecks.verify(runningClient);
                            }
                            if (aquaculture) {
                                AquacultureHelmetTooltipChecks.verify(runningClient);
                            }
                            if (neoVitae) {
                                NeoVitaeHelmetClientChecks.verify(runningClient);
                            }
                            if (undergarden) {
                                RogdoriumHelmetClientChecks.verify(runningClient);
                            }
                            if (rootsClassic) {
                                RootsHelmetClientChecks.verify(runningClient);
                            }
                            if (forbiddenArcanus) {
                                ForbiddenArcanusHelmetClientChecks.verify(runningClient);
                            }
                            if (iceAndFire) {
                                IceAndFireHelmetPresentationChecks.verify(runningClient);
                            }
                            if (oritech) {
                                OritechHelmetPresentationChecks.verify(runningClient);
                            }
                        });
                    }
                });
            } else {
                NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> EquippedClient.tick(Minecraft.getInstance()));
            }
        } else if (Boolean.getBoolean("helmets.test.items")) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ItemClient.tick(Minecraft.getInstance()));
        } else if (Boolean.getBoolean("helmets.test.tooltips")) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> TooltipClient.tick(Minecraft.getInstance()));
        } else if (ViewerClientChecks.enabled()) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ViewerClientChecks.tick(Minecraft.getInstance()));
        } else {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> WorkbenchConnectionClient.tick(Minecraft.getInstance()));
        }
    }

    static boolean confirmExperimentalWorld(Minecraft client) {
        if (client.player != null || !(client.screen instanceof BackupConfirmScreen backup)) {
            return false;
        }
        if (confirmed != backup) {
            confirmed = backup;
            require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE,
                    "The equipped test client became visible");
            // Confirm the prompt for this disposable world copy.
            backup.children().stream().filter(child -> child instanceof Button button
                            && button.getMessage().equals(Component.translatable("selectWorld.backupJoinSkipButton")))
                    .map(Button.class::cast).findFirst().orElseThrow().onPress(new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0));
        }
        return true;
    }
}
