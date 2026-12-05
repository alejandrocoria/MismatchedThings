package games.alejandrocoria.mismatchedhelmets.test;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.sounds.SoundSource;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class EquippedClient {
    private enum Stage { WORLD, GALLERY, CAPTURE, RELOAD, DONE }

    private static Stage stage = Stage.WORLD;
    private static CompletableFuture<EquippedScene.SiblingEquipment> siblings;
    private static EquippedScene scene;
    private static ModelPart cachedBeforeReload;
    private static volatile boolean captured;
    private static volatile boolean reloaded;
    private static volatile Throwable asyncFailure;

    private EquippedClient() {
    }

    static void tick(Minecraft client) {
        tick(client, ignored -> { });
    }

    static void tick(Minecraft client, Consumer<Minecraft> verifyLoaderPresentation) {
        if (stage == Stage.DONE) {
            return;
        }
        try {
            require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE
                            && client.options.getSoundSourceVolume(SoundSource.MASTER) == 0,
                    "The equipped test client became visible or audible");
            if (asyncFailure != null) {
                throw new AssertionError("Asynchronous equipped validation failed", asyncFailure);
            }
            switch (stage) {
                case WORLD -> {
                    var server = client.getSingleplayerServer();
                    if (server != null && client.player != null && client.screen == null && client.getOverlay() == null) {
                        if (siblings == null) {
                            siblings = CompletableFuture.supplyAsync(() -> EquippedScene.siblings(server), server);
                        }
                        if (siblings.isDone()) {
                            scene = new EquippedScene(client, siblings.join());
                            client.setScreen(scene);
                            stage = Stage.GALLERY;
                        }
                    }
                }
                case GALLERY -> {
                    if (scene.frames() >= 8) {
                        cachedBeforeReload = EquippedChecks.verify(client);
                        verifyLoaderPresentation.accept(client);
                        Screenshot.takeScreenshot(client.getMainRenderTarget(), image -> {
                            try {
                                image.writeToFile(Path.of("equipped.png"));
                                captured = true;
                            } catch (Exception failure) {
                                asyncFailure = failure;
                            } finally {
                                image.close();
                            }
                        });
                        stage = Stage.CAPTURE;
                    }
                }
                case CAPTURE -> {
                    if (captured) {
                        scene = null;
                        client.reloadResourcePacks().whenComplete((ignored, failure) -> {
                            asyncFailure = failure;
                            reloaded = true;
                        });
                        stage = Stage.RELOAD;
                    }
                }
                case RELOAD -> {
                    if (reloaded && client.getOverlay() == null && scene == null) {
                        // The Oritech captures belong to a resource generation, so extract the gallery again.
                        scene = new EquippedScene(client, siblings.join());
                        client.setScreen(scene);
                    }
                    if (scene != null && scene.frames() >= 8) {
                        require(!EquippedChecks.cached(cachedBeforeReload), "Resource reload retained retired helmet geometry");
                        EquippedChecks.verify(client);
                        verifyLoaderPresentation.accept(client);
                        Files.writeString(Path.of("equipped.ok"),
                                "Packaged head geometry, live poses, native passes, fallback, routing and reload passed\n");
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
}
