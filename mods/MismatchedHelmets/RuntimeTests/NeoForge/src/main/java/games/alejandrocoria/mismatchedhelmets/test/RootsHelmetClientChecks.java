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
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.ItemChecks.sprites;
import static games.alejandrocoria.mismatchedhelmets.test.RootsTickChecks.nativeItem;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class RootsHelmetClientChecks {
    private RootsHelmetClientChecks() {
    }

    static void verify(Minecraft client) {
        try {
            verify(client, EquippedChecks.equipmentRenderer(client));
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not inspect native Roots helmet rendering", failure);
        }
    }

    private static void verify(Minecraft client, EquipmentLayerRenderer renderer) {
        var model = new HumanoidModel<HumanoidRenderState>(client.getEntityModels().bakeLayer(ModelLayers.PLAYER_ARMOR.head()));
        var hood = nativeItem("sylvan_hood");
        var mask = nativeItem("wildwood_mask");
        hood.set(DataComponents.TRIM, EquippedScene.dyedLeather(client).get(DataComponents.TRIM));
        hood.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        mask.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        require(EquippedChecks.nativeDraws(renderer, model, hood).nodes.getFirst().model().getClass().getSimpleName()
                        .equals("SylvanArmorModel")
                        && EquippedChecks.nativeDraws(renderer, model, mask).nodes.getFirst().model().getClass().getSimpleName()
                        .equals("WildwoodArmorModel"),
                "NeoForge did not resolve the Roots Classic custom head models");

        var state = new HumanoidRenderState();
        state.yRot = -42;
        state.xRot = 21;
        for (var sources : List.of(List.of(hood, mask), List.of(mask, hood))) {
            var left = sources.get(0);
            var right = sources.get(1);
            var root = EquippedScene.mix(left, right);
            root.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            var draws = EquippedChecks.render(renderer, model, model, state, new PoseStack(), root).nodes;
            var leftDraws = EquippedChecks.nativeDraws(renderer, model, left).nodes;
            var rightDraws = EquippedChecks.nativeDraws(renderer, model, right).nodes;
            require(draws.size() == leftDraws.size() + rightDraws.size(), "Mixed Roots draws fell back or lost a native pass");
            checkHalf(draws.subList(0, leftDraws.size()), leftDraws, state, true);
            checkHalf(draws.subList(leftDraws.size(), draws.size()), rightDraws, state, false);
            require(draws.stream().anyMatch(pass -> pass.sprite() != null)
                            && draws.stream().filter(pass -> pass.type() == RenderTypes.armorEntityGlint()).count() == 2,
                    "Mixed Roots helmet did not retain the native trim and both glint passes");
            verifyItem(client, root, left, right);
        }
    }

    @SuppressWarnings("unchecked")
    private static void checkHalf(List<EquippedChecks.Submission<?>> draws, List<EquippedChecks.Submission<?>> nativeDraws,
                                  HumanoidRenderState state, boolean left) {
        for (int i = 0; i < draws.size(); i++) {
            var actual = draws.get(i);
            var expected = nativeDraws.get(i);
            require(actual.type() == expected.type() && actual.sprite() == expected.sprite(), "Wrong Roots material or decoration");
            var model = (HumanoidModel<HumanoidRenderState>) expected.model();
            var half = HeadGeometry.splitView(model, left);
            var recorder = new EquippedChecks.Recorder();
            half.setupAnim(state);
            half.renderToBuffer(new PoseStack(), recorder, expected.light(), OverlayTexture.NO_OVERLAY);
            require(!recorder.vertices.isEmpty() && actual.vertices().equals(recorder.vertices),
                    "Mixed helmet lost the clipped native head mesh, UVs or pose");
        }
    }

    private static void verifyItem(Minecraft client, ItemStack root, ItemStack left, ItemStack right) {
        for (var context : List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) {
            var first = sprites(left, context);
            var second = sprites(right, context);
            var mixed = sprites(root, context);
            require(!first.isEmpty() && !second.isEmpty() && mixed.containsAll(first) && mixed.containsAll(second),
                    "Mixed helmet lost a Roots item sprite in " + context);
        }
        var context = Item.TooltipContext.of(client.level);
        var manaLabel = Component.translatable("rootsclassic.attribute.increasedmanaregen").getString();
        for (var flag : List.of(TooltipFlag.NORMAL, TooltipFlag.ADVANCED)) {
            require(root.getTooltipLines(context, client.player, flag).stream()
                            .filter(line -> line.getString().contains(manaLabel)).count() == 2,
                    "The native Roots tooltip line must appear once per source");
        }
    }
}
