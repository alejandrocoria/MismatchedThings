package games.alejandrocoria.helmetspike.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.helmetspike.CrystaliteHelmetCapture;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(HumanoidArmorLayer.class)
abstract class ArmorLayerProbe<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    protected ArmorLayerProbe(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    @WrapMethod(method = "renderArmorPiece")
    private void observeParent(PoseStack pose, SubmitNodeCollector collector, ItemStack stack, EquipmentSlot slot,
                               int light, S state, Operation<Void> original) {
        CrystaliteHelmetCapture.withParent(getParentModel(),
                () -> original.call(pose, collector, stack, slot, light, state));
    }
}
