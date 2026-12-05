package games.alejandrocoria.mismatchedhelmets.test.oritech.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import games.alejandrocoria.mismatchedhelmets.test.ExoVisionProbe;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rearth.oritech.item.tools.util.ArmorEventHandler;

@Mixin(value = ArmorEventHandler.class, remap = false)
interface ArmorEventProbe {
    @Inject(method = "processEvent", at = @At("HEAD"), cancellable = true)
    private static void keepEligibleTransition(LivingEntity entity, EquipmentSlot slot, ItemStack from, ItemStack to,
                                               CallbackInfo callback) {
        if (ExoVisionProbe.preserveVision(slot, from, to)) {
            callback.cancel();
        }
    }

    @WrapOperation(method = "processEvent", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;"), require = 2, allow = 2)
    private static Item resolveExoReceiver(ItemStack stack, Operation<Item> original, @Local(argsOnly = true) EquipmentSlot slot) {
        return ExoVisionProbe.receiver(slot, stack, original.call(stack));
    }
}
