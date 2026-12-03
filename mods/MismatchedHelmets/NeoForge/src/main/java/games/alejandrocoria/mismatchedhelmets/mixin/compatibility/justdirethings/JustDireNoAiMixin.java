package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.justdirethings;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetAction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "com.direwolf20.justdirethings.common.items.interfaces.AbilityMethods", remap = false)
abstract class JustDireNoAiMixin {
    @WrapOperation(method = "noAI", at = @At(value = "INVOKE",
            target = "Lcom/direwolf20/justdirethings/common/items/interfaces/ToggleableTool;addCooldown(Lnet/minecraft/world/item/ItemStack;Lcom/direwolf20/justdirethings/common/items/interfaces/Ability;IZ)V"),
            require = 0, allow = 1)
    private static void mismatchedhelmets$noAiWait(ItemStack view, @Coerce Object ability, int ticks, boolean active, Operation<Void> original) {
        original.call(view, ability, ticks, active);
        JustDireHelmetAction.publishWait(view, ability);
    }

    // The loop check gates both the AI change and the particles for this mob.
    @WrapOperation(method = "noAI", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lcom/direwolf20/justdirethings/common/items/interfaces/ToggleableTool;canUseAbilityAndDurability(Lnet/minecraft/world/item/ItemStack;Lcom/direwolf20/justdirethings/common/items/interfaces/Ability;)Z"),
            require = 0, allow = 1)
    private static boolean mismatchedhelmets$noAiCandidate(@Coerce Object tool, ItemStack view, @Coerce Object ability,
                                                           Operation<Boolean> original, Level level, Player caster) {
        return original.call(tool, view, ability) && JustDireHelmetAction.permitsApplication(view, caster);
    }

    @WrapOperation(method = "noAI", at = @At(value = "INVOKE",
            target = "Lcom/direwolf20/justdirethings/common/items/interfaces/Helpers;damageTool(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lcom/direwolf20/justdirethings/common/items/interfaces/Ability;)V"),
            require = 0, allow = 1)
    private static void mismatchedhelmets$noAiDebit(ItemStack view, LivingEntity wearer, @Coerce Object ability, Operation<Void> original) {
        if (!JustDireHelmetAction.suppressNativeDebit(view, wearer, ability)) {
            original.call(view, wearer, ability);
        }
    }
}
