package games.alejandrocoria.mismatchedhelmets.client.compatibility.betterend;

import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.mismatchedhelmets.client.render.HelmetEquipmentSource;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.impl.client.rendering.ArmorRendererRegistryImpl;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/** Captures the known Better End HEAD renderer on the render thread. */
public final class CrystaliteHelmetEquipmentSource implements HelmetEquipmentSource {
    private static final Identifier ITEM = Identifier.parse("betterend:crystalite_helmet");
    private static final String RENDERER = "org.betterx.betterend.item.model.CrystaliteArmorRenderer";
    private static final String MODEL = "org.betterx.betterend.item.model.CrystaliteHelmetModel";
    private ArmorRenderer owner;
    private HumanoidModel<HumanoidRenderState> geometry;
    private boolean reportedFailure;

    @Override
    public Result capture(ItemStack source, HumanoidModel<?> parent, HumanoidRenderState state, boolean foil,
                          PoseStack pose, SubmitNodeCollector buffer, int light, int outline) {
        if (!ITEM.equals(BuiltInRegistries.ITEM.getKey(source.getItem()))) {
            return Result.STANDARD;
        }

        try {
            var renderer = ArmorRendererRegistryImpl.get(source.getItem());
            if (renderer == null || !RENDERER.equals(renderer.getClass().getName())) {
                return Result.UNSUPPORTED;
            }
            if (owner != renderer) {
                geometry = null;
                owner = renderer;
                geometry = bake(renderer);
            }
            if (geometry == null) {
                return Result.UNSUPPORTED;
            }

            var probe = observe(renderer, source, state, pose, parent, light);
            if (probe.layers.isEmpty() && (!parent.root().visible || !parent.head.visible)) {
                return Result.HIDDEN;
            }
            if (probe.layers.size() != 2 || probe.layers.get(0).type() == probe.layers.get(1).type()
                    || !probe.layers.get(0).pose().pose().equals(probe.layers.get(1).pose().pose())) {
                throw new IllegalArgumentException("Unexpected Crystalite helmet layers");
            }

            for (var layer : probe.layers) {
                submit(state, buffer, layer.pose(), layer.type(), light, outline);
            }
            if (foil) {
                submit(state, buffer, probe.layers.getFirst().pose(), RenderTypes.armorEntityGlint(), light, outline);
            }
            return Result.CAPTURED;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            if (!reportedFailure) {
                reportedFailure = true;
                HelmetsContent.LOG.warn("Cannot capture the Better End Crystalite helmet renderer; using mixed helmet fallback", failure);
            }
            return Result.UNSUPPORTED;
        }
    }

    @Override
    public void clear() {
        owner = null;
        geometry = null;
    }

    private static HumanoidModel<HumanoidRenderState> bake(ArmorRenderer renderer) throws ReflectiveOperationException {
        var type = Class.forName(MODEL, true, renderer.getClass().getClassLoader());
        var factory = type.getMethod("createModel", EntityModelSet.class);
        if (!Modifier.isStatic(factory.getModifiers()) || !HumanoidModel.class.isAssignableFrom(factory.getReturnType())) {
            throw new IllegalArgumentException("Unexpected Crystalite helmet factory");
        }
        if (!(factory.invoke(null, (Object) null) instanceof HumanoidModel<?> model) || model.getClass() != type) {
            throw new IllegalArgumentException("Unexpected Crystalite helmet model");
        }
        var hat = model.head.getChild("hat");
        if (hat.isEmpty() || model.root().getAllParts().stream().anyMatch(part -> part != hat && !part.isEmpty())) {
            throw new IllegalArgumentException("Unexpected geometry outside the Crystalite helmet attachment");
        }

        model.root().loadPose(PartPose.ZERO);
        model.head.setInitialPose(PartPose.ZERO);
        model.head.resetPose();
        hat.setInitialPose(PartPose.ZERO);
        hat.resetPose();
        return new HumanoidModel<>(model.root()) {
            @Override
            public void setupAnim(HumanoidRenderState state) {
                // The captured native pose already contains the wearer's root, head and hat transforms.
            }
        };
    }

    @SuppressWarnings("unchecked")
    private static NativeSubmissions observe(ArmorRenderer renderer, ItemStack source, HumanoidRenderState state,
                                             PoseStack pose, HumanoidModel<?> parent, int light) {
        var probe = new NativeSubmissions();
        renderer.render(copyPose(pose.last()), probe, source.copy(), state, EquipmentSlot.HEAD, light,
                (HumanoidModel<HumanoidRenderState>) parent);
        if (probe.collection.wasUsed()) {
            throw new IllegalArgumentException("Unexpected Crystalite helmet submission");
        }
        return probe;
    }

    private void submit(HumanoidRenderState state, SubmitNodeCollector buffer, PoseStack.Pose pose, RenderType type,
                        int light, int outline) {
        buffer.submitModel(geometry, state, copyPose(pose), type, light, OverlayTexture.NO_OVERLAY, -1, null, outline, null);
    }

    private static PoseStack copyPose(PoseStack.Pose pose) {
        var copy = new PoseStack();
        copy.last().set(pose);
        return copy;
    }

    private record Layer(PoseStack.Pose pose, RenderType type) {
    }

    private static final class NativeSubmissions extends SubmitNodeStorage {
        private final List<Layer> layers = new ArrayList<>(2);
        private final SubmitNodeCollection collection = new SubmitNodeCollection(this) {
            @Override
            public void submitCustomGeometry(PoseStack pose, RenderType type, SubmitNodeCollector.CustomGeometryRenderer draw) {
                if (layers.size() == 2 || type == null || draw == null) {
                    throw new IllegalArgumentException("Unexpected Crystalite helmet geometry submission");
                }
                layers.add(new Layer(pose.last().copy(), type));
            }
        };

        @Override
        public SubmitNodeCollection order(int order) {
            if (order != 0) {
                throw new IllegalArgumentException("Unexpected Crystalite helmet submission order");
            }
            return collection;
        }
    }
}
