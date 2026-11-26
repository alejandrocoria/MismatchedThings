package games.alejandrocoria.mismatchedhelmets.test.fabricmixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import games.alejandrocoria.mismatchedhelmets.test.CreateFlyCardboardClientChecks;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InputConstants.class)
abstract class CreateFlyShiftProbe {
    @Inject(method = "isKeyDown", at = @At("HEAD"), cancellable = true)
    private static void helmets$simulateShift(Window window, int key, CallbackInfoReturnable<Boolean> callback) {
        if (Boolean.getBoolean("helmets.test.createfly")
                && (key == GLFW.GLFW_KEY_LEFT_SHIFT || key == GLFW.GLFW_KEY_RIGHT_SHIFT)) {
            var shifted = CreateFlyCardboardClientChecks.shiftDown;
            if (shifted != null) {
                callback.setReturnValue(shifted);
            }
        }
    }
}
