package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.oritech.render;

import com.geckolib.cache.model.GeoQuad;
import com.mojang.blaze3d.vertex.VertexConsumer;
import games.alejandrocoria.mismatchedhelmets.client.compatibility.oritech.ExoHeadGeometry;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GeoQuad.class, remap = false)
abstract class GeoQuadMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void mismatchedhelmets$clip(Matrix4f matrix, Vector3f normal, VertexConsumer consumer,
                                      int light, int overlay, int color, CallbackInfo callback) {
        if (ExoHeadGeometry.emit((GeoQuad) (Object) this, matrix, normal, consumer, light, overlay, color)) {
            callback.cancel();
        }
    }
}
