package games.alejandrocoria.mismatchedhelmets.client;

import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import games.alejandrocoria.mismatchedhelmets.network.ClientReadyPayload;
import games.alejandrocoria.mismatchedhelmets.network.CompositionRulesPayload;
import games.alejandrocoria.mismatchedhelmets.network.FabricCompositionRulesNetwork;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class MismatchedHelmetsClientFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientConfigurationNetworking.registerGlobalReceiver(ClientReadyPayload.TYPE, (payload, context) -> {
        });
        ClientConfigurationConnectionEvents.COMPLETE.register((listener, client) -> {
            if (!ClientConfigurationNetworking.canSend(ClientReadyPayload.TYPE)) {
                ClientConfigurationNetworking.getSender().disconnect(FabricCompositionRulesNetwork.mismatchReason());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(CompositionRulesPayload.TYPE,
                (payload, context) -> CompositionRuleState.installPreview(payload.rules()));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            CompositionRuleState.resetPreview();
            if (!ClientPlayNetworking.canSend(ClientReadyPayload.TYPE)) {
                sender.disconnect(FabricCompositionRulesNetwork.mismatchReason());
                return;
            }
            sender.sendPacket(ClientReadyPayload.INSTANCE);
        });
    }
}
