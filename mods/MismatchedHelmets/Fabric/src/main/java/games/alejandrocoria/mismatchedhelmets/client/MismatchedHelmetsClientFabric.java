package games.alejandrocoria.mismatchedhelmets.client;

import games.alejandrocoria.mismatchedhelmets.client.compatibility.betterend.CrystaliteHelmetEquipmentSource;
import games.alejandrocoria.mismatchedhelmets.client.render.MixedHelmetEquipmentRenderer;
import games.alejandrocoria.mismatchedhelmets.compatibility.MismatchedWorkbenchClientRecipes;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import games.alejandrocoria.mismatchedhelmets.network.ClientReadyPayload;
import games.alejandrocoria.mismatchedhelmets.network.CompositionRulesPayload;
import games.alejandrocoria.mismatchedhelmets.network.FabricCompositionRulesNetwork;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;
import net.fabricmc.loader.api.FabricLoader;

public final class MismatchedHelmetsClientFabric implements ClientModInitializer {
    private static boolean recipesSynchronizedSinceVanillaUpdate;

    @Override
    public void onInitializeClient() {
        if (FabricLoader.getInstance().isModLoaded("betterend")) {
            MixedHelmetEquipmentRenderer.installSource(new CrystaliteHelmetEquipmentSource());
        }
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
        ClientRecipeSynchronizedEvent.EVENT.register((client, recipes) -> {
            recipesSynchronizedSinceVanillaUpdate = true;
            MismatchedWorkbenchClientRecipes.install(recipes.getAllOfType(MismatchedWorkbench.recipeType()));
        });
    }

    public static void onVanillaRecipesUpdated() {
        // Fabric sends custom recipes before vanilla's update and omits an empty custom sync.
        if (!recipesSynchronizedSinceVanillaUpdate) {
            MismatchedWorkbenchClientRecipes.reset();
        }
        recipesSynchronizedSinceVanillaUpdate = false;
    }

    public static void onClientDisconnected() {
        recipesSynchronizedSinceVanillaUpdate = false;
        CompositionRuleState.resetPreview();
        MismatchedWorkbenchClientRecipes.reset();
    }
}
