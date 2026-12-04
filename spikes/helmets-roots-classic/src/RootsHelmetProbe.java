package games.alejandrocoria.mismatchedhelmets.test;

import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.mismatchedhelmets.client.render.HeadGeometry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.EquippedChecks.area;
import static games.alejandrocoria.mismatchedhelmets.test.EquippedChecks.close;
import static games.alejandrocoria.mismatchedhelmets.test.ItemChecks.sprites;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class RootsHelmetProbe {
    private RootsHelmetProbe() {
    }

    static void verify(Minecraft client) throws ReflectiveOperationException {
        var renderer = EquippedChecks.equipmentRenderer(client);
        var model = new HumanoidModel<HumanoidRenderState>(client.getEntityModels().bakeLayer(ModelLayers.PLAYER_ARMOR.head()));
        var facing = new HumanoidRenderState();
        var turned = new HumanoidRenderState();
        turned.yRot = -42;
        turned.xRot = 21;

        var hood = item("sylvan_hood");
        var mask = item("wildwood_mask");
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        checkNativeModel(renderer, model, hood, "SylvanArmorModel");
        checkNativeModel(renderer, model, mask, "WildwoodArmorModel");
        for (var sources : List.of(List.of(hood, gold), List.of(gold, hood), List.of(mask, gold), List.of(gold, mask),
                List.of(hood, mask), List.of(mask, hood))) {
            var left = sources.get(0);
            var right = sources.get(1);
            var root = EquippedScene.mix(left, right);
            var front = verifyPair(renderer, model, root, left, right, facing);
            var side = verifyPair(renderer, model, root, left, right, turned);
            require(!front.getFirst().vertices().equals(side.getFirst().vertices()), "Root ignored head rotation");
            require(front.getFirst().vertices().equals(verifyPair(renderer, model, root, left, right, facing).getFirst().vertices()),
                    "Another draw changed the previous Roots head pose");
            verifyItem(client, root, left, right);
        }

        for (var source : List.of(hood, mask)) {
            var trimmed = trimmed(client, source);
            var root = EquippedScene.mix(trimmed, gold);
            root.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            var passes = verifyPair(renderer, model, root, trimmed, gold, turned);
            require(passes.stream().anyMatch(pass -> pass.sprite() != null), "Roots trim pass was lost");
            require(passes.stream().filter(pass -> pass.type() == RenderTypes.armorEntityGlint()).count() == 2,
                    "Root glint did not reach both head halves");
        }
    }

    static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.parse("rootsclassic:" + path)).orElseThrow());
    }

    static ItemStack trimmed(Minecraft client, ItemStack source) {
        var result = source.copy();
        var registries = client.level.registryAccess();
        result.set(DataComponents.TRIM, new ArmorTrim(
                registries.lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.GOLD),
                registries.lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.SENTRY)));
        return result;
    }

    private static void checkNativeModel(EquipmentLayerRenderer renderer, HumanoidModel<HumanoidRenderState> model,
                                         ItemStack helmet, String expectedClass) {
        var nativePass = EquippedChecks.nativeDraws(renderer, model, helmet).nodes.getFirst();
        require(nativePass.model().getClass().getSimpleName().equals(expectedClass), "Wrong native model for " + helmet);
        var state = new HumanoidRenderState();
        var left = halfVertices(nativePass, true, state);
        var right = halfVertices(nativePass, false, state);
        require(!left.isEmpty() && !right.isEmpty(), "Native Roots mesh does not have two drawable halves");
        require(left.stream().allMatch(vertex -> vertex.x() >= -0.00001F)
                        && right.stream().allMatch(vertex -> vertex.x() <= 0.00001F),
                "Rotated Roots children crossed the local head seam");
        close(area(nativePass.vertices()), area(left) + area(right), "Cut lost or duplicated native Roots surfaces");
    }

    private static List<EquippedChecks.Submission<?>> verifyPair(EquipmentLayerRenderer renderer,
                                                                 HumanoidModel<HumanoidRenderState> model,
                                                                 ItemStack root, ItemStack left, ItemStack right,
                                                                 HumanoidRenderState state) {
        var observed = EquippedChecks.render(renderer, model, model, state, new PoseStack(), root).nodes;
        var leftPasses = nativeWithFoil(renderer, model, left, root.hasFoil());
        var rightPasses = nativeWithFoil(renderer, model, right, root.hasFoil());
        require(observed.size() == leftPasses.size() + rightPasses.size(), "Mixed head fell back or lost native passes");
        verifyHalf(observed.subList(0, leftPasses.size()), leftPasses, true, state);
        verifyHalf(observed.subList(leftPasses.size(), observed.size()), rightPasses, false, state);
        return observed;
    }

    private static List<EquippedChecks.Submission<?>> nativeWithFoil(EquipmentLayerRenderer renderer,
                                                                     HumanoidModel<HumanoidRenderState> model,
                                                                     ItemStack source, boolean foil) {
        var nativeStack = source.copy();
        nativeStack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, foil);
        return EquippedChecks.nativeDraws(renderer, model, nativeStack).nodes;
    }

    private static void verifyHalf(List<EquippedChecks.Submission<?>> actual, List<EquippedChecks.Submission<?>> expected,
                                   boolean left, HumanoidRenderState state) {
        for (int index = 0; index < expected.size(); index++) {
            var nativePass = expected.get(index);
            var clipped = actual.get(index);
            require(clipped.type() == nativePass.type() && clipped.sprite() == nativePass.sprite(),
                    "The clipped head lost a native texture or decoration pass");
            var vertices = clipped.vertices();
            require(!vertices.isEmpty() && vertices.equals(halfVertices(nativePass, left, state)),
                    "The mixed draw did not use the clipped native mesh, UVs and live pose");
        }
    }

    @SuppressWarnings("unchecked")
    private static List<EquippedChecks.Vertex> halfVertices(EquippedChecks.Submission<?> nativePass, boolean left,
                                                            HumanoidRenderState state) {
        var model = (HumanoidModel<HumanoidRenderState>) nativePass.model();
        var view = HeadGeometry.splitView(model, left);
        var recorder = new EquippedChecks.Recorder();
        view.setupAnim(state);
        view.renderToBuffer(new PoseStack(), recorder, nativePass.light(), OverlayTexture.NO_OVERLAY);
        return List.copyOf(recorder.vertices);
    }

    private static void verifyItem(Minecraft client, ItemStack root, ItemStack left, ItemStack right) {
        for (var context : List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) {
            var first = sprites(left, context);
            var second = sprites(right, context);
            var mixed = sprites(root, context);
            require(!first.isEmpty() && !second.isEmpty() && mixed.containsAll(first) && mixed.containsAll(second),
                    "Missing native item sprites in " + context);
        }
        var context = Item.TooltipContext.of(client.level);
        var manaLabel = Component.translatable("rootsclassic.attribute.increasedmanaregen").getString();
        long expected = List.of(left, right).stream().filter(source -> source.getTooltipLines(context, client.player, TooltipFlag.NORMAL)
                .stream().anyMatch(line -> line.getString().contains(manaLabel))).count();
        for (var flag : List.of(TooltipFlag.NORMAL, TooltipFlag.ADVANCED)) {
            require(expected > 0 && root.getTooltipLines(context, client.player, flag).stream()
                            .filter(line -> line.getString().contains(manaLabel)).count() == expected,
                    "Mixed tooltip lost or duplicated the native Roots lines");
        }
    }
}
