package games.alejandrocoria.helmetlavaprobe;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.Future;

import static games.alejandrocoria.helmetlavaprobe.LavaSpike.SOURCE;
import static games.alejandrocoria.helmetlavaprobe.LavaSpike.require;

public final class LavaClient {
    private static final ChunkPos chunk = ChunkPos.containing(SOURCE);
    private static final StringBuilder evidence = new StringBuilder();
    private static final String[] cases = {"native", "mixed primary", "mixed inverse", "mixed late tracking"};
    private static int ticks;
    private static int selected;
    private static int entityId;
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
    private static LateTracking lateTracking;

    private LavaClient() {
    }

    static void register(IEventBus bus) {
        bus.addListener((FMLClientSetupEvent setup) ->
                NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance())));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> catchUpToItem());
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
                    LavaSpike.pass("client", evidence);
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
        } catch (Throwable failure) {
            LavaSpike.fail("client", failure);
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
        running = true;
        int scenario = selected;
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        job = server.submit(() -> {
            var level = server.overworld();
            var player = server.getPlayerList().getPlayer(uuid);
            player.setGameMode(GameType.SPECTATOR);
            boolean late = scenario == 3;
            if (late) {
                level.setChunkForced(chunk.x(), chunk.z(), true);
                player.teleportTo(512.5, 83, 10.5);
            } else {
                player.teleportTo(6.5, 83, 10.5);
            }
            ItemStack root = scenario == 0 ? LavaSpike.nativeItem("blazegold_helmet") : LavaSpike.hybrid(scenario >= 2, true);
            root.setDamageValue(30);
            var item = LavaSpike.spawn(level, root);
            if (late) {
                // Adding it after the player has moved out of range ensures the connection starts tracking mid-ritual.
                lateTracking = new LateTracking(player, item);
            } else {
                require(level.addFreshEntity(item), "Could not add live repair item");
            }
            entityId = item.getId();
        });
    }

    private static void catchUpToItem() {
        var late = lateTracking;
        if (late == null || !late.player.level().areEntitiesActuallyLoadedAndTicking(chunk)) {
            return;
        }
        var level = late.player.level();
        var item = late.item;
        if (level.getEntity(item.getId()) == null) {
            require(level.addFreshEntity(item), "Could not add live late-tracked repair item");
        } else if (item.getAge() >= 12 && item.getY() > SOURCE.getY() + .55) {
            late.player.teleportTo(6.5, 83, 10.5);
            lateTracking = null;
        }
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
}
