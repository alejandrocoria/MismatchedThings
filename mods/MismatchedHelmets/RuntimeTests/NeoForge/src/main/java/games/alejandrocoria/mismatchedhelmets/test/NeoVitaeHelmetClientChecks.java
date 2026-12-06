package games.alejandrocoria.mismatchedhelmets.test;

import com.breakinblocks.neovitae.client.helper.HellforgedTooltipHelper;
import com.breakinblocks.neovitae.common.datacomponent.NVDataComponents;
import com.breakinblocks.neovitae.common.item.soul.HellforgedHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.ItemChecks.sprites;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class NeoVitaeHelmetClientChecks {
    private NeoVitaeHelmetClientChecks() {
    }

    static void verify(Minecraft client) {
        try {
            verifyRendering(client);
            verifyHellforged(client);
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

    private static void verifyHellforged(Minecraft client) {
        require(CompositionRuleState.synchronizedPreview() != null, "The client did not receive Helmets composition rules");
        var nativeHead = NeoVitaeHelmetChecks.item("sentient_helmet");
        var forgedHead = nativeHead.copy();
        HellforgedHelper.apply(forgedHead, client.level.registryAccess());
        var iron = new ItemStack(Items.IRON_HELMET);
        var direct = List.of(EquippedScene.mix(nativeHead, iron), EquippedScene.mix(iron, nativeHead));
        var inherited = EquippedScene.mix(forgedHead, nativeHead);
        var legacy = EquippedScene.mix(nativeHead, forgedHead);
        legacy.remove(NVDataComponents.HELLFORGED);
        require(HellforgedHelper.isHellforged(legacy), "The client did not recognize the old inverse");
        for (var root : direct) {
            HellforgedHelper.apply(root, client.level.registryAccess());
            verifyNativeTooltip(client, root);
        }
        verifyNativeTooltip(client, inherited);
        verifyNativeTooltip(client, legacy);

        for (var context : List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                ItemDisplayContext.THIRD_PERSON_LEFT_HAND)) {
            var standard = ItemChecks.tints(nativeHead, context, "sentient_helmet");
            var forged = ItemChecks.tints(forgedHead, context, "sentient_helmet");
            var plainIron = ItemChecks.tints(iron, context, "iron_helmet");
            require(!standard.isEmpty() && !forged.isEmpty() && !standard.equals(forged), "Native helmet tint control failed");
            var both = new HashSet<>(standard);
            both.addAll(forged);
            require(ItemChecks.tints(inherited, context, "sentient_helmet").equals(both)
                            && ItemChecks.tints(legacy, context, "sentient_helmet").equals(both),
                    "The inherited tint changed one of the source appearances in " + context);
            for (var root : direct) {
                var before = root.copy();
                require(ItemChecks.tints(root, context, "sentient_helmet").equals(forged)
                                && ItemChecks.tints(root, context, "iron_helmet").equals(plainIron),
                        "The direct Hellforged tint did not match the eligible native source in " + context);
                require(ItemStack.matches(before, root), "Rendering changed the directly Hellforged helmet");
            }
        }
    }

    private static void verifyNativeTooltip(Minecraft client, ItemStack root) {
        var nativeLines = new ArrayList<Component>();
        HellforgedTooltipHelper.append(root, nativeLines);
        var lines = root.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL);
        require(!nativeLines.isEmpty() && nativeLines.stream().allMatch(expected -> lines.stream().filter(expected::equals).count() == 1),
                "The mixed helmet lost or duplicated Neo Vitae's native Hellforging tooltip");
    }
}
