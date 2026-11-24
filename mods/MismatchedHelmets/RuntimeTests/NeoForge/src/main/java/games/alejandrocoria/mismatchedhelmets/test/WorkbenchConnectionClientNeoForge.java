package games.alejandrocoria.mismatchedhelmets.test;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

final class WorkbenchConnectionClientNeoForge {
    private WorkbenchConnectionClientNeoForge() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> WorkbenchConnectionClient.tick(Minecraft.getInstance()));
    }
}
