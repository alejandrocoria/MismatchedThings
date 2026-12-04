package games.alejandrocoria.mismatchedhelmets.test;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.ItemChecks.sprites;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class NeoVitaeHelmetClientChecks {
    private NeoVitaeHelmetClientChecks() {
    }

    static void verify(Minecraft client) {
        try {
            verifyRendering(client);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not inspect Sentient helmet rendering", failure);
        }
    }

    private static void verifyRendering(Minecraft client) throws ReflectiveOperationException {
        var nativeHead = NeoVitaeHelmetChecks.item("sentient_helmet");
        var registries = client.level.registryAccess();
        nativeHead.set(DataComponents.TRIM, new ArmorTrim(
                registries.lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.GOLD),
                registries.lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.SENTRY)));
        var iron = new ItemStack(Items.IRON_HELMET);
        var renderer = EquippedChecks.equipmentRenderer(client);
        var model = new HumanoidModel<HumanoidRenderState>(client.getEntityModels().bakeLayer(ModelLayers.PLAYER_ARMOR.head()));
        var sentientPasses = EquippedChecks.nativeDraws(renderer, model, nativeHead).nodes;
        require(sentientPasses.stream().anyMatch(pass -> pass.sprite() != null), "Native Sentient helmet has no trim pass");
        var ironMaterial = EquippedChecks.nativeDraws(renderer, model, iron).nodes.getFirst().type();

        for (var root : List.of(EquippedScene.mix(nativeHead, iron), EquippedScene.mix(iron, nativeHead))) {
            var passes = EquippedChecks.render(renderer, model, model, new HumanoidRenderState(), new PoseStack(), root).nodes;
            require(passes.stream().anyMatch(pass -> pass.type() == ironMaterial && !pass.vertices().isEmpty()),
                    "Mixed rendering lost the iron half next to Sentient");
            for (var nativePass : sentientPasses) {
                require(passes.stream().anyMatch(pass -> pass.type() == nativePass.type()
                                && pass.sprite() == nativePass.sprite() && !pass.vertices().isEmpty()),
                        "Mixed rendering lost a Sentient equipment layer or trim");
            }
            for (var context : List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) {
                var sentientSprites = sprites(nativeHead, context);
                var ironSprites = sprites(iron, context);
                var mixedSprites = sprites(root, context);
                require(!sentientSprites.isEmpty() && !ironSprites.isEmpty()
                                && mixedSprites.containsAll(sentientSprites) && mixedSprites.containsAll(ironSprites),
                        "Mixed helmet lost an item source in " + context);
            }
        }
    }
}
