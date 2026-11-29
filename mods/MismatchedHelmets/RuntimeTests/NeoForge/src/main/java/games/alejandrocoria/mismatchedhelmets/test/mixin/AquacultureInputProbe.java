package games.alejandrocoria.mismatchedhelmets.test.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import games.alejandrocoria.mismatchedhelmets.test.AquacultureHelmetTooltipChecks;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InputConstants.class)
abstract class AquacultureInputProbe {
    @Inject(method = "isKeyDown", at = @At("HEAD"), cancellable = true)
    private static void helmets$aquacultureShift(Window window, int key, CallbackInfoReturnable<Boolean> result) {
        var shifted = AquacultureHelmetTooltipChecks.leftShift;
        if (shifted != null && key == GLFW.GLFW_KEY_LEFT_SHIFT) {
            result.setReturnValue(shifted);
        }
    }
}
