package games.alejandrocoria.mismatchedhelmets.test.oritech.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.mismatchedhelmets.client.render.MixedHelmetEquipmentRenderer;
import games.alejandrocoria.mismatchedhelmets.data.MixedHelmetData;
import games.alejandrocoria.mismatchedhelmets.test.ExoHelmetProbe;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MixedHelmetEquipmentRenderer.class)
abstract class MixedEquipmentProbe {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private static <S extends HumanoidRenderState> void renderExo(EquipmentLayerRenderer renderer, HumanoidModel<S> model,
            HumanoidModel<?> parent, S state, EquipmentClientInfo.LayerType layer, MixedHelmetData data, ItemStack root,
            PoseStack pose, SubmitNodeCollector destination, int light, int outline, CallbackInfo callback) {
        if (ExoHelmetProbe.render(renderer, model, state, layer, data, root, pose, destination, light, outline)) {
            callback.cancel();
        }
    }
}
