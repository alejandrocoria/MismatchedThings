package games.alejandrocoria.helmetprobe;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;

public final class ProbeClientNeoForge {
    private ProbeClientNeoForge() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ProbeClient.tick(Minecraft.getInstance()));
    }
}
