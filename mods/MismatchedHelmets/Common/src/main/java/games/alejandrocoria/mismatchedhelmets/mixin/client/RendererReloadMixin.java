package games.alejandrocoria.mismatchedhelmets.mixin.client;

import games.alejandrocoria.mismatchedhelmets.client.render.HeadGeometry;
import games.alejandrocoria.mismatchedhelmets.client.render.MixedHelmetEquipmentRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
abstract class RendererReloadMixin {
    @Inject(method = "onResourceManagerReload", at = @At("TAIL"))
    private void mismatchedhelmets$clearHeadGeometry(ResourceManager manager, CallbackInfo callback) {
        HeadGeometry.clear();
        MixedHelmetEquipmentRenderer.clearSource();
    }
}
