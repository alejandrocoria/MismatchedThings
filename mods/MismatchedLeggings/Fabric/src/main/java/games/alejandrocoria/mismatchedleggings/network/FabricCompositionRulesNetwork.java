package games.alejandrocoria.mismatchedleggings.network;

import games.alejandrocoria.mismatchedleggings.config.CompositionRuleState;
import games.alejandrocoria.mismatchedleggings.content.LeggingsContent;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class FabricCompositionRulesNetwork {
    private FabricCompositionRulesNetwork() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundConfiguration().register(AdmissionPayload.TYPE, AdmissionPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundConfiguration().register(AdmissionPayload.TYPE, AdmissionPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ClientReadyPayload.TYPE, ClientReadyPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(CompositionRulesPayload.TYPE, CompositionRulesPayload.STREAM_CODEC);

        // The registered receiver advertises the protocol to the other endpoint.
        ServerConfigurationNetworking.registerGlobalReceiver(AdmissionPayload.TYPE, (payload, context) -> {
        });
        // Registry sync runs before CONFIGURE and would otherwise report missing item IDs first.
        ServerConfigurationConnectionEvents.BEFORE_CONFIGURE.register((listener, server) -> {
            if (!ServerConfigurationNetworking.canSend(listener, AdmissionPayload.TYPE)) {
                listener.disconnect(mismatchReason());
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(ClientReadyPayload.TYPE, (payload, context) ->
                ServerPlayNetworking.send(context.player(), new CompositionRulesPayload(CompositionRuleState.server())));
    }

    public static Component mismatchReason() {
        return Component.translatableWithFallback("disconnect.mismatchedleggings.protocol_mismatch",
                "Mismatched Leggings requires compatible network protocols on the client and server. Use matching Leggings builds.");
    }

    /** Advertises the Fabric protocol during configuration. The play payloads are shared with NeoForge. */
    public record AdmissionPayload() implements CustomPacketPayload {
        public static final Type<AdmissionPayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(LeggingsContent.MOD_ID, "rules_protocol_v2"));
        public static final StreamCodec<FriendlyByteBuf, AdmissionPayload> STREAM_CODEC =
                StreamCodec.unit(new AdmissionPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
