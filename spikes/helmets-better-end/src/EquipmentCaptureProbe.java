package games.alejandrocoria.helmetspike.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.helmetspike.CrystaliteHelmetCapture;
import games.alejandrocoria.mismatchedhelmets.client.render.MixedHelmetEquipmentRenderer;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MixedHelmetEquipmentRenderer.class)
abstract class EquipmentCaptureProbe {
    @Redirect(method = "capture", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/layers/EquipmentLayerRenderer;renderLayers("
                    + "Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;"
                    + "Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;II)V"))
    private static <S> void captureCrystalite(EquipmentLayerRenderer renderer, EquipmentClientInfo.LayerType layer,
                                              ResourceKey<EquipmentAsset> asset, Model<? super S> model, S state,
                                              ItemStack source, PoseStack pose, SubmitNodeCollector target,
                                              int light, int outline) {
        if (CrystaliteHelmetCapture.isCrystalite(source)) {
            CrystaliteHelmetCapture.submit(source, (HumanoidRenderState) state, pose, target, light, outline);
        } else {
            renderer.renderLayers(layer, asset, model, state, source, pose, target, light, outline);
        }
    }
}
