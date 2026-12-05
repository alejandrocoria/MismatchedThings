package games.alejandrocoria.mismatchedhelmets.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Records native equipment passes until the complete pair can be submitted safely. */
final class BufferedHelmetEquipment extends SubmitNodeStorage implements HelmetEquipmentCapture {
    private final boolean hidden;
    private final List<Node<?>> nodes = new ArrayList<>();
    private final List<SubmitNodeCollection> collections = new ArrayList<>();
    private final Map<Model<?>, Model<?>> views = new IdentityHashMap<>();

    BufferedHelmetEquipment() {
        this(false);
    }

    BufferedHelmetEquipment(boolean hidden) {
        this.hidden = hidden;
    }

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

    @Override
    public boolean prepareSplit(boolean left) {
        return prepare(model -> HeadGeometry.splitView(model, left));
    }

    @Override
    public boolean prepareCompleteHead() {
        return prepare(HeadGeometry::completeView);
    }

    private boolean prepare(Function<Model<?>, Model<?>> bind) {
        if (hidden) {
            return true;
        }
        if (nodes.isEmpty() || collections.stream().anyMatch(SubmitNodeCollection::wasUsed)) {
            return false;
        }

        views.clear();
        try {
            for (var node : nodes) {
                views.computeIfAbsent(node.model(), bind);
            }
            return true;
        } catch (IllegalArgumentException unsupported) {
            return false;
        }
    }

    @Override
    public void flush(SubmitNodeCollector destination) {
        for (var node : nodes) {
            flush(node, destination);
        }
    }

    @SuppressWarnings("unchecked")
    private <S> void flush(Node<S> node, SubmitNodeCollector destination) {
        var model = (Model<? super S>) views.get(node.model());
        var pose = new PoseStack();
        pose.last().set(node.pose());
        destination.order(node.order()).submitModel(model, node.state(), pose, node.type(), node.light(),
                node.overlay(), node.color(), node.sprite(), node.outline(), node.crumbling());
    }

    private record Node<S>(int order, Model<? super S> model, S state, PoseStack.Pose pose, RenderType type,
                           int light, int overlay, int color, TextureAtlasSprite sprite,
                           int outline, ModelFeatureRenderer.CrumblingOverlay crumbling) {
    }
}
