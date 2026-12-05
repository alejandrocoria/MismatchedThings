package games.alejandrocoria.mismatchedhelmets.client.compatibility.oritech;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.ArrayList;
import java.util.List;

/** Buffers the single supported native armor pass before the pair is submitted. */
final class ExoGeometryBuffer extends SubmitNodeStorage {
    private final RenderType expectedMaterial;
    private final List<SubmitNodeCollection> collections = new ArrayList<>();
    private Node node;
    private boolean unexpectedOrder;
    private boolean rejected;

    ExoGeometryBuffer(RenderType expectedMaterial) {
        this.expectedMaterial = expectedMaterial;
    }

    @Override
    public SubmitNodeCollection order(int order) {
        unexpectedOrder |= order != 0;
        var collection = new SubmitNodeCollection(this) {
            @Override
            public void submitCustomGeometry(PoseStack pose, RenderType type, SubmitNodeCollector.CustomGeometryRenderer renderer) {
                if (type != expectedMaterial || renderer == null || node != null) {
                    rejected = true;
                    throw new IllegalArgumentException("Unsupported Oritech armor geometry/material pass");
                }
                node = new Node(pose.last().copy(), type, renderer);
            }
        };
        collections.add(collection);
        return collection;
    }

    boolean valid() {
        return !rejected && !unexpectedOrder && node != null && collections.stream().noneMatch(SubmitNodeCollection::wasUsed);
    }

    void flush(SubmitNodeCollector destination, ExoHeadGeometry geometry, Boolean left) {
        if (!valid()) {
            throw new IllegalStateException("Oritech geometry requires successful preflight");
        }
        var draw = node;
        var pose = new PoseStack();
        pose.last().set(draw.pose());
        destination.order(0).submitCustomGeometry(pose, draw.type(), (drawPose, vertices) -> {
            if (left == null) {
                draw.renderer().render(drawPose, vertices);
            } else {
                geometry.render(left, () -> draw.renderer().render(drawPose, vertices));
            }
        });
    }

    private record Node(PoseStack.Pose pose, RenderType type, SubmitNodeCollector.CustomGeometryRenderer renderer) {
    }
}
