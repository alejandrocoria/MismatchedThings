package games.alejandrocoria.helmetstupefyspike.mixin;

import games.alejandrocoria.helmetstupefyspike.Candidate;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetPassives;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = JustDireHelmetPassives.class, remap = false)
abstract class StupefyTargetProbe {
    @Inject(method = "mindFogView", at = @At("RETURN"), cancellable = true)
    private static void stupefySpike$addClock(ItemStack root, CallbackInfoReturnable<ItemStack> callback) {
        callback.setReturnValue(Candidate.targetView(root, callback.getReturnValue()));
    }
}
