package games.alejandrocoria.mismatchedhelmets.client;

import games.alejandrocoria.mismatchedhelmets.client.compatibility.forbiddenarcanus.ForbiddenModifierTooltip;
import games.alejandrocoria.mismatchedhelmets.client.compatibility.justdirethings.JustDireEnergyBarDecorator;
import games.alejandrocoria.mismatchedhelmets.client.compatibility.justdirethings.JustDireInputClient;
import games.alejandrocoria.mismatchedhelmets.client.compatibility.justdirethings.JustDireSettingsClient;
import games.alejandrocoria.mismatchedhelmets.client.compatibility.oritech.OritechHelmetEquipmentSource;
import games.alejandrocoria.mismatchedhelmets.client.render.MixedHelmetEquipmentRenderer;
import games.alejandrocoria.mismatchedhelmets.compatibility.MismatchedWorkbenchClientRecipes;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireInputNetwork;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireLavaRepair;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireSettingsNetwork;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.network.ClientReadyPayload;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

public final class MismatchedHelmetsClientNeoForge {
    private MismatchedHelmetsClientNeoForge() {
    }

    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            if (ModList.get().isLoaded("justdirethings")) {
                JustDireSettingsNetwork.clientReplies(JustDireSettingsClient::reply);
                JustDireInputNetwork.clientReplies(JustDireInputClient::reply);
                NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> JustDireSettingsClient.tick());
                NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> JustDireInputClient.tick());
                NeoForge.EVENT_BUS.addListener(JustDireInputClient::key);
                NeoForge.EVENT_BUS.addListener(JustDireInputClient::mouse);
                NeoForge.EVENT_BUS.addListener((LevelEvent.Unload unload) -> {
                    if (unload.getLevel().isClientSide()) {
                        JustDireLavaRepair.clearClientEpisodes();
                    }
                });
            }
            if (ModList.get().isLoaded("forbidden_arcanus")) {
                NeoForge.EVENT_BUS.addListener(ForbiddenModifierTooltip::title);
            }
            if (ModList.get().isLoaded("oritech") && ModList.get().isLoaded("geckolib")) {
                MixedHelmetEquipmentRenderer.installSource(OritechHelmetEquipmentSource.INSTANCE);
            }
            NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn login) -> {
                CompositionRuleState.resetPreview();
                ClientPacketDistributor.sendToServer(ClientReadyPayload.INSTANCE);
            });
            NeoForge.EVENT_BUS.addListener((RecipesReceivedEvent recipes) -> {
                if (recipes.getRecipeTypes().contains(MismatchedWorkbench.recipeType())) {
                    MismatchedWorkbenchClientRecipes.install(recipes.getRecipeMap().byType(MismatchedWorkbench.recipeType()));
                }
            });
            NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut logout) -> {
                JustDireLavaRepair.clearClientEpisodes();
                CompositionRuleState.resetPreview();
                MismatchedWorkbenchClientRecipes.reset();
                JustDireSettingsClient.reset();
                JustDireInputClient.reset();
            });
        });
    }

    public static void registerDecorators(RegisterItemDecorationsEvent event) {
        if (ModList.get().isLoaded("justdirethings")) {
            event.register(BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID), JustDireEnergyBarDecorator.INSTANCE);
        }
    }
}
