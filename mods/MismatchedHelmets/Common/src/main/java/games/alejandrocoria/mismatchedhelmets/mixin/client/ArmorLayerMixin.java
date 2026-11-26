package games.alejandrocoria.mismatchedhelmets.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.mismatchedhelmets.client.render.MixedHelmetEquipmentRenderer;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HumanoidArmorLayer.class)
abstract class ArmorLayerMixin<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    @Shadow
    @Final
    private EquipmentLayerRenderer equipmentRenderer;

    protected ArmorLayerMixin(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    @Invoker("getArmorModel")
    protected abstract HumanoidModel<S> mismatchedhelmets$getModel(S state, EquipmentSlot slot);

    @Inject(method = "shouldRender(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;)Z",
            at = @At("HEAD"), cancellable = true)
    private static void mismatchedhelmets$routeHead(ItemStack stack, EquipmentSlot slot, CallbackInfoReturnable<Boolean> callback) {
        // Both armor extraction and the generic head-item path consult this check.
        if (slot == EquipmentSlot.HEAD && MixedHelmetStructure.validData(stack).isPresent()) {
            callback.setReturnValue(true);
        }
    }

    @Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
    private void mismatchedhelmets$render(PoseStack pose, SubmitNodeCollector collector, ItemStack stack,
                                        EquipmentSlot slot, int light, S state, CallbackInfo callback) {
        if (slot != EquipmentSlot.HEAD || !MixedHelmetStructure.isMixedItem(stack)) {
            return;
        }
        var data = MixedHelmetStructure.validData(stack).orElse(null);
        if (data == null) {
            return;
        }

        var layer = state.isBaby && state.entityType != EntityType.ARMOR_STAND
                ? EquipmentClientInfo.LayerType.HUMANOID_BABY : EquipmentClientInfo.LayerType.HUMANOID;
        MixedHelmetEquipmentRenderer.render(equipmentRenderer, mismatchedhelmets$getModel(state, slot), getParentModel(), state,
                layer, data, stack, pose, collector, light, state.outlineColor);
        callback.cancel();
    }
}
