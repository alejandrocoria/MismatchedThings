package games.alejandrocoria.mismatchedhelmets.test;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class StructureTestFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, CompositionChecks.CHARGE_ID, CompositionChecks.CHARGE);
        boolean createFly = Boolean.getBoolean("helmets.test.createfly");
        boolean betterNether = Boolean.getBoolean("helmets.test.betternether");
        if (Boolean.getBoolean("helmets.test.connection")) {
            ServerTickEvents.END_SERVER_TICK.register(WorkbenchConnectionServer::tick);
        } else if (RecoveryChecks.enabled()) {
            ServerTickEvents.END_SERVER_TICK.register(RecoveryChecks::tick);
        } else if (createFly || betterNether) {
            ServerTickEvents.END_SERVER_TICK.register(server -> {
                // Run on the world tick in which Create spends air.
                if (server.isDedicatedServer() && (!createFly || server.overworld().getGameTime() % 20 == 0)) {
                    StructureChecks.tick(server, 0, runningServer -> {
                        if (createFly) {
                            CreateFlyCardboardChecks.verify(runningServer);
                            CreateFlyDivingServerChecks.verify(runningServer);
                        }
                        if (betterNether) {
                            BetterNetherHelmetChecks.verify(runningServer);
                        }
                    });
                }
            });
        } else {
            ServerTickEvents.END_SERVER_TICK.register(server -> StructureChecks.tick(server, 0));
        }
    }
}
