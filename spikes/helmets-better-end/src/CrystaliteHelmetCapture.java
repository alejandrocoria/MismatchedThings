package games.alejandrocoria.helmetspike;

import com.mojang.blaze3d.vertex.PoseStack;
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

import java.util.ArrayList;
import java.util.List;

public final class CrystaliteHelmetCapture {
    private static final Identifier ITEM = Identifier.parse("betterend:crystalite_helmet");
    private static final String RENDERER = "org.betterx.betterend.item.model.CrystaliteArmorRenderer";
    private static final String MODEL = "org.betterx.betterend.item.model.CrystaliteHelmetModel";
    private static HumanoidModel<?> parent;
    private static HumanoidModel<HumanoidRenderState> geometry;
    private static ArmorRenderer geometryOwner;
    public static boolean rejectForTest;

    private CrystaliteHelmetCapture() {
    }

    public static boolean isCrystalite(ItemStack source) {
        return ITEM.equals(BuiltInRegistries.ITEM.getKey(source.getItem()));
    }

    public static void withParent(HumanoidModel<?> posedParent, Runnable action) {
        var previous = parent;
        parent = posedParent;
        try {
            action.run();
        } finally {
            parent = previous;
        }
    }

    public static void submit(ItemStack source, HumanoidRenderState state, PoseStack pose, SubmitNodeCollector target,
                              int light, int outline) {
        if (rejectForTest || parent == null) {
            return;
        }
        var owner = ArmorRendererRegistryImpl.get(source.getItem());
        if (owner == null || !RENDERER.equals(owner.getClass().getName())) {
            return;
        }
        try {
            if (geometryOwner != owner) {
                geometry = bake(owner);
                geometryOwner = owner;
            }
            var layers = nativeLayers(owner, source, state, pose, parent, light);
            for (var layer : layers) {
                var attachmentPose = copy(layer.pose());
                target.submitModel(geometry, state, attachmentPose, layer.type(), light,
                        OverlayTexture.NO_OVERLAY, -1, null, outline, null);
            }
            if (!layers.isEmpty() && source.hasFoil()) {
                target.submitModel(geometry, state, copy(layers.getFirst().pose()), RenderTypes.armorEntityGlint(),
                        light, OverlayTexture.NO_OVERLAY, -1, null, outline, null);
            }
        } catch (ReflectiveOperationException | IllegalArgumentException failure) {
            throw new IllegalStateException("Crystalite spike capture failed", failure);
        }
    }

    private static HumanoidModel<HumanoidRenderState> bake(ArmorRenderer owner) throws ReflectiveOperationException {
        var type = Class.forName(MODEL, true, owner.getClass().getClassLoader());
        var nativeGeometry = (HumanoidModel<?>) type.getMethod("createModel", EntityModelSet.class)
                                                    .invoke(null, (Object) null);
        var hat = nativeGeometry.head.getChild("hat");
        if (hat.isEmpty() || !nativeGeometry.head.isEmpty() || !nativeGeometry.root().isEmpty()
                || nativeGeometry.root().getAllParts().stream().anyMatch(part -> part != hat && !part.isEmpty())) {
            throw new IllegalArgumentException("Unexpected Crystalite helmet geometry");
        }
        nativeGeometry.root().loadPose(PartPose.ZERO);
        nativeGeometry.head.setInitialPose(PartPose.ZERO);
        nativeGeometry.head.resetPose();
        hat.setInitialPose(PartPose.ZERO);
        hat.resetPose();
        return new HumanoidModel<>(nativeGeometry.root()) {
            @Override
            public void setupAnim(HumanoidRenderState state) {
                // The native submissions already include the live parent pose.
            }
        };
    }

    @SuppressWarnings("unchecked")
    public static List<Layer> nativeLayers(ArmorRenderer owner, ItemStack source, HumanoidRenderState state,
                                           PoseStack pose, HumanoidModel<?> rig, int light) {
        var probe = new Capture();
        owner.render(copy(pose.last()), probe, source.copy(), state, EquipmentSlot.HEAD, light,
                (HumanoidModel<HumanoidRenderState>) rig);
        if (probe.layers.isEmpty() && (!rig.root().visible || !rig.head.visible)) {
            return List.of();
        }
        if (probe.layers.size() != 2 || probe.layers.get(0).type() == probe.layers.get(1).type()
                || !probe.layers.get(0).pose().pose().equals(probe.layers.get(1).pose().pose())
                || probe.collections.stream().anyMatch(SubmitNodeCollection::wasUsed)) {
            throw new IllegalArgumentException("Unexpected native Crystalite helmet submissions");
        }
        return List.copyOf(probe.layers);
    }

    private static PoseStack copy(PoseStack.Pose source) {
        var copy = new PoseStack();
        copy.last().set(source);
        return copy;
    }

    public record Layer(PoseStack.Pose pose, RenderType type, SubmitNodeCollector.CustomGeometryRenderer draw) {
    }

    private static final class Capture extends SubmitNodeStorage {
        final List<Layer> layers = new ArrayList<>();
        final List<SubmitNodeCollection> collections = new ArrayList<>();

        @Override
        public SubmitNodeCollection order(int order) {
            if (order != 0) {
                throw new IllegalArgumentException("Unexpected native Crystalite submission order");
            }
            var collection = new SubmitNodeCollection(this) {
                @Override
                public void submitCustomGeometry(PoseStack pose, RenderType type, SubmitNodeCollector.CustomGeometryRenderer draw) {
                    layers.add(new Layer(pose.last().copy(), type, draw));
                }
            };
            collections.add(collection);
            return collection;
        }
    }
}
