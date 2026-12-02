package games.alejandrocoria.mismatchedhelmets;

import games.alejandrocoria.mismatchedhelmets.config.CompositionRulesLifecycle;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.network.FabricCompositionRulesNetwork;
import games.alejandrocoria.mismatchedhelmets.recipe.MixedHelmetRepairRecipe;
import games.alejandrocoria.mismatchedhelmets.recipe.MixedHelmetSmithingBaseRecipe;
import games.alejandrocoria.mismatchedhelmets.recipe.MixedHelmetWorkbenchRecipe;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class MismatchedHelmetsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, HelmetsContent.MIXED_HELMET_DATA_ID, HelmetsContent.createDataType());
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, HelmetsContent.SUSPENDED_HELMET_ID, HelmetsContent.createSuspendedDataType());
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, HelmetsContent.FORBIDDEN_MODIFIERS_ID,
                HelmetsContent.createForbiddenModifiersType());
        Registry.register(BuiltInRegistries.ITEM, HelmetsContent.MIXED_HELMET_ID, HelmetsContent.createItem());
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, MixedHelmetWorkbenchRecipe.ID, MixedHelmetWorkbenchRecipe.SERIALIZER);
        var repairSerializer = new MixedHelmetRepairRecipe(stack -> true).getSerializer();
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, MixedHelmetRepairRecipe.ID, repairSerializer);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, MixedHelmetSmithingBaseRecipe.ID, MixedHelmetSmithingBaseRecipe.SERIALIZER);
        MixedHelmetWorkbenchRecipe.registerContributor();
        RecipeSynchronization.synchronizeRecipeSerializer(MixedHelmetWorkbenchRecipe.SERIALIZER);
        RecipeSynchronization.synchronizeRecipeSerializer(MixedHelmetSmithingBaseRecipe.SERIALIZER);

        FabricCompositionRulesNetwork.register();
        var configDirectory = FabricLoader.getInstance().getConfigDir();
        ServerLifecycleEvents.SERVER_STARTING.register(server -> CompositionRulesLifecycle.load(configDirectory));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> CompositionRulesLifecycle.stopped());
    }
}
