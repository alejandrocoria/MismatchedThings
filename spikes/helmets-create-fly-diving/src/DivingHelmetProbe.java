package games.alejandrocoria.divingspike.mixin;

import com.zurrtum.create.content.equipment.armor.DivingHelmetItem;
import games.alejandrocoria.divingspike.DivingRoot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = DivingHelmetItem.class, remap = false)
abstract class DivingHelmetProbe {
    @Inject(method = "getWornItem", at = @At("RETURN"), cancellable = true)
    private static void helmets$recognizeDivingRoot(Entity entity, CallbackInfoReturnable<ItemStack> result) {
        if (result.getReturnValue().isEmpty() && entity instanceof LivingEntity wearer) {
            ItemStack head = wearer.getItemBySlot(EquipmentSlot.HEAD);
            if (DivingRoot.source(head) != null) {
                result.setReturnValue(head);
            }
        }
    }
}
