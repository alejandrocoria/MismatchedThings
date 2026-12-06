package games.alejandrocoria.mismatchedhelmets;

import games.alejandrocoria.mismatchedhelmets.client.MismatchedHelmetsClientNeoForge;
import games.alejandrocoria.mismatchedhelmets.compatibility.iceandfire.IceAndFireTideCompatibility;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireArmorWearCompatibility;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHeldToggleCompatibility;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetAction;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetPassives;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetState;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireInputNetwork;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireLavaRepair;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireRefundCompatibility;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireSettings;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireSettingsNetwork;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireStupefy;
import games.alejandrocoria.mismatchedhelmets.compatibility.neovitae.NeoVitaeHellforgedCompatibility;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRulesLifecycle;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.network.ClientReadyPayload;
import games.alejandrocoria.mismatchedhelmets.network.CompositionRulesPayload;
import games.alejandrocoria.mismatchedhelmets.network.CompositionRulesProtocol;
import games.alejandrocoria.mismatchedhelmets.recipe.MixedHelmetRepairRecipe;
import games.alejandrocoria.mismatchedhelmets.recipe.MixedHelmetSmithingBaseRecipe;
import games.alejandrocoria.mismatchedhelmets.recipe.MixedHelmetWorkbenchRecipe;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(HelmetsContent.MOD_ID)
public final class MismatchedHelmetsNeoForge {
    public MismatchedHelmetsNeoForge(IEventBus bus) {
        IceAndFireTideCompatibility.initialize();
        JustDireHelmetState.initialize(bus);
        JustDireRefundCompatibility.initialize(bus);
        JustDireArmorWearCompatibility.initialize();
        JustDireHelmetPassives.initialize(bus);
        JustDireStupefy.initialize(bus);
        JustDireHelmetAction.initialize(bus);
        JustDireLavaRepair.initialize(bus);
        JustDireSettings.initialize(bus);
        JustDireSettingsNetwork.initialize();
        bus.addListener(JustDireSettingsNetwork::register);
        JustDireHeldToggleCompatibility.initialize(bus);
        JustDireInputNetwork.initialize();
        bus.addListener(JustDireInputNetwork::register);

        var components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, HelmetsContent.MOD_ID);
        components.register(HelmetsContent.MIXED_HELMET_DATA_ID.getPath(), HelmetsContent::createDataType);
        components.register(HelmetsContent.SUSPENDED_HELMET_ID.getPath(), HelmetsContent::createSuspendedDataType);
        components.register(HelmetsContent.FORBIDDEN_MODIFIERS_ID.getPath(), HelmetsContent::createForbiddenModifiersType);
        components.register(bus);

        var items = DeferredRegister.createItems(HelmetsContent.MOD_ID);
        items.register(HelmetsContent.MIXED_HELMET_ID.getPath(), () -> HelmetsContent.createItem(NeoForgeMixedHelmetItem::new));
        items.register(bus);
        bus.addListener((RegisterCapabilitiesEvent event) -> NeoVitaeHellforgedCompatibility.register(
                BuiltInRegistries.ITEM.get(HelmetsContent.MIXED_HELMET_ID).orElseThrow().value()));

        var serializers = DeferredRegister.create(Registries.RECIPE_SERIALIZER, HelmetsContent.MOD_ID);
        serializers.register(MixedHelmetWorkbenchRecipe.ID.getPath(), () -> MixedHelmetWorkbenchRecipe.SERIALIZER);
        serializers.register(MixedHelmetRepairRecipe.ID.getPath(),
                () -> new MixedHelmetRepairRecipe(ItemStack::isCombineRepairable).getSerializer());
        serializers.register(MixedHelmetSmithingBaseRecipe.ID.getPath(), () -> MixedHelmetSmithingBaseRecipe.SERIALIZER);
        serializers.register(bus);
        MixedHelmetWorkbenchRecipe.registerContributor();

        bus.addListener(MismatchedHelmetsNeoForge::registerPayloads);
        var configDirectory = FMLPaths.CONFIGDIR.get();
        NeoForge.EVENT_BUS.addListener((ServerStartingEvent event) -> CompositionRulesLifecycle.load(configDirectory));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            JustDireLavaRepair.clearEpisodes();
            CompositionRulesLifecycle.stopped();
        });
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.sendRecipes(MismatchedWorkbench.recipeType()));
        if (FMLEnvironment.getDist().isClient()) {
            bus.addListener(MismatchedHelmetsClientNeoForge::setup);
            bus.addListener(MismatchedHelmetsClientNeoForge::registerDecorators);
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(CompositionRulesProtocol.REVISION);
        registrar.playToServer(ClientReadyPayload.TYPE, ClientReadyPayload.STREAM_CODEC,
                (payload, context) -> PacketDistributor.sendToPlayer((ServerPlayer) context.player(),
                        new CompositionRulesPayload(CompositionRuleState.server())));
        registrar.playToClient(CompositionRulesPayload.TYPE, CompositionRulesPayload.STREAM_CODEC,
                (payload, context) -> CompositionRuleState.installPreview(payload.rules()));
    }
}
