package games.alejandrocoria.mismatchedhelmets.mixin.client;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface ItemStackRenderStateAccessor {
    @Accessor("activeLayerCount")
    int mismatchedhelmets$getActiveLayerCount();

    @Accessor("activeLayerCount")
    void mismatchedhelmets$setActiveLayerCount(int count);

    @Accessor("layers")
    ItemStackRenderState.LayerRenderState[] mismatchedhelmets$getLayers();

    @Accessor("animated")
    void mismatchedhelmets$setAnimated(boolean animated);

    @Accessor("cachedModelBoundingBox")
    void mismatchedhelmets$setCachedModelBoundingBox(@Nullable AABB bounds);
}
