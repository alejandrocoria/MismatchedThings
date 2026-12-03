package games.alejandrocoria.jdtabilitiesspike.mixin;

import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.AbilityMethods;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import games.alejandrocoria.jdtabilitiesspike.Candidate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = AbilityMethods.class, remap = false)
abstract class AbilityPaymentProbe {
    @WrapOperation(method = {"debuffRemover", "noAI"}, require = 2, allow = 2, at = @At(value = "INVOKE",
            target = "Lcom/direwolf20/justdirethings/common/items/interfaces/Helpers;damageTool(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lcom/direwolf20/justdirethings/common/items/interfaces/Ability;)V"))
    private static void areaSpike$pay(ItemStack stack, LivingEntity wearer, Ability ability, Operation<Void> original) {
        if (!Candidate.pay(stack, wearer, ability)) {
            original.call(stack, wearer, ability);
        }
    }
}
