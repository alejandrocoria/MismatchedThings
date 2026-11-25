package games.alejandrocoria.mismatchedleggings.client;

import games.alejandrocoria.mismatchedleggings.compatibility.MismatchedWorkbenchClientRecipes;
import games.alejandrocoria.mismatchedleggings.config.CompositionRuleState;
import games.alejandrocoria.mismatchedleggings.network.ClientReadyPayload;
import games.alejandrocoria.mismatchedleggings.network.CompositionRulesPayload;
import games.alejandrocoria.mismatchedleggings.network.FabricCompositionRulesNetwork;
import games.alejandrocoria.mismatchedleggings.network.FabricCompositionRulesNetwork.AdmissionPayload;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;

public final class MismatchedLeggingsClientFabric implements ClientModInitializer {
    private static boolean recipesSynchronizedSinceVanillaUpdate;

    @Override
    public void onInitializeClient() {
        ClientConfigurationNetworking.registerGlobalReceiver(AdmissionPayload.TYPE, (payload, context) -> {
        });
        ClientConfigurationConnectionEvents.START.register((listener, client) -> {
            if (!ClientConfigurationNetworking.canSend(AdmissionPayload.TYPE)) {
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
            sender.sendPacket(new ClientReadyPayload());
        });
        ClientRecipeSynchronizedEvent.EVENT.register((client, recipes) -> {
            recipesSynchronizedSinceVanillaUpdate = true;
            MismatchedWorkbenchClientRecipes.install(recipes.getAllOfType(MismatchedWorkbench.recipeType()));
        });
    }

    public static void onVanillaRecipesUpdated() {
        // Fabric API sends custom recipes before vanilla's update, but omits an entirely empty sync.
        // As in Boots, consume this update's marker so removing the last recipe clears old examples.
        if (!recipesSynchronizedSinceVanillaUpdate) {
            MismatchedWorkbenchClientRecipes.reset();
        }
        recipesSynchronizedSinceVanillaUpdate = false;
    }

    public static void onClientDisconnected() {
        // Run after vanilla drops pending tasks, on the client thread; Netty's event cannot notify JEI safely.
        recipesSynchronizedSinceVanillaUpdate = false;
        CompositionRuleState.resetPreview();
        MismatchedWorkbenchClientRecipes.reset();
    }
}
