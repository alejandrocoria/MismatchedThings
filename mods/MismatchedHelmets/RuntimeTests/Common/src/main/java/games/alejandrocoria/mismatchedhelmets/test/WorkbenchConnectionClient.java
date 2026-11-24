package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import games.alejandrocoria.mismatchedhelmets.recipe.MixedHelmetWorkbenchRecipe;
import games.alejandrocoria.mismatchedthings.api.WorkbenchResult;
import games.alejandrocoria.mismatchedthings.api.composition.AttributePolicy;
import games.alejandrocoria.mismatchedthings.api.composition.DurabilityPolicy;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import games.alejandrocoria.mismatchedthings.internal.client.WorkbenchScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CyclingSlotBackground;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class WorkbenchConnectionClient {
    private enum Stage { WAIT_WORLD, WAIT_MENU, WAIT_COMMIT, WAIT_INVENTORY, WAIT_RECONNECT, DONE }

    private static final Identifier ARMOR = Identifier.withDefaultNamespace("armor");
    private static Stage stage = Stage.WAIT_WORLD;
    private static int round;
    private static WorkbenchResult expected;

    private WorkbenchConnectionClient() {
    }

    static void tick(Minecraft client) {
        if (!Boolean.getBoolean("helmets.test.connection") || stage == Stage.DONE) {
            return;
        }
        require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE
                        && client.options.getSoundSourceVolume(SoundSource.MASTER) == 0.0F,
                "The automatic workbench client became visible or audible");
        if (client.screen instanceof DisconnectedScreen screen) {
            throw new AssertionError("Workbench connection failed: " + screen.getTitle().getString());
        }
        try {
            switch (stage) {
                case WAIT_WORLD -> {
                    if (client.player != null && client.level != null && client.screen == null
                            && CompositionRuleState.synchronizedPreview() != null) {
                        // Wait out vanilla's receiving-level screen before opening the real menu.
                        Files.writeString(Path.of("..", "menu-" + round + ".ready"), "Client world and rules ready\n");
                        stage = Stage.WAIT_MENU;
                    }
                }
                case WAIT_MENU -> {
                    if (client.screen instanceof WorkbenchScreen screen && screen.getMenu().getSlot(2).hasItem()
                            && screen.getMenu().getSlot(3).hasItem() && CompositionRuleState.synchronizedPreview() != null) {
                        takeOutput(client, screen);
                        stage = Stage.WAIT_COMMIT;
                    }
                }
                case WAIT_COMMIT -> {
                    if (client.player.containerMenu instanceof WorkbenchMenu menu && menu.isCommitted()
                            && !menu.getSlot(0).hasItem() && !menu.getSlot(1).hasItem()) {
                        int retainedSlot = round == 0 ? 3 : 2;
                        require(ItemStack.matches(menu.getSlot(retainedSlot).getItem(), round == 0 ? expected.inverse() : expected.primary()),
                                "The committed inverse changed after pickup");
                        client.player.closeContainer();
                        stage = Stage.WAIT_INVENTORY;
                    }
                }
                case WAIT_INVENTORY -> {
                    if (WorkbenchChecks.has(client.player, expected.primary()) && WorkbenchChecks.has(client.player, expected.inverse())) {
                        client.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
                        require(CompositionRuleState.synchronizedPreview() == null, "Disconnect retained the old rules snapshot");
                        if (round == 0) {
                            stage = Stage.WAIT_RECONNECT;
                        } else {
                            Files.writeString(Path.of("connection.ok"), "Both authoritative previews, pickups and disconnects passed\n");
                            stage = Stage.DONE;
                            client.stop();
                        }
                    }
                }
                case WAIT_RECONNECT -> {
                    if (Files.isRegularFile(Path.of("..", "reconnect.ready"))) {
                        var address = "127.0.0.1:" + System.getProperty("helmets.test.port");
                        round++;
                        stage = Stage.WAIT_WORLD;
                        ConnectScreen.startConnecting(new TitleScreen(), client, ServerAddress.parseString(address),
                                new ServerData("Helmets test", address, ServerData.Type.OTHER), false, null);
                    }
                }
                case DONE -> {
                }
            }
        } catch (ReflectiveOperationException | IOException failure) {
            throw new IllegalStateException("Helmets workbench client checks failed", failure);
        }
    }

    private static void takeOutput(Minecraft client, WorkbenchScreen screen) throws ReflectiveOperationException {
        var rules = CompositionRuleState.synchronizedPreview();
        var armor = round == 0 ? AttributePolicy.MAXIMUM : AttributePolicy.MINIMUM;
        var durability = round == 0 ? DurabilityPolicy.SEPARATE : DurabilityPolicy.AVERAGE;
        require(rules.attributes().policyFor(ARMOR) == armor && rules.components().durability() == durability,
                "Client received stale, partial or local composition rules");
        expected = new MixedHelmetWorkbenchRecipe().assemblePreview(WorkbenchChecks.input(), client.level);
        var menu = screen.getMenu();
        require(ItemStack.matches(menu.getSlot(2).getItem(), expected.primary())
                        && ItemStack.matches(menu.getSlot(3).getItem(), expected.inverse()),
                "Client prediction disagrees with the actual packet-delivered previews");
        verifyHints(screen);
        client.gameMode.handleContainerInput(menu.containerId, round == 0 ? 2 : 3, 0, ContainerInput.QUICK_MOVE, client.player);
    }

    private static void verifyHints(WorkbenchScreen screen) throws ReflectiveOperationException {
        screen.containerTick();
        var icons = CyclingSlotBackground.class.getDeclaredField("icons");
        icons.setAccessible(true);
        for (String name : List.of("leftInputIcon", "rightInputIcon")) {
            var field = WorkbenchScreen.class.getDeclaredField(name);
            field.setAccessible(true);
            require(icons.get(field.get(screen)).equals(List.of(InventoryMenu.EMPTY_ARMOR_SLOT_HELMET)),
                    "The actual workbench screen did not select the helmet hint for both inputs");
        }
    }
}
