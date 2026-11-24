package games.alejandrocoria.mismatchedhelmets.client;

import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import games.alejandrocoria.mismatchedhelmets.network.ClientReadyPayload;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

public final class MismatchedHelmetsClientNeoForge {
    private MismatchedHelmetsClientNeoForge() {
    }

    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn login) -> {
                CompositionRuleState.resetPreview();
                ClientPacketDistributor.sendToServer(ClientReadyPayload.INSTANCE);
            });
            NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut logout) -> CompositionRuleState.resetPreview());
        });
    }
}
