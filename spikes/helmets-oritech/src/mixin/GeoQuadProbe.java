package games.alejandrocoria.mismatchedhelmets.test.oritech.mixin;

import com.geckolib.cache.model.GeoQuad;
import com.mojang.blaze3d.vertex.VertexConsumer;
import games.alejandrocoria.mismatchedhelmets.test.ExoHeadCut;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GeoQuad.class, remap = false)
abstract class GeoQuadProbe {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void clip(Matrix4f matrix, Vector3f normal, VertexConsumer consumer, int light, int overlay, int color,
                      CallbackInfo callback) {
        if (ExoHeadCut.emit((GeoQuad) (Object) this, matrix, normal, consumer, light, overlay, color)) {
            callback.cancel();
        }
    }
}
