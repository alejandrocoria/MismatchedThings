package games.alejandrocoria.mismatchedhelmets.test.mixin;

import games.alejandrocoria.mismatchedhelmets.test.JustDirePresentationChecks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class JdtTooltipShiftProbe {
    @Inject(method = "hasShiftDown", at = @At("HEAD"), cancellable = true)
    private void helmets$jdtTooltipShift(CallbackInfoReturnable<Boolean> callback) {
        if (JustDirePresentationChecks.tooltipShift != null) {
            callback.setReturnValue(JustDirePresentationChecks.tooltipShift);
        }
    }
}
