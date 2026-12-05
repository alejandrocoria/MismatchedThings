package games.alejandrocoria.mismatchedhelmets.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.data.MixedHelmetData;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

public final class MixedHelmetEquipmentRenderer {
    private static final ResourceKey<EquipmentAsset> NEUTRAL = ResourceKey.create(EquipmentAssets.ROOT_ID,
            Identifier.fromNamespaceAndPath(HelmetsContent.MOD_ID, "neutral"));
    private static HelmetEquipmentSource customSource;

    private MixedHelmetEquipmentRenderer() {
    }

    public static void installSource(HelmetEquipmentSource source) {
        customSource = source;
    }

    public static void clearSource() {
        if (customSource != null) {
            customSource.clear();
        }
    }

    public static <S extends HumanoidRenderState> void render(
            EquipmentLayerRenderer renderer, HumanoidModel<S> model, HumanoidModel<?> parent, S state, EquipmentClientInfo.LayerType layer,
            MixedHelmetData data, ItemStack root, PoseStack pose, SubmitNodeCollector destination, int light, int outline) {
        boolean foil = root.hasFoil();
        var left = capture(renderer, model, parent, state, layer, data.left().source(), true, foil, pose, light, outline);
        var right = capture(renderer, model, parent, state, layer, data.right().source(), false, foil, pose, light, outline);
        if (left.prepareSplit(true) && right.prepareSplit(false)) {
            left.flush(destination);
            right.flush(destination);
        } else if (left.prepareCompleteHead()) {
            left.flush(destination);
        } else {
            var neutral = new ItemStack(root.getItem());
            neutral.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, foil);
            renderer.renderLayers(layer, NEUTRAL, HeadGeometry.neutralView(model), state, neutral, pose, destination, light, outline);
        }
    }

    private static <S extends HumanoidRenderState> HelmetEquipmentCapture capture(
            EquipmentLayerRenderer renderer, HumanoidModel<S> model, HumanoidModel<?> parent, S state, EquipmentClientInfo.LayerType layer,
            ItemStack source, boolean left, boolean foil, PoseStack pose, int light, int outline) {
        if (customSource != null) {
            var custom = customSource.captureCustom(source, state, left, pose, outline);
            if (custom != null) {
                return custom;
            }
        }
        var result = new BufferedHelmetEquipment();
        if (customSource != null) {
            switch (customSource.capture(source, parent, state, foil, pose, result, light, outline)) {
                case CAPTURED -> { return result; }
                case HIDDEN -> { return new BufferedHelmetEquipment(true); }
                case UNSUPPORTED -> { return new BufferedHelmetEquipment(); }
                case STANDARD -> { }
            }
        }
        var equipment = source.get(DataComponents.EQUIPPABLE);
        if (equipment != null && equipment.assetId().isPresent()) {
            source.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, foil);
            renderer.renderLayers(layer, equipment.assetId().orElseThrow(), model, state, source, pose, result, light, outline);
        }
        return result;
    }
}
