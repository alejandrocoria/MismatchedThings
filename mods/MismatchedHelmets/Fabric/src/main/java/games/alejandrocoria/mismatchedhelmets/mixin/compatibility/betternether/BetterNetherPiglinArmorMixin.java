package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.betternether;

import games.alejandrocoria.mismatchedhelmets.compatibility.betternether.BetterNetherPiglinArmorAdapter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Better Nether can return early at HEAD. This fallback only adds protection to a negative result.
@Mixin(value = PiglinAi.class, priority = 900)
abstract class BetterNetherPiglinArmorMixin {
    @Inject(method = "isWearingSafeArmor", at = @At("RETURN"), cancellable = true)
    private static void mismatchedhelmets$augmentBetterNetherArmor(
            LivingEntity entity,
            CallbackInfoReturnable<Boolean> callback) {
        BetterNetherPiglinArmorAdapter.augment(entity, callback);
    }
}
