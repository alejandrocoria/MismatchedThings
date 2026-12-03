package games.alejandrocoria.jdtabilitiesspike;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.world.level.ChunkPos;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Mod("helmets_jdt_area_spike")
public final class AbilitySpike {
    private static final ChunkPos FIXTURE_CHUNK = new ChunkPos(0, 0);
    private boolean forced;
    private boolean done;
    private UUID savedMob;

    public AbilitySpike() {
        NeoForge.EVENT_BUS.addListener(this::tick);
    }

    private void tick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (done || !server.isDedicatedServer() || server.getTickCount() < 10) {
            return;
        }
        boolean success = false;
        try {
            switch (System.getProperty("helmets.jdt.area.stage")) {
                case "cast" -> {
                    var level = server.overworld();
                    if (!forced) {
                        level.setChunkForced(FIXTURE_CHUNK.x(), FIXTURE_CHUNK.z(), true);
                        forced = true;
                    }
                    if (!level.areEntitiesActuallyLoadedAndTicking(FIXTURE_CHUNK)) {
                        require(server.getTickCount() < 400, "The ability fixture chunk did not start ticking entities");
                        return;
                    }
                    Files.writeString(Path.of("mob.uuid"), AbilityChecks.verify(server).toString());
                    Files.writeString(Path.of("cast.ok"), "Native and mixed Debuff Remover and No AI agree.\n");
                }
                case "reopened" -> {
                    if (savedMob == null) {
                        savedMob = UUID.fromString(Files.readString(Path.of("mob.uuid")).strip());
                    }
                    if (!AbilityChecks.verifyReopened(server, savedMob)) {
                        require(server.getTickCount() < 400, "The saved No AI mob did not load");
                        return;
                    }
                    Files.writeString(Path.of("reopened.ok"), "The original mob still has No AI after reopening the world.\n");
                }
                default -> throw new IllegalStateException("Unknown ability spike stage");
            }
            success = true;
        } catch (IOException failure) {
            throw new IllegalStateException("Could not record ability spike result", failure);
        } finally {
            if (success || server.getTickCount() >= 400) {
                done = true;
                server.halt(false);
            }
        }
    }

    static void require(boolean condition, String detail) {
        if (!condition) {
            throw new AssertionError(detail);
        }
    }
}
