package games.alejandrocoria.helmetprobe;

import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod("helmet_probe")
public final class ProbeNeoForge {
    public ProbeNeoForge(IEventBus bus) {
        var components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, "helmet_probe");
        components.register(ProbeData.DATA_ID.getPath(), () -> ProbeData.TYPE);
        components.register(bus);
        var items = DeferredRegister.create(Registries.ITEM, "helmet_probe");
        items.register(ProbeData.ROOT_ID.getPath(), () -> ProbeData.fixtureItem(ProbeData.ROOT_ID));
        items.register(ProbeData.UNTAGGED_ID.getPath(), () -> ProbeData.fixtureItem(ProbeData.UNTAGGED_ID));
        items.register(bus);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> ProbeServer.tick(event.getServer()));
        if (FMLEnvironment.getDist().isClient()) { ProbeClientNeoForge.register(); }
    }
}
