package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.justdirethings;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireDebuffRemover;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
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
abstract class JustDireDebuffRemoverMixin {
    @WrapOperation(method = "debuffRemover", at = @At(value = "INVOKE",
            target = "Lcom/direwolf20/justdirethings/common/items/interfaces/ToggleableTool;addCooldown(Lnet/minecraft/world/item/ItemStack;Lcom/direwolf20/justdirethings/common/items/interfaces/Ability;IZ)V"),
            require = 0, allow = 1)
    private static void mismatchedhelmets$debuffWait(ItemStack view, @Coerce Object ability, int ticks, boolean active, Operation<Void> original) {
        original.call(view, ability, ticks, active);
        JustDireDebuffRemover.publishWait(view, ability);
    }

    @WrapOperation(method = "debuffRemover", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;removeEffect(Lnet/minecraft/core/Holder;)Z"),
            require = 0, allow = 1)
    private static boolean mismatchedhelmets$debuffRemove(Player player, Holder<MobEffect> effect, Operation<Boolean> original,
                                                           Level level, Player caster, ItemStack view) {
        return JustDireDebuffRemover.permitsRemoval(view, player) && original.call(player, effect);
    }

    @WrapOperation(method = "debuffRemover", at = @At(value = "INVOKE",
            target = "Lcom/direwolf20/justdirethings/common/items/interfaces/Helpers;damageTool(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lcom/direwolf20/justdirethings/common/items/interfaces/Ability;)V"),
            require = 0, allow = 1)
    private static void mismatchedhelmets$debuffDebit(ItemStack view, LivingEntity wearer, @Coerce Object ability, Operation<Void> original) {
        if (!JustDireDebuffRemover.suppressNativeDebit(view, wearer, ability)) {
            original.call(view, wearer, ability);
        }
    }
}
