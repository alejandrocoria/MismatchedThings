package games.alejandrocoria.helmetprobe.client;

import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.helmetprobe.ProbeData;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class HeadRenderer {
    public static EquipmentLayerRenderer nativeRenderer;
    public static int splits;
    public static int owners;
    public static int neutrals;

    private HeadRenderer() {}

    public static <S> void render(EquipmentLayerRenderer renderer, Model<? super S> model, S state,
                                 EquipmentClientInfo.LayerType layer, ItemStack root, PoseStack pose,
                                 SubmitNodeCollector destination, int light, int outline) {
        nativeRenderer = renderer;
        var data = root.get(ProbeData.TYPE);
        if (data == null) { return; }
        var left = capture(renderer, model, state, layer, data.left(), root.hasFoil(), pose, light, outline);
        var right = capture(renderer, model, state, layer, data.right(), root.hasFoil(), pose, light, outline);
        if (left.prepare(true) && right.prepare(false)) {
            splits++;
            left.flush(destination);
            right.flush(destination);
        } else if (left.full()) {
            owners++;
            left.flush(destination);
        } else {
            neutrals++;
            var neutral = new ItemStack(root.getItem());
            neutral.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, root.hasFoil());
            renderer.renderLayers(layer, ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.parse("helmet_probe:neutral")),
                    model, state, neutral, pose, destination, light, outline);
        }
    }

    private static <S> Capture capture(EquipmentLayerRenderer renderer, Model<? super S> model, S state,
                                       EquipmentClientInfo.LayerType layer, ItemStack source, boolean foil,
                                       PoseStack pose, int light, int outline) {
        var result = new Capture();
        var equippable = source.get(DataComponents.EQUIPPABLE);
        if (equippable == null || equippable.assetId().isEmpty()) { return result; }
        source.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, foil);
        renderer.renderLayers(layer, equippable.assetId().orElseThrow(), model, state, source, pose, result, light, outline);
        return result;
    }

    /** Same native deferred-model capture boundary used by current Leggings. */
    public static final class Capture extends SubmitNodeStorage {
        public final List<Node<?>> nodes = new ArrayList<>();
        private final List<SubmitNodeCollection> collections = new ArrayList<>();
        private final Map<Model<?>, Model<?>> views = new IdentityHashMap<>();

        @Override
        public SubmitNodeCollection order(int order) {
            var collection = new SubmitNodeCollection(this) {
                @Override
                public <S> void submitModel(Model<? super S> model, S state, PoseStack pose, RenderType type,
                                            int light, int overlay, int color, TextureAtlasSprite sprite,
                                            int outline, ModelFeatureRenderer.CrumblingOverlay crumbling) {
                    nodes.add(new Node<>(order, model, state, pose.last().copy(), type, light, overlay, color, sprite, outline, crumbling));
                }
            };
            collections.add(collection);
            return collection;
        }

        private boolean prepare(boolean left) {
            if (nodes.isEmpty() || collections.stream().anyMatch(SubmitNodeCollection::wasUsed)) { return false; }
            try {
                for (var node : nodes) { views.computeIfAbsent(node.model(), model -> HeadGeometry.view(model, left)); }
                return true;
            } catch (IllegalArgumentException unsupported) {
                return false;
            }
        }

        private boolean full() {
            if (nodes.isEmpty() || collections.stream().anyMatch(SubmitNodeCollection::wasUsed)
                    || nodes.stream().anyMatch(node -> !(node.model() instanceof HumanoidModel<?>))) { return false; }
            views.clear();
            nodes.forEach(node -> views.put(node.model(), node.model()));
            return true;
        }

        private void flush(SubmitNodeCollector destination) {
            nodes.forEach(node -> flush(node, destination));
        }

        @SuppressWarnings("unchecked")
        private <S> void flush(Node<S> node, SubmitNodeCollector destination) {
            Model<? super S> view = (Model<? super S>) views.get(node.model());
            var pose = new PoseStack();
            pose.last().set(node.pose());
            destination.order(node.order()).submitModel(view, node.state(), pose, node.type(), node.light(), node.overlay(),
                    node.color(), node.sprite(), node.outline(), node.crumbling());
        }
    }

    public record Node<S>(int order, Model<? super S> model, S state, PoseStack.Pose pose, RenderType type,
                          int light, int overlay, int color, TextureAtlasSprite sprite,
                          int outline, ModelFeatureRenderer.CrumblingOverlay crumbling) {}
}
