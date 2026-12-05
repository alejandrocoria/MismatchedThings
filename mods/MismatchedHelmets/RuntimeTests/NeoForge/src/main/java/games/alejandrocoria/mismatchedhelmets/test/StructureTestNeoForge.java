package games.alejandrocoria.mismatchedhelmets.test;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod("helmets_structure_test")
public final class StructureTestNeoForge {
    public StructureTestNeoForge(IEventBus bus) {
        var components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, CompositionChecks.CHARGE_ID.getNamespace());
        components.register(CompositionChecks.CHARGE_ID.getPath(), () -> CompositionChecks.CHARGE);
        components.register(bus);
        NeoForge.EVENT_BUS.addListener(StructureTestNeoForge::effectiveAttributes);
        boolean allTheModium = Boolean.getBoolean("helmets.test.allthemodium");
        boolean aquaculture = Boolean.getBoolean("helmets.test.aquaculture");
        boolean neoVitae = Boolean.getBoolean("helmets.test.neoVitae");
        boolean forbiddenArcanus = Boolean.getBoolean("helmets.test.forbiddenarcanus");
        boolean iceAndFire = Boolean.getBoolean("helmets.test.iceandfire");
        boolean justDireThings = Boolean.getBoolean("helmets.test.justdirethings");
        boolean rootsClassic = Boolean.getBoolean("helmets.test.rootsClassic");
        if (Boolean.getBoolean("helmets.test.connection")) {
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> WorkbenchConnectionServer.tick(event.getServer()));
        } else if (System.getProperty("helmets.test.jdtLifecycle") != null && FMLEnvironment.getDist().isDedicatedServer()) {
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> JustDireLifecycleChecks.tick(event.getServer()));
        } else if (RecoveryChecks.enabled()) {
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> RecoveryChecks.tick(event.getServer()));
        } else if (Boolean.getBoolean("helmets.test.oritech")) {
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> OritechVisionChecks.tick(event.getServer()));
        } else if (neoVitae) {
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> NeoVitaeHelmetChecks.tick(event.getServer()));
        } else if (Boolean.getBoolean("helmets.test.undergarden")) {
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> RogdoriumHelmetChecks.tick(event.getServer()));
        } else if (allTheModium || aquaculture || forbiddenArcanus || iceAndFire || justDireThings || rootsClassic) {
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> StructureChecks.tick(event.getServer(), 3, server -> {
                if (allTheModium) {
                    AllTheModiumHelmetChecks.verify(server);
                }
                if (aquaculture) {
                    AquacultureHelmetChecks.verify(server);
                }
                if (forbiddenArcanus) {
                    try {
                        ForbiddenArcanusHelmetChecks.verify(server);
                        ForbiddenModifierHelmetChecks.verify(server);
                    } catch (ReflectiveOperationException failure) {
                        throw new IllegalStateException("Could not inspect native Forbidden Arcanus state", failure);
                    }
                }
                if (iceAndFire) {
                    IceAndFireHelmetDamageChecks.verify(server);
                    IceAndFireHelmetTideChecks.verify(server);
                }
                if (rootsClassic) {
                    RootsTickChecks.verify(server);
                    RootsSetChecks.verify(server);
                }
                if (justDireThings) {
                    JustDireHelmetChecks.verify(server);
                    JustDireSettingsChecks.verify(server);
                    JustDirePassivesChecks.verify(server);
                    JustDireInputChecks.verify(server);
                    JustDireStupefyChecks.verify(server);
                    JustDireDebuffRemoverChecks.verify(server);
                    JustDireNoAiChecks.verify(server);
                    JustDireHelmetWearChecks.verify(server);
                    JustDireHelmetLavaChecks.verify(server);
                    JustDireHelmetRefundChecks.verify(server);
                    JustDireSettingsChecks.verifyLavaSettingsRefusal();
                }
            }));
        } else {
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> StructureChecks.tick(event.getServer(), 3));
        }
        if (FMLEnvironment.getDist().isClient()) {
            HelmetsTestClientNeoForge.register();
        }
    }

    private static void effectiveAttributes(ItemAttributeModifierEvent event) {
        var stack = event.getItemStack();
        if (stack.is(Items.IRON_HELMET) && stack.has(CompositionChecks.CHARGE)) {
            // The adapter's query copy must keep this mutation out of the output.
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("Modified during attribute query"));
            event.addModifier(Attributes.LUCK, new AttributeModifier(CompositionChecks.EFFECTIVE_ID,
                    6, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HEAD);
        }
    }
}
