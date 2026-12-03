package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.justdirethings;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetPassives;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "com.direwolf20.justdirethings.common.items.interfaces.AbilityMethods", remap = false)
abstract class JustDireWaterBreathingMixin {
    @WrapOperation(method = "waterBreathing", at = @At(value = "INVOKE",
            target = "Lcom/direwolf20/justdirethings/common/items/interfaces/Helpers;damageTool(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lcom/direwolf20/justdirethings/common/items/interfaces/Ability;)V"),
            require = 0, allow = 1)
    private static void mismatchedhelmets$waterBreathingPayment(ItemStack stack, LivingEntity wearer, @Coerce Object ability, Operation<Void> original) {
        JustDireHelmetPassives.payForWaterBreathing(stack, wearer, ability, original);
    }
}
