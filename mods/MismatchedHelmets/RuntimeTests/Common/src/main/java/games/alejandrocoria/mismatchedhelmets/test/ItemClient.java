package games.alejandrocoria.mismatchedhelmets.test;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.concurrent.CompletableFuture;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class ItemClient {
    private enum Stage { WORLD, PANEL, CAPTURE, HANDS, RELOAD, RELOADED_PANEL, DONE }

    private static final EnumSet<ItemDisplayContext> ENTITY_CONTEXTS = EnumSet.of(
            ItemDisplayContext.GROUND, ItemDisplayContext.FIXED,
            ItemDisplayContext.THIRD_PERSON_LEFT_HAND, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
    private static final EnumSet<ItemDisplayContext> HAND_CONTEXTS = EnumSet.of(
            ItemDisplayContext.FIRST_PERSON_LEFT_HAND, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
    private static final EnumSet<ItemDisplayContext> observed = EnumSet.noneOf(ItemDisplayContext.class);
    private static Stage stage = Stage.WORLD;
    private static int ticks;
    private static ItemScene scene;
    private static ItemStack cube;
    private static Object originalModel;
    private static CompletableFuture<Void> reload;
    private static volatile boolean captured;
    private static volatile Exception captureFailure;

    private ItemClient() {
    }

    static void tick(Minecraft client) {
        if (stage == Stage.DONE) {
            return;
        }
        try {
            if (++ticks >= 1_200) {
                throw new AssertionError("Item fixture timed out at " + stage + " with submissions " + observed);
            }
            require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE
                            && client.options.getSoundSourceVolume(SoundSource.MASTER) == 0,
                    "The item test client became visible or audible");
            if (captureFailure != null) {
                throw new AssertionError("Item panel capture failed", captureFailure);
            }
            switch (stage) {
                case WORLD -> {
                    if (client.level != null && client.player != null && client.screen == null && client.getOverlay() == null) {
                        ItemChecks.verify(client);
                        cube = EquippedScene.mix(ItemChecks.model("red"), ItemChecks.model("blue"));
                        originalModel = ItemChecks.resolve(ItemChecks.model("red"), ItemDisplayContext.GUI).getModelIdentity();
                        showPanel(client);
                        stage = Stage.PANEL;
                    }
                }
                case PANEL -> {
                    if (scene.frames() >= 8 && observed.contains(ItemDisplayContext.GUI) && observed.containsAll(ENTITY_CONTEXTS)) {
                        Screenshot.takeScreenshot(client.getMainRenderTarget(), image -> {
                            try (image) {
                                image.writeToFile(Path.of("items.png"));
                                captured = true;
                            } catch (Exception failure) {
                                captureFailure = failure;
                            }
                        });
                        stage = Stage.CAPTURE;
                    }
                }
                case CAPTURE -> {
                    if (captured) {
                        client.setScreen(null);
                        client.options.setCameraType(CameraType.FIRST_PERSON);
                        stage = Stage.HANDS;
                    }
                }
                case HANDS -> {
                    client.player.setItemInHand(InteractionHand.MAIN_HAND, cube);
                    client.player.setItemInHand(InteractionHand.OFF_HAND, cube.copy());
                    if (observed.containsAll(HAND_CONTEXTS)) {
                        reload = client.reloadResourcePacks();
                        stage = Stage.RELOAD;
                    }
                }
                case RELOAD -> {
                    if (reload.isDone() && client.getOverlay() == null) {
                        reload.join();
                        require(!originalModel.equals(ItemChecks.resolve(ItemChecks.model("red"), ItemDisplayContext.GUI).getModelIdentity()),
                                "Resource reload retained the old source model");
                        ItemChecks.verify(client);
                        observed.clear();
                        showPanel(client);
                        stage = Stage.RELOADED_PANEL;
                    }
                }
                case RELOADED_PANEL -> {
                    // Native GUI caching may reuse the already rendered slot. The resolver is checked above.
                    if (scene.frames() >= 8 && observed.containsAll(ENTITY_CONTEXTS)) {
                        Files.writeString(Path.of("items.ok"),
                                "Native item contexts, clipped geometry, fallbacks, source appearance and reload passed\n");
                        stage = Stage.DONE;
                        client.stop();
                    }
                }
                case DONE -> {
                }
            }
        } catch (Exception | AssertionError failure) {
            failure.printStackTrace();
            stage = Stage.DONE;
            client.stop();
        }
    }

    public static void observe(ItemDisplayContext context, ItemStackRenderState state) {
        if (!observed.contains(context) && ItemChecks.isCuboidPair(state)) {
            observed.add(context);
        }
    }

    private static void showPanel(Minecraft client) {
        scene = new ItemScene(client, cube);
        client.setScreen(scene);
    }
}
