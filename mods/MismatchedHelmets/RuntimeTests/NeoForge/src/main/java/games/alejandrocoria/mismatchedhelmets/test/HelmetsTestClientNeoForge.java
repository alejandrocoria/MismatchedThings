package games.alejandrocoria.mismatchedhelmets.test;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

final class HelmetsTestClientNeoForge {
    private HelmetsTestClientNeoForge() {
    }

    static void register() {
        if (Boolean.getBoolean("helmets.test.equipped")) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> EquippedClient.tick(Minecraft.getInstance()));
        } else if (Boolean.getBoolean("helmets.test.items")) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ItemClient.tick(Minecraft.getInstance()));
        } else if (Boolean.getBoolean("helmets.test.tooltips")) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> TooltipClient.tick(Minecraft.getInstance()));
        } else if (ViewerClientChecks.enabled()) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ViewerClientChecks.tick(Minecraft.getInstance()));
        } else {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> WorkbenchConnectionClient.tick(Minecraft.getInstance()));
        }
    }
}
