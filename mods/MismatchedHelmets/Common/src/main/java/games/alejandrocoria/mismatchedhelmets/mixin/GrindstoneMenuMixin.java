package games.alejandrocoria.mismatchedhelmets.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import games.alejandrocoria.mismatchedhelmets.interaction.HelmetGrindstone;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GrindstoneMenu.class)
abstract class GrindstoneMenuMixin {
    @Inject(method = "computeResult", at = @At("HEAD"), cancellable = true)
    private void mismatchedhelmets$rejectUnsupportedInputs(ItemStack first, ItemStack second,
                                                            CallbackInfoReturnable<ItemStack> callback) {
        if (HelmetGrindstone.rejects(first, second)) {
            callback.setReturnValue(ItemStack.EMPTY);
        }
    }

    @WrapOperation(method = "computeResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/GrindstoneMenu;mergeItems(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack mismatchedhelmets$orientAndRepair(GrindstoneMenu menu, ItemStack first, ItemStack second,
                                                        Operation<ItemStack> original) {
        if (HelmetGrindstone.canRepair(first, second)) {
            return HelmetGrindstone.restoreDurability(original.call(menu, first, second), first, second);
        }
        if (HelmetGrindstone.canRepair(second, first)) {
            return HelmetGrindstone.restoreDurability(original.call(menu, second, first), second, first);
        }
        return original.call(menu, first, second);
    }

    @ModifyExpressionValue(method = "mergeItems", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private boolean mismatchedhelmets$acceptSourceDonor(boolean nativeMatch,
                                                        @Local(argsOnly = true, ordinal = 0) ItemStack first,
                                                        @Local(argsOnly = true, ordinal = 1) ItemStack second) {
        return nativeMatch || HelmetGrindstone.canRepair(first, second);
    }
}
