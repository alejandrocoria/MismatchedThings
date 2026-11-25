package games.alejandrocoria.mismatchedleggings.client.render;

import games.alejandrocoria.mismatchedleggings.client.render.geometry.LayerGeometryExtension;
import games.alejandrocoria.mismatchedleggings.content.MixedLeggingsStructure;
import games.alejandrocoria.mismatchedleggings.data.MixedLeggingsData;
import games.alejandrocoria.mismatchedleggings.mixin.client.ItemStackRenderStateAccessor;
import games.alejandrocoria.mismatchedleggings.mixin.client.LayerRenderStateAccessor;
import games.alejandrocoria.mismatchedleggings.mixin.client.TrackingItemStackRenderStateAccessor;
import games.alejandrocoria.mismatchedthings.api.client.geometry.BakedQuadClipper;
import games.alejandrocoria.mismatchedthings.api.client.geometry.QuadClipper;
import games.alejandrocoria.mismatchedthings.api.compatibility.neovitae.NeoVitaeHellforgedService;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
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

public final class MixedLeggingsItemRenderer {
    // The data-less item model in items/mixed_leggings.json encodes the same centered rotations.
    static final float FALLBACK_ANGLE = (float) Math.toRadians(1.0);

    private MixedLeggingsItemRenderer() {
    }

    public static boolean appendLayers(
            ItemStackRenderState output,
            ItemStack stack,
            ItemModelResolver resolver,
            ItemDisplayContext displayContext,
            @Nullable Level level,
            @Nullable ItemOwner owner,
            int seed) {
        MixedLeggingsData data = MixedLeggingsStructure.validData(stack).orElse(null);
        if (data == null) {
            return false;
        }

        boolean wasAnimated = output.isAnimated();
        boolean wasOversized = output.isOversizedInGui();
        List<Object> identities = output instanceof TrackingItemStackRenderStateAccessor tracking
                ? tracking.mismatchedleggings$getModelIdentityElements() : null;
        int identityStart = identities == null ? 0 : identities.size();

        boolean foil = stack.hasFoil();
        // Item artwork is front-facing: the wearer's left appears on the viewer's right.
        LayerRange left = appendSource(output, sourceView(stack, data.left().source(), foil), resolver,
                                       displayContext, level, owner, seed, QuadClipper.Side.RIGHT);
        boolean oversized = output.isOversizedInGui();
        LayerRange right = appendSource(output, sourceView(stack, data.right().source(), foil), resolver,
                                        displayContext, level, owner, seed, QuadClipper.Side.LEFT);

        oversized |= output.isOversizedInGui();
        if (!drawable(output, left) || !drawable(output, right)) {
            // A removed/empty source item model must not leave a silently half-drawn pair.
            ItemStackRenderStateAccessor fields = (ItemStackRenderStateAccessor) (Object) output;
            for (int i = left.firstLayer(); i < right.lastLayer(); i++) {
                fields.mismatchedleggings$getLayers()[i].clear();
            }
            fields.mismatchedleggings$setActiveLayerCount(left.firstLayer());
            fields.mismatchedleggings$setAnimated(wasAnimated);
            output.setOversizedInGui(false);
            if (identities != null) {
                identities.subList(identityStart, identities.size()).clear();
            }
            ItemStack diagnostic = new ItemStack(stack.getItem());
            diagnostic.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, foil);
            resolver.appendItemLayers(output, diagnostic, displayContext, level, owner, seed);
            output.setOversizedInGui(wasOversized || (displayContext == ItemDisplayContext.GUI && output.isOversizedInGui()));
            ((ItemStackRenderStateAccessor) (Object) output).mismatchedleggings$setCachedModelBoundingBox(null);
            return true;
        }
        if (!clipAtomically(output, left, output, right)) {
            applyOverlappingFallback(output, left);
            applyOverlappingFallback(output, right);
        }

        ((ItemStackRenderStateAccessor) (Object) output).mismatchedleggings$setCachedModelBoundingBox(null);
        output.setOversizedInGui(wasOversized || (displayContext == ItemDisplayContext.GUI && oversized));
        return true;
    }

    public static GuiPreparation prepareGui(
            MixedLeggingsData data,
            boolean foil,
            ItemModelResolver resolver,
            @Nullable Level level,
            @Nullable ItemOwner owner,
            int seed) {
        return prepareGui(ItemStack.EMPTY, data, foil, resolver, level, owner, seed);
    }

    public static GuiPreparation prepareGui(
            ItemStack root,
            MixedLeggingsData data,
            boolean foil,
            ItemModelResolver resolver,
            @Nullable Level level,
            @Nullable ItemOwner owner,
            int seed) {
        TrackingItemStackRenderState left = new TrackingItemStackRenderState();
        TrackingItemStackRenderState right = new TrackingItemStackRenderState();
        resolver.updateForTopItem(left, sourceView(root, data.left().source(), foil),
                                  ItemDisplayContext.GUI, level, owner, seed);
        resolver.updateForTopItem(right, sourceView(root, data.right().source(), foil),
                                  ItemDisplayContext.GUI, level, owner, seed);
        LayerRange leftRange = wholeSource(left, QuadClipper.Side.RIGHT);
        LayerRange rightRange = wholeSource(right, QuadClipper.Side.LEFT);
        boolean drawable = drawable(left, leftRange) && drawable(right, rightRange);
        return new GuiPreparation(left, right, drawable,
                drawable && clipAtomically(left, leftRange, right, rightRange));
    }

    private static LayerRange wholeSource(ItemStackRenderState state, QuadClipper.Side side) {
        return new LayerRange(0, ((ItemStackRenderStateAccessor) (Object) state)
                .mismatchedleggings$getActiveLayerCount(), side);
    }

    public record GuiPreparation(
            TrackingItemStackRenderState left,
            TrackingItemStackRenderState right,
            boolean drawable,
            boolean clipped) {
        public MixedLeggingsGuiRenderState compose() {
            if (!clipped) {
                applyOverlappingFallback(left, wholeSource(left, QuadClipper.Side.RIGHT));
                applyOverlappingFallback(right, wholeSource(right, QuadClipper.Side.LEFT));
            }
            return new MixedLeggingsGuiRenderState(left, right, clipped);
        }
    }

    public static ItemStack sourceView(ItemStack source, boolean foil) {
        ItemStack view = source.copy();
        view.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, foil);
        return view;
    }

    public static ItemStack sourceView(ItemStack root, ItemStack source, boolean foil) {
        ItemStack view = NeoVitaeHellforgedService.INSTANCE.sourceView(root, source);
        view.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, foil);
        return view;
    }

    private static LayerRange appendSource(
            ItemStackRenderState output,
            ItemStack source,
            ItemModelResolver resolver,
            ItemDisplayContext displayContext,
            @Nullable Level level,
            @Nullable ItemOwner owner,
            int seed,
            QuadClipper.Side side) {
        ItemStackRenderStateAccessor state = (ItemStackRenderStateAccessor) (Object) output;
        int firstLayer = state.mismatchedleggings$getActiveLayerCount();
        resolver.appendItemLayers(output, source, displayContext, level, owner, seed);
        return new LayerRange(
                firstLayer,
                state.mismatchedleggings$getActiveLayerCount(),
                side);
    }

    private static boolean drawable(ItemStackRenderState output, LayerRange range) {
        var layers = ((ItemStackRenderStateAccessor) (Object) output).mismatchedleggings$getLayers();
        for (int index = range.firstLayer(); index < range.lastLayer(); index++) {
            var layer = layers[index];
            var fields = (LayerRenderStateAccessor) (Object) layer;
            if (!fields.mismatchedleggings$getQuads().isEmpty() || fields.mismatchedleggings$getSpecialRenderer() != null
                    || (layer instanceof LayerGeometryExtension extension && extension.mismatchedleggings$hasMeshGeometry())) {
                return true;
            }
        }
        return false;
    }

    private static boolean clipAtomically(
            ItemStackRenderState leftOutput, LayerRange left,
            ItemStackRenderState rightOutput, LayerRange right) {
        List<LayerPlan> plans = new ArrayList<>(left.size() + right.size());
        if (!planRange(leftOutput, left, plans) || !planRange(rightOutput, right, plans)) {
            return false;
        }

        // Planning both sources first keeps fallback from mixing clipped and untouched geometry.
        for (LayerPlan plan : plans) {
            List<BakedQuad> quads = plan.layer().prepareQuadList();
            quads.clear();
            quads.addAll(plan.quads());
            plan.layer().setExtents(plan.extents());
            plan.extension().commit().run();
            if (plan.extension().animated()) {
                plan.output().setAnimated();
            }
        }

        ((ItemStackRenderStateAccessor) (Object) leftOutput).mismatchedleggings$setCachedModelBoundingBox(null);
        ((ItemStackRenderStateAccessor) (Object) rightOutput).mismatchedleggings$setCachedModelBoundingBox(null);
        return true;
    }

    private static boolean planRange(
            ItemStackRenderState output, LayerRange range, List<LayerPlan> plans) {
        ItemStackRenderStateAccessor state = (ItemStackRenderStateAccessor) (Object) output;
        for (int index = range.firstLayer(); index < range.lastLayer(); index++) {
            ItemStackRenderState.LayerRenderState layer = state.mismatchedleggings$getLayers()[index];
            LayerRenderStateAccessor accessor = (LayerRenderStateAccessor) (Object) layer;
            if (accessor.mismatchedleggings$getSpecialRenderer() != null) {
                return false;
            }

            List<BakedQuad> replacement = new ArrayList<>(accessor.mismatchedleggings$getQuads().size());
            for (BakedQuad quad : accessor.mismatchedleggings$getQuads()) {
                BakedQuadClipper.Result result = BakedQuadClipper.clip(
                        quad,
                        accessor.mismatchedleggings$getLocalTransform(),
                        range.side(),
                        BakedQuadClipper.ExtensionMetadata.NONE);
                switch (result.decision()) {
                    case KEEP, SPLIT -> replacement.addAll(result.quads());
                    case DROP -> {
                    }
                    case INCOMPATIBLE -> {
                        return false;
                    }
                }
            }

            LayerGeometryExtension.Plan extension = layer instanceof LayerGeometryExtension metadata
                                                    ? metadata.mismatchedleggings$planGeometry(accessor.mismatchedleggings$getLocalTransform(),
                                                                                            range.side())
                                                    : LayerGeometryExtension.Plan.NONE;
            if (!extension.compatible()) {
                return false;
            }

            plans.add(new LayerPlan(output, layer, List.copyOf(replacement), extents(replacement), extension));
        }
        return true;
    }

    private static Supplier<Vector3fc[]> extents(List<BakedQuad> quads) {
        if (quads.isEmpty()) {
            return ItemStackRenderState.LayerRenderState.NO_EXTENTS_SUPPLIER;
        }

        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        float maxZ = Float.NEGATIVE_INFINITY;
        for (BakedQuad quad : quads) {
            for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
                Vector3fc position = quad.position(vertex);
                minX = Math.min(minX, position.x());
                minY = Math.min(minY, position.y());
                minZ = Math.min(minZ, position.z());
                maxX = Math.max(maxX, position.x());
                maxY = Math.max(maxY, position.y());
                maxZ = Math.max(maxZ, position.z());
            }
        }

        Vector3fc[] result = {
                new Vector3f(minX, minY, minZ),
                new Vector3f(minX, minY, maxZ),
                new Vector3f(minX, maxY, minZ),
                new Vector3f(minX, maxY, maxZ),
                new Vector3f(maxX, minY, minZ),
                new Vector3f(maxX, minY, maxZ),
                new Vector3f(maxX, maxY, minZ),
                new Vector3f(maxX, maxY, maxZ)
        };
        return () -> result;
    }

    private static void applyOverlappingFallback(ItemStackRenderState output, LayerRange range) {
        ItemStackRenderStateAccessor state = (ItemStackRenderStateAccessor) (Object) output;
        // Rotate complete sources about the same item center, without shrinking or separating them.
        float angle = range.side() == QuadClipper.Side.LEFT ? FALLBACK_ANGLE : -FALLBACK_ANGLE;
        Matrix4f sideTransform = new Matrix4f().translation(0.5F, 0.5F, 0.5F)
                                               .rotateY(angle).translate(-0.5F, -0.5F, -0.5F);

        for (int index = range.firstLayer(); index < range.lastLayer(); index++) {
            ItemStackRenderState.LayerRenderState layer = state.mismatchedleggings$getLayers()[index];
            Matrix4f localTransform = ((LayerRenderStateAccessor) (Object) layer)
                    .mismatchedleggings$getLocalTransform();
            localTransform.set(new Matrix4f(sideTransform).mul(localTransform));
        }
    }

    private record LayerRange(
            int firstLayer,
            int lastLayer,
            QuadClipper.Side side) {
        int size() {
            return lastLayer - firstLayer;
        }
    }

    private record LayerPlan(
            ItemStackRenderState output,
            ItemStackRenderState.LayerRenderState layer,
            List<BakedQuad> quads,
            Supplier<Vector3fc[]> extents,
            LayerGeometryExtension.Plan extension) {
    }
}
