package games.alejandrocoria.mismatchedhelmets.mixin.client;

import games.alejandrocoria.mismatchedhelmets.client.render.MixedHelmetItemRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
abstract class ItemModelResolverMixin {
    @Inject(method = "appendItemLayers", at = @At("HEAD"), cancellable = true)
    private void mismatchedhelmets$appendMixedLayers(
            ItemStackRenderState output, ItemStack stack, ItemDisplayContext context,
            @Nullable Level level, @Nullable ItemOwner owner, int seed, CallbackInfo callback) {
        if (MixedHelmetItemRenderer.appendLayers(output, stack, (ItemModelResolver) (Object) this, context, level, owner, seed)) {
            callback.cancel();
        }
    }
}
