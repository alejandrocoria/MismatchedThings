package games.alejandrocoria.helmetprobe;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ProbeFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ProbeData.DATA_ID, ProbeData.TYPE);
        Registry.register(BuiltInRegistries.ITEM, ProbeData.ROOT_ID, ProbeData.fixtureItem(ProbeData.ROOT_ID));
        Registry.register(BuiltInRegistries.ITEM, ProbeData.UNTAGGED_ID, ProbeData.fixtureItem(ProbeData.UNTAGGED_ID));
        ServerTickEvents.END_SERVER_TICK.register(ProbeServer::tick);
    }
}
