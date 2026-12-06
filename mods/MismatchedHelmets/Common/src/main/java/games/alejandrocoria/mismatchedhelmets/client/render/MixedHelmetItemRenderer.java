package games.alejandrocoria.mismatchedhelmets.client.render;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.mixin.client.ItemStackRenderStateAccessor;
import games.alejandrocoria.mismatchedhelmets.mixin.client.LayerRenderStateAccessor;
import games.alejandrocoria.mismatchedhelmets.mixin.client.TrackingItemStackRenderStateAccessor;
import games.alejandrocoria.mismatchedthings.api.client.geometry.BakedQuadClipper;
import games.alejandrocoria.mismatchedthings.api.client.geometry.QuadClipper.Decision;
import games.alejandrocoria.mismatchedthings.api.client.geometry.QuadClipper.Side;
import games.alejandrocoria.mismatchedthings.api.compatibility.neovitae.NeoVitaeHellforgedService;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Resolves native source layers before choosing a complete item presentation. */
public final class MixedHelmetItemRenderer {
    private static final float FALLBACK_ANGLE = (float) Math.toRadians(1);

    private MixedHelmetItemRenderer() {
    }

    public static boolean appendLayers(
            ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context,
            @Nullable Level level, @Nullable ItemOwner owner, int seed) {
        var data = MixedHelmetStructure.validData(stack).orElse(null);
        if (data == null) {
            return false;
        }

        var state = (ItemStackRenderStateAccessor) (Object) output;
        int start = state.mismatchedhelmets$getActiveLayerCount();
        boolean wasAnimated = output.isAnimated();
        boolean wasOversized = output.isOversizedInGui();
        List<Object> identities = output instanceof TrackingItemStackRenderStateAccessor tracking
                ? tracking.mismatchedhelmets$getModelIdentityElements() : null;
        int identityStart = identities == null ? 0 : identities.size();

        // Front-facing item artwork shows the wearer's left on the viewer's right.
        boolean foil = stack.hasFoil();
        output.appendModelIdentityElement(Identity.FIRST_SOURCE);
        resolver.appendItemLayers(output, sourceView(stack, data.left().source(), foil), context, level, owner, seed);
        int middle = state.mismatchedhelmets$getActiveLayerCount();
        boolean oversized = output.isOversizedInGui();
        output.appendModelIdentityElement(Identity.SECOND_SOURCE);
        resolver.appendItemLayers(output, sourceView(stack, data.right().source(), foil), context, level, owner, seed);
        int end = state.mismatchedhelmets$getActiveLayerCount();
        oversized |= output.isOversizedInGui();

        LayerRenderState[] layers = state.mismatchedhelmets$getLayers();
        var left = new LayerRange(start, middle, Side.RIGHT);
        var right = new LayerRange(middle, end, Side.LEFT);
        if (!drawable(layers, left) || !drawable(layers, right)) {
            for (int index = start; index < end; index++) {
                layers[index].clear();
            }
            state.mismatchedhelmets$setActiveLayerCount(start);
            state.mismatchedhelmets$setAnimated(wasAnimated);
            if (identities != null) {
                identities.subList(identityStart, identities.size()).clear();
            }
            var diagnostic = new ItemStack(stack.getItem());
            diagnostic.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, foil);
            resolver.appendItemLayers(output, diagnostic, context, level, owner, seed);
            oversized = output.isOversizedInGui();
        } else if (clipPair(layers, left, right)) {
            output.appendModelIdentityElement(Identity.CLIPPED);
        } else {
            rotate(layers, left);
            rotate(layers, right);
            output.appendModelIdentityElement(Identity.ROTATED);
        }

        state.mismatchedhelmets$setCachedModelBoundingBox(null);
        output.setOversizedInGui(wasOversized || (context == ItemDisplayContext.GUI && oversized));
        return true;
    }

    private static ItemStack sourceView(ItemStack root, ItemStack source, boolean foil) {
        var view = NeoVitaeHellforgedService.INSTANCE.sourceView(root, source);
        view.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, foil);
        return view;
    }

    private static boolean drawable(LayerRenderState[] layers, LayerRange range) {
        for (int index = range.start(); index < range.end(); index++) {
            var layer = fields(layers[index]);
            if (!layer.mismatchedhelmets$getQuads().isEmpty() || layer.mismatchedhelmets$getSpecialRenderer() != null) {
                return true;
            }
        }
        return false;
    }

    private static boolean clipPair(LayerRenderState[] layers, LayerRange left, LayerRange right) {
        var plan = new ArrayList<Replacement>(right.end() - left.start());
        if (!planSide(layers, left, plan) || !planSide(layers, right, plan)) {
            return false;
        }
        // Commit only once both sides have drawable, supported geometry.
        for (var replacement : plan) {
            var quads = replacement.layer().prepareQuadList();
            quads.clear();
            quads.addAll(replacement.quads());
            replacement.layer().setExtents(extents(replacement.quads()));
        }
        return true;
    }

    private static boolean planSide(LayerRenderState[] layers, LayerRange range, List<Replacement> plan) {
        boolean drawable = false;
        for (int index = range.start(); index < range.end(); index++) {
            var layer = layers[index];
            var fields = fields(layer);
            if (fields.mismatchedhelmets$getSpecialRenderer() != null) {
                return false;
            }

            var replacement = new ArrayList<BakedQuad>();
            for (var quad : fields.mismatchedhelmets$getQuads()) {
                var result = BakedQuadClipper.clip(quad, fields.mismatchedhelmets$getLocalTransform(), range.side(),
                        BakedQuadClipper.ExtensionMetadata.NONE);
                if (result.decision() == Decision.INCOMPATIBLE) {
                    return false;
                }
                replacement.addAll(result.quads());
            }
            drawable |= !replacement.isEmpty();
            plan.add(new Replacement(layer, replacement));
        }
        return drawable;
    }

    private static Supplier<Vector3fc[]> extents(List<BakedQuad> quads) {
        if (quads.isEmpty()) {
            return LayerRenderState.NO_EXTENTS_SUPPLIER;
        }

        var min = new Vector3f(Float.POSITIVE_INFINITY);
        var max = new Vector3f(Float.NEGATIVE_INFINITY);
        for (var quad : quads) {
            for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
                min.min(quad.position(vertex));
                max.max(quad.position(vertex));
            }
        }
        Vector3fc[] corners = {
                new Vector3f(min.x, min.y, min.z), new Vector3f(min.x, min.y, max.z),
                new Vector3f(min.x, max.y, min.z), new Vector3f(min.x, max.y, max.z),
                new Vector3f(max.x, min.y, min.z), new Vector3f(max.x, min.y, max.z),
                new Vector3f(max.x, max.y, min.z), new Vector3f(max.x, max.y, max.z)
        };
        return () -> corners;
    }

    private static void rotate(LayerRenderState[] layers, LayerRange range) {
        float angle = range.side() == Side.LEFT ? FALLBACK_ANGLE : -FALLBACK_ANGLE;
        var rotation = new Matrix4f().translation(0.5F, 0.5F, 0.5F)
                .rotateY(angle).translate(-0.5F, -0.5F, -0.5F);
        for (int index = range.start(); index < range.end(); index++) {
            var layer = layers[index];
            layer.setLocalTransform(new Matrix4f(rotation).mul(fields(layer).mismatchedhelmets$getLocalTransform()));
        }
    }

    private static LayerRenderStateAccessor fields(LayerRenderState layer) {
        return (LayerRenderStateAccessor) (Object) layer;
    }

    private enum Identity { FIRST_SOURCE, SECOND_SOURCE, CLIPPED, ROTATED }

    private record LayerRange(int start, int end, Side side) {
    }

    private record Replacement(LayerRenderState layer, List<BakedQuad> quads) {
    }
}
