package games.alejandrocoria.mismatchedhelmets.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.item.ItemStack;

/** Client loader hook for an equipped source that draws outside EquipmentLayerRenderer. */
public interface HelmetEquipmentSource {
    enum Result { STANDARD, CAPTURED, HIDDEN, UNSUPPORTED }

    Result capture(ItemStack source, HumanoidModel<?> parent, HumanoidRenderState state, boolean foil,
                   PoseStack pose, SubmitNodeCollector buffer, int light, int outline);

    default HelmetEquipmentCapture captureCustom(ItemStack source, HumanoidRenderState state, boolean left,
                                                 PoseStack pose, int outline) {
        return null;
    }

    void clear();
}
