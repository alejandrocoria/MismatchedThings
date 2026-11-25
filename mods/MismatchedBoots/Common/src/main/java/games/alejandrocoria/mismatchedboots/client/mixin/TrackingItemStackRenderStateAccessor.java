package games.alejandrocoria.mismatchedboots.client.mixin;

import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(TrackingItemStackRenderState.class)
public interface TrackingItemStackRenderStateAccessor {
    @Accessor("modelIdentityElements")
    List<Object> mismatchedboots$getModelIdentityElements();
}
