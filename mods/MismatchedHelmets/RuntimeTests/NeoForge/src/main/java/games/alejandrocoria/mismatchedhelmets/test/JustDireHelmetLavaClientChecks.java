package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static games.alejandrocoria.mismatchedhelmets.test.JustDireHelmetLavaChecks.SOURCE;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class JustDireHelmetLavaClientChecks {
    private static final ChunkPos chunk = ChunkPos.containing(SOURCE);
    private static final StringBuilder evidence = new StringBuilder();
    private static final String[] cases = {"native", "mixed primary", "mixed inverse", "mixed late tracking"};
    private static int ticks;
    private static int selected;
    private static int startedAt;
    private static volatile int entityId;
    private static int particles;
    private static int samples;
    private static int ascentDrops;
    private static int settlingDrops;
    private static double largestSettlingDrop;
    private static double firstY;
    private static double lastY;
    private static double peak;
    private static Future<?> job;
    private static boolean running;
    private static boolean finished;
    // Used from the integrated server thread only.
    private static PendingDrop pendingDrop;
    private static LateTracking lateTracking;

    private JustDireHelmetLavaClientChecks() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            var client = Minecraft.getInstance();
            if (!HelmetsTestClientNeoForge.confirmExperimentalWorld(client)) {
                tick(client);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> updateDrop());
    }

    public static void observeParticle(Particle particle) {
        if (running) {
            require(particle != null && particle.getClass().getName().endsWith(".ItemFlowParticle"), "Native particle factory not used");
            particles++;
        }
    }

    private static void tick(Minecraft client) {
        if (finished) {
            return;
        }
        try {
            require(++ticks < 2100, "Client timed out at case " + selected);
            require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE
                    && client.options.getSoundSourceVolume(SoundSource.MASTER) == 0, "Client must stay hidden and muted");
            if (client.level == null || client.player == null || client.getOverlay() != null) {
                return;
            }
            if (job != null) {
                if (!job.isDone()) {
                    return;
                }
                job.get();
                job = null;
            }
            if (!running) {
                if (selected == cases.length) {
                    Files.writeString(Path.of("lava.txt"), evidence);
                    Files.writeString(Path.of("lava.ok"), "Lava Repair client checks passed\n");
                    finished = true;
                    client.stop();
                } else {
                    start(client);
                }
                return;
            }
            if (client.level.getEntity(entityId) instanceof ItemEntity item) {
                observe(client, item);
            }
            if (running && ticks - startedAt > 320) {
                throw new AssertionError(timeoutReport(client));
            }
        } catch (Exception | AssertionError failure) {
            HelmetsContent.LOG.error("Lava Repair client check failed at case {}", selected, failure);
            finished = true;
            client.stop();
        }
    }

    private static void start(Minecraft client) {
        firstY = Double.NaN;
        lastY = Double.NaN;
        peak = SOURCE.getY();
        particles = 0;
        samples = 0;
        ascentDrops = 0;
        settlingDrops = 0;
        largestSettlingDrop = 0;
        startedAt = ticks;
        entityId = -1;
        running = true;
        int scenario = selected;
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        job = server.submit(() -> {
            var level = server.overworld();
            var player = server.getPlayerList().getPlayer(uuid);
            player.setGameMode(GameType.SPECTATOR);
            level.setChunkForced(chunk.x(), chunk.z(), true);
            boolean late = scenario == 3;
            positionViewer(player, late);
            ItemStack root = scenario == 0 ? JustDireHelmetLavaChecks.nativeItem("blazegold_helmet") : JustDireHelmetLavaChecks.hybrid(scenario >= 2, true);
            root.setDamageValue(30);
            pendingDrop = new PendingDrop(player, root, late);
        });
    }

    private static void updateDrop() {
        var pending = pendingDrop;
        if (pending != null && pending.player.level().areEntitiesActuallyLoadedAndTicking(chunk)) {
            var level = pending.player.level();
            var item = JustDireHelmetLavaChecks.spawn(level, pending.root);
            require(level.addFreshEntity(item), "Could not add live repair item");
            pendingDrop = null;
            if (pending.late) {
                // Adding it after the player has moved out of range ensures the connection starts tracking mid-ritual.
                lateTracking = new LateTracking(pending.player, item);
            }
            entityId = item.getId();
        }

        var late = lateTracking;
        if (late != null && late.item.getAge() >= 12 && late.item.getY() > SOURCE.getY() + .55) {
            positionViewer(late.player, false);
            lateTracking = null;
        }
    }

    private static void positionViewer(ServerPlayer player, boolean farAway) {
        player.teleportTo(SOURCE.getX() + (farAway ? 512.5 : 1.5), SOURCE.getY() + 3, SOURCE.getZ() + 5.5);
    }

    private static String timeoutReport(Minecraft client) throws Exception {
        var server = client.getSingleplayerServer();
        int id = entityId;
        var serverState = server.submit(() -> {
            var level = server.overworld();
            return level.getBlockState(SOURCE) + ", " + itemState(level.getEntity(id));
        }).get(3, TimeUnit.SECONDS);
        return cases[selected] + " timed out, server " + serverState + ", client "
                + client.level.getBlockState(SOURCE) + ", " + itemState(client.level.getEntity(id))
                + ", firstY=" + firstY + ", peak=" + peak + ", particles=" + particles;
    }

    private static String itemState(Entity entity) {
        if (entity instanceof ItemEntity item) {
            return "age=" + item.getAge() + ", Y=" + item.getY() + ", damage=" + item.getItem().getDamageValue();
        }
        return "untracked";
    }

    private static void observe(Minecraft client, ItemEntity item) {
        double y = item.getY();
        if (Double.isNaN(firstY)) {
            firstY = y;
        }
        peak = Math.max(peak, y);
        var block = client.level.getBlockState(SOURCE);
        if (block.is(Blocks.LAVA) && item.getAge() >= 4) {
            double drop = lastY - y;
            if (peak < SOURCE.getY() + 2.7) {
                samples++;
                if (drop > .02) {
                    ascentDrops++;
                }
            } else if (drop > .02) {
                settlingDrops++;
                largestSettlingDrop = Math.max(largestSettlingDrop, drop);
            }
            lastY = y;
        }
        if (!block.is(Blocks.OBSIDIAN) || item.getItem().isDamaged()) {
            return;
        }
        String name = cases[selected];
        require(peak > SOURCE.getY() + .8 && particles > 0, name + ": no rise or native particles");
        require(selected != 3 || firstY > SOURCE.getY() + .5, "Late tracking started too early at Y=" + firstY);
        require(samples >= 10 && (selected == 0 || ascentDrops == 0),
                name + ": ascent samples=" + samples + ", backward steps=" + ascentDrops + ", firstY=" + firstY + ", peak=" + peak);
        evidence.append(name).append(": particles=").append(particles).append(", samples=").append(samples)
                .append(", ascent drops=").append(ascentDrops).append(", settling drops=").append(settlingDrops)
                .append(", largest settling drop=").append(largestSettlingDrop)
                .append(", firstY=").append(firstY).append(", peak=").append(peak)
                .append(", synchronized repair\n");
        int id = entityId;
        boolean late = selected == 3;
        var expected = item.getItem().copy();
        job = client.getSingleplayerServer().submit(() -> {
            var level = client.getSingleplayerServer().overworld();
            var serverItem = (ItemEntity) level.getEntity(id);
            require(serverItem != null && ItemStack.matches(expected, serverItem.getItem()), name + ": mismatched synchronized stack");
            serverItem.discard();
            if (late) {
                level.setChunkForced(chunk.x(), chunk.z(), false);
            }
        });
        selected++;
        running = false;
    }

    private record LateTracking(ServerPlayer player, ItemEntity item) {
    }

    private record PendingDrop(ServerPlayer player, ItemStack root, boolean late) {
    }
}
