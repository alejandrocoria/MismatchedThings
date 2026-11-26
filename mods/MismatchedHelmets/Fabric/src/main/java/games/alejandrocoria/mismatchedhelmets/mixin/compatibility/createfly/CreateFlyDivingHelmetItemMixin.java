package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.createfly;

import com.zurrtum.create.content.equipment.armor.DivingHelmetItem;
import games.alejandrocoria.mismatchedhelmets.compatibility.createfly.CreateFlyDivingHelmets;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.zurrtum.create.content.equipment.armor.DivingHelmetItem", remap = false)
abstract class CreateFlyDivingHelmetItemMixin {
    @Inject(method = "getWornItem(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("RETURN"), cancellable = true, require = 1, remap = false)
    private static void mismatchedhelmets$recognizeDivingHelmet(Entity entity, CallbackInfoReturnable<ItemStack> callback) {
        if (!callback.getReturnValue().isEmpty() || !(entity instanceof LivingEntity wearer)) {
            return;
        }

        var head = wearer.getItemBySlot(EquipmentSlot.HEAD);
        if (CreateFlyDivingHelmets.findSource(head) instanceof DivingHelmetItem) {
            // Breathing, the HUD and fog must all see the live helmet's lava resistance.
            callback.setReturnValue(head);
        }
    }
}
