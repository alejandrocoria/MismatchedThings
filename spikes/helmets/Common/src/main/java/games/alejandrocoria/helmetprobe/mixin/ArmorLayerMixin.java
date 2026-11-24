package games.alejandrocoria.helmetprobe.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.helmetprobe.ProbeData;
import games.alejandrocoria.helmetprobe.client.HeadRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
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
abstract class ArmorLayerMixin<S extends HumanoidRenderState> {
    @Shadow @Final private EquipmentLayerRenderer equipmentRenderer;

    @Invoker("getArmorModel")
    protected abstract HumanoidModel<S> helmetprobe$model(S state, EquipmentSlot slot);

    @Inject(method = "shouldRender(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;)Z",
            at = @At("HEAD"), cancellable = true)
    private static void helmetprobe$route(ItemStack stack, EquipmentSlot slot, CallbackInfoReturnable<Boolean> callback) {
        if (slot == EquipmentSlot.HEAD && stack.has(ProbeData.TYPE)) { callback.setReturnValue(true); }
    }

    @Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
    private void helmetprobe$split(PoseStack pose, SubmitNodeCollector collector, ItemStack stack,
                                  EquipmentSlot slot, int light, S state, CallbackInfo callback) {
        if (slot != EquipmentSlot.HEAD || !stack.has(ProbeData.TYPE)) { return; }
        var layer = state.isBaby && state.entityType != EntityType.ARMOR_STAND
                ? EquipmentClientInfo.LayerType.HUMANOID_BABY : EquipmentClientInfo.LayerType.HUMANOID;
        HeadRenderer.render(equipmentRenderer, helmetprobe$model(state, slot), state, layer, stack, pose, collector, light, state.outlineColor);
        callback.cancel();
    }
}
