package games.alejandrocoria.mismatchedhelmets.mixin;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native equipment checks trust EQUIPPABLE, which can still be present on a malformed root. */
@Mixin(LivingEntity.class)
abstract class LivingEntityEquipmentMixin {
    @Inject(method = "getEquipmentSlotForItem", at = @At("HEAD"), cancellable = true)
    private void mismatchedhelmets$invalidSlot(ItemStack stack, CallbackInfoReturnable<EquipmentSlot> callback) {
        if (mismatchedhelmets$isInvalid(stack)) {
            callback.setReturnValue(EquipmentSlot.MAINHAND);
        }
    }

    @Inject(method = "isEquippableInSlot", at = @At("HEAD"), cancellable = true)
    private void mismatchedhelmets$invalidEquipment(ItemStack stack, EquipmentSlot slot, CallbackInfoReturnable<Boolean> callback) {
        if (slot.isArmor() && mismatchedhelmets$isInvalid(stack)) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "canEquipWithDispenser", at = @At("HEAD"), cancellable = true)
    private void mismatchedhelmets$invalidDispense(ItemStack stack, CallbackInfoReturnable<Boolean> callback) {
        if (mismatchedhelmets$isInvalid(stack)) {
            callback.setReturnValue(false);
        }
    }

    @Unique
    private static boolean mismatchedhelmets$isInvalid(ItemStack stack) {
        return MixedHelmetStructure.isMixedItem(stack) && !MixedHelmetStructure.canEquip(stack);
    }
}
