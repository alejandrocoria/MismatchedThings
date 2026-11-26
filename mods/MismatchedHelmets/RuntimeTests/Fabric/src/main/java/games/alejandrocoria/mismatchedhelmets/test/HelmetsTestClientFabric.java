package games.alejandrocoria.mismatchedhelmets.test;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

public final class HelmetsTestClientFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (Boolean.getBoolean("helmets.test.equipped")) {
            if (Boolean.getBoolean("helmets.test.betterend") || Boolean.getBoolean("helmets.test.createfly")) {
                ClientTickEvents.END_CLIENT_TICK.register(client -> EquippedClient.tick(client, HelmetsTestClientFabric::verifyCompatibility));
            } else {
                ClientTickEvents.END_CLIENT_TICK.register(EquippedClient::tick);
            }
        } else if (Boolean.getBoolean("helmets.test.items")) {
            ClientTickEvents.END_CLIENT_TICK.register(ItemClient::tick);
        } else if (Boolean.getBoolean("helmets.test.tooltips")) {
            ClientTickEvents.END_CLIENT_TICK.register(TooltipClient::tick);
        } else if (ViewerClientChecks.enabled()) {
            ClientTickEvents.END_CLIENT_TICK.register(ViewerClientChecks::tick);
        } else {
            ClientTickEvents.END_CLIENT_TICK.register(WorkbenchConnectionClient::tick);
        }
    }

    private static void verifyCompatibility(Minecraft client) {
        if (Boolean.getBoolean("helmets.test.betterend")) {
            BetterEndRenderChecks.verify(client);
        }
        if (Boolean.getBoolean("helmets.test.createfly")) {
            CreateFlyCardboardClientChecks.verify(client);
            CreateFlyDivingClientChecks.verify(client);
            CreateFlyTooltipChecks.verify(client);
        }
    }
}
