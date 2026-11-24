package games.alejandrocoria.helmetprobe;

import games.alejandrocoria.helmetprobe.client.HeadChecks;
import games.alejandrocoria.helmetprobe.client.HeadGeometry;
import games.alejandrocoria.helmetprobe.client.HeadRenderer;
import games.alejandrocoria.helmetprobe.client.ProbeScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.lwjgl.glfw.GLFW;

import static games.alejandrocoria.helmetprobe.Reports.require;

public final class ProbeClient {
    private static int ticks;
    private static int stage;
    private static ProbeScene scene;
    private static volatile boolean captured;
    private static volatile boolean reloaded;
    private static volatile Throwable asynchronousFailure;
    private static long generation;

    private ProbeClient() {}

    public static void tick(Minecraft client) {
        if (stage == 5) { return; }
        try {
            require(++ticks < 2400, "Helmet client timed out at stage " + stage);
            require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE,
                    "Automated probe window became visible");
            if (asynchronousFailure != null) { throw new AssertionError("Asynchronous probe failed", asynchronousFailure); }
            if (stage == 0 && client.level != null && client.player != null && client.screen == null && client.getOverlay() == null) {
                scene = new ProbeScene();
                client.setScreen(scene);
                stage = 1;
            } else if (stage == 1 && scene.frames >= 8 && HeadRenderer.nativeRenderer != null) {
                HeadChecks.run(client);
                require(HeadRenderer.splits > 0, "Native entity rendering did not reach the candidate");
                generation = HeadGeometry.generation();
                Screenshot.takeScreenshot(client.getMainRenderTarget(), image -> {
                    try {
                        image.writeToFile(Reports.directory().resolve("heads.png"));
                        captured = true;
                    } catch (Throwable failure) {
                        asynchronousFailure = failure;
                    } finally {
                        image.close();
                    }
                });
                stage = 2;
            } else if (stage == 2 && captured) {
                scene.frames = 0;
                client.reloadResourcePacks().whenComplete((ignored, failure) -> {
                    asynchronousFailure = failure;
                    reloaded = true;
                });
                stage = 3;
            } else if (stage == 3 && reloaded && client.getOverlay() == null && scene.frames >= 8) {
                require(HeadGeometry.generation() > generation, "Native reload did not invalidate geometry");
                HeadChecks.run(client);
                Reports.finish("client", "window.hiddenFromCreation=true\nhead.nativeModelsAndPoses=true\n"
                        + "head.areaUvAndSourcePreservation=true\nhead.transformedChildAnimation=true\n"
                        + "head.nativeDyeTrimFoil=true\nfallback.ownerAndNeutral=true\n"
                        + "routing.noCustomHeadDuplication=true\nreload.nativeCacheInvalidation=true\n"
                        + "item.nativeGuiAndHandClipping=true\nitem.atomicSpecialModelFallback=true\n", null);
                stage = 5;
                client.stop();
            }
        } catch (Throwable failure) {
            Reports.finish("client", "", failure);
            stage = 5;
            client.stop();
        }
    }
}
