package games.alejandrocoria.mismatchedhelmets.client.compatibility.oritech;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.mismatchedhelmets.client.render.HelmetEquipmentCapture;
import games.alejandrocoria.mismatchedhelmets.client.render.HelmetEquipmentSource;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.mixin.compatibility.oritech.render.LevelRenderStateAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/** Captures the optional native Exo HEAD pass for the existing mixed helmet renderer. */
public final class OritechHelmetEquipmentSource implements HelmetEquipmentSource {
    public static final OritechHelmetEquipmentSource INSTANCE = new OritechHelmetEquipmentSource();

    private static final Identifier ITEM = Identifier.parse("oritech:exo_helmet");
    private static final String RENDERER = "rearth.oritech.client.renderers.ExosuitArmorRenderer";
    private static final Map<String, Set<String>> ARMOR_BONES = Map.of(
            "bipedHead", Set.of("armorHead"),
            "bipedBody", Set.of("armorBody"),
            "bipedLeftArm", Set.of("armorLeftArm"),
            "bipedRightArm", Set.of("armorRightArm"),
            "bipedLeftLeg", Set.of("armorLeftLeg", "armorLeftBoot"),
            "bipedRightLeg", Set.of("armorRightLeg", "armorRightBoot"));

    private long generation;
    private boolean warned;
    private BakedGeoModel lastModel;
    private HeadBinding lastBinding;

    private OritechHelmetEquipmentSource() {
    }

    @Override
    public void clear() {
        generation++;
        lastModel = null;
        lastBinding = null;
    }

    public void extract(LivingEntity wearer, HumanoidRenderState target, float partialTick,
                        Supplier<HumanoidRenderState> fresh, Function<HumanoidRenderState, HumanoidModel<?>> rig) {
        var data = MixedHelmetStructure.validData(target.headEquipment).orElse(null);
        if (data == null) {
            return;
        }
        var left = data.left().source();
        var right = data.right().source();
        if (!isExo(left) && !isExo(right)) {
            return;
        }

        boolean foil = target.headEquipment.hasFoil();
        var leftSnapshot = snapshot(left, wearer, target, fresh, rig, partialTick, foil);
        var rightSnapshot = snapshot(right, wearer, target, fresh, rig, partialTick, foil);
        ((OritechRenderState) target).mismatchedhelmets$exoFrame(new Frame(target.headEquipment.copy(), leftSnapshot, rightSnapshot, generation));
    }

    @Override
    public HelmetEquipmentCapture captureCustom(ItemStack source, HumanoidRenderState state, boolean left, PoseStack pose, int outline) {
        if (!isExo(source) || !(state instanceof OritechRenderState attached)) {
            return null;
        }
        var frame = attached.mismatchedhelmets$exoFrame();
        if (frame == null || frame.generation() != generation || !ItemStack.matches(frame.root(), state.headEquipment)) {
            return null;
        }

        var snapshot = left ? frame.left() : frame.right();
        if (snapshot == null || !ItemStack.matches(snapshot.source(), source)) {
            return null;
        }
        return new Capture(snapshot, pose.last().copy(), outline, frame.generation());
    }

    @Override
    public Result capture(ItemStack source, HumanoidModel<?> parent, HumanoidRenderState state, boolean foil,
                          PoseStack pose, SubmitNodeCollector buffer, int light, int outline) {
        return isExo(source) ? Result.UNSUPPORTED : Result.STANDARD;
    }

    private static boolean isExo(ItemStack stack) {
        return ITEM.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private Snapshot snapshot(ItemStack source, LivingEntity wearer, HumanoidRenderState target, Supplier<HumanoidRenderState> fresh,
                              Function<HumanoidRenderState, HumanoidModel<?>> rig, float partialTick, boolean foil) {
        if (!isExo(source)) {
            return null;
        }
        try {
            var state = fresh.get();
            if (state == target || !(state instanceof GeoRenderState geoState)) {
                throw new IllegalArgumentException("Exo helmet requires a fresh GeckoLib render state");
            }
            // Keep the original renderer's humanoid rig and pose for this actual wearer.
            var frozen = ExoPose.freeze(rig.apply(state), state);
            var stack = source.copy();
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, foil);
            GeoArmorRenderer renderer = GeoRenderProvider.of(stack).getGeoArmorRenderer(stack, EquipmentSlot.HEAD);
            if (renderer == null || !RENDERER.equals(renderer.getClass().getName()) || !renderer.getRenderLayers().isEmpty()) {
                throw new IllegalArgumentException("Unsupported Oritech helmet renderer or layers");
            }
            var data = new GeoArmorRenderer.RenderData(stack, EquipmentSlot.HEAD, wearer, frozen);
            renderer.fillRenderState((GeoAnimatable) stack.getItem(), data, geoState, partialTick);
            var head = GeoArmorRenderer.ArmorSegment.HEAD;
            if (!renderer.getSegmentsForSlot(state, EquipmentSlot.HEAD).equals(List.of(head))
                    || !"armorHead".equals(renderer.getBoneNameForSegment(state, head))) {
                throw new IllegalArgumentException("Unsupported Oritech helmet segment");
            }
            var model = renderer.getGeoModel();
            var baked = model.getBakedModel(model.getModelResource(geoState));
            var binding = binding(baked);
            return binding == null ? null : new Snapshot(source, state, renderer, binding);
        } catch (RuntimeException | LinkageError failure) {
            warn(failure);
            return null;
        }
    }

    private HeadBinding binding(BakedGeoModel baked) {
        if (baked == lastModel) {
            return lastBinding;
        }
        lastModel = baked;
        lastBinding = null;
        var bone = baked.getBone("armorHead").orElse(null);
        if (baked.isMissingno() || !(bone instanceof CuboidGeoBone head)
                || head.parent() == null || !"bipedHead".equals(head.parent().name())
                || head.children().length != 0 || !hasExpectedArmorRoots(baked)
                || Arrays.stream(head.cubes).noneMatch(cube -> Arrays.stream(cube.quads()).anyMatch(Objects::nonNull))) {
            warn(new IllegalArgumentException("Unrecognized geometry for the complete Exo helmet"));
            return null;
        }
        try {
            lastBinding = new HeadBinding(new ExoHeadGeometry(head));
        } catch (IllegalArgumentException unsupported) {
            warn(unsupported);
            lastBinding = new HeadBinding(null);
        }
        return lastBinding;
    }

    private static boolean hasExpectedArmorRoots(BakedGeoModel baked) {
        for (var root : baked.topLevelBones()) {
            var allowed = ARMOR_BONES.get(root.name());
            if (!(root instanceof CuboidGeoBone biped) || biped.cubes.length != 0 || allowed == null) {
                return false;
            }
            for (var child : root.children()) {
                if (!allowed.contains(child.name())) {
                    return false;
                }
            }
        }
        return true;
    }

    private void warn(Throwable failure) {
        if (!warned) {
            warned = true;
            HelmetsContent.LOG.warn("Cannot render the expected Oritech Exo helmet geometry; using the mixed helmet fallback", failure);
        }
    }

    public record Frame(ItemStack root, Snapshot left, Snapshot right, long generation) {
    }

    private record HeadBinding(ExoHeadGeometry split) {
    }

    @SuppressWarnings("rawtypes")
    private record Snapshot(ItemStack source, HumanoidRenderState state, GeoArmorRenderer renderer, HeadBinding binding) {
    }

    private final class Capture implements HelmetEquipmentCapture {
        private final Snapshot snapshot;
        private final PoseStack.Pose pose;
        private final int outline;
        private final long capturedGeneration;
        private ExoGeometryBuffer prepared;
        private Boolean side;

        Capture(Snapshot snapshot, PoseStack.Pose pose, int outline, long capturedGeneration) {
            this.snapshot = snapshot;
            this.pose = pose;
            this.outline = outline;
            this.capturedGeneration = capturedGeneration;
        }

        @Override
        public boolean prepareSplit(boolean left) {
            return prepare(left);
        }

        @Override
        public boolean prepareCompleteHead() {
            return prepare(null);
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        private boolean prepare(Boolean left) {
            prepared = null;
            if (capturedGeneration != generation || (left != null && snapshot.binding().split() == null)) {
                return false;
            }
            try {
                var state = snapshot.state();
                state.outlineColor = outline;
                var renderer = snapshot.renderer();
                var material = renderer.getRenderType(state, renderer.getTextureLocation((GeoRenderState) state));
                var buffer = new ExoGeometryBuffer(material);
                var stack = new PoseStack();
                stack.last().set(pose);
                var camera = ((LevelRenderStateAccessor) Minecraft.getInstance().levelRenderer).mismatchedhelmets$levelState().cameraRenderState;
                renderer.performRenderPass((GeoRenderState) state, stack, buffer, camera, List.of());
                if (!buffer.valid()) {
                    throw new IllegalArgumentException("Unsupported Oritech helmet geometry submission");
                }
                prepared = buffer;
                side = left;
                return true;
            } catch (RuntimeException | LinkageError failure) {
                warn(failure);
                return false;
            }
        }

        @Override
        public void flush(SubmitNodeCollector destination) {
            if (capturedGeneration == generation && prepared != null) {
                prepared.flush(destination, snapshot.binding().split(), side);
            }
        }
    }
}
