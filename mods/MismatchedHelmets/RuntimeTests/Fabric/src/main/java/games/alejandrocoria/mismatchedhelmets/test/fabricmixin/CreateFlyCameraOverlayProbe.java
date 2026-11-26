package games.alejandrocoria.mismatchedhelmets.test.fabricmixin;

import games.alejandrocoria.mismatchedhelmets.test.CreateFlyCardboardClientChecks;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class CreateFlyCameraOverlayProbe {
    @Inject(method = "extractTextureOverlay", at = @At("HEAD"))
    private void helmets$recordOverlay(GuiGraphicsExtractor graphics, Identifier texture, float opacity, CallbackInfo callback) {
        if (Boolean.getBoolean("helmets.test.createfly")) {
            CreateFlyCardboardClientChecks.recordCameraOverlay(texture, opacity);
        }
    }
}
