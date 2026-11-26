package games.alejandrocoria.mismatchedhelmets.test;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class StructureTestFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, CompositionChecks.CHARGE_ID, CompositionChecks.CHARGE);
        if (Boolean.getBoolean("helmets.test.connection")) {
            ServerTickEvents.END_SERVER_TICK.register(WorkbenchConnectionServer::tick);
        } else if (RecoveryChecks.enabled()) {
            ServerTickEvents.END_SERVER_TICK.register(RecoveryChecks::tick);
        } else if (Boolean.getBoolean("helmets.test.createfly")) {
            ServerTickEvents.END_SERVER_TICK.register(server -> StructureChecks.tick(server, 0, CreateFlyCardboardChecks::verify));
        } else {
            ServerTickEvents.END_SERVER_TICK.register(server -> StructureChecks.tick(server, 0));
        }
    }
}
