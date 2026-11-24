package games.alejandrocoria.mismatchedhelmets.network;

import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class FabricCompositionRulesNetwork {
    private FabricCompositionRulesNetwork() {
    }

    public static Component mismatchReason() {
        return Component.translatableWithFallback("disconnect.mismatchedhelmets.protocol_mismatch",
                "Mismatched Helmets requires compatible network protocols on the client and server. Use matching Helmets builds.");
    }

    public static void register() {
        PayloadTypeRegistry.clientboundConfiguration().register(ClientReadyPayload.TYPE, ClientReadyPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundConfiguration().register(ClientReadyPayload.TYPE, ClientReadyPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ClientReadyPayload.TYPE, ClientReadyPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(CompositionRulesPayload.TYPE, CompositionRulesPayload.STREAM_CODEC);
        ServerConfigurationNetworking.registerGlobalReceiver(ClientReadyPayload.TYPE, (payload, context) -> {
        });
        ServerConfigurationConnectionEvents.CONFIGURE.register((listener, server) -> {
            if (!ServerConfigurationNetworking.canSend(listener, ClientReadyPayload.TYPE)) {
                listener.disconnect(mismatchReason());
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(ClientReadyPayload.TYPE,
                (payload, context) -> sendRules(context.player()));
    }

    private static void sendRules(ServerPlayer player) {
        ServerPlayNetworking.send(player, new CompositionRulesPayload(CompositionRuleState.server()));
    }
}
