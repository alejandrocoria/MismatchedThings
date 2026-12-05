package games.alejandrocoria.mismatchedhelmets.test;

import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;

public final class ExoHeadCut {
    private static final ThreadLocal<Boolean> SIDE = new ThreadLocal<>();

    private ExoHeadCut() {
    }

    static void capture(Boolean left, Runnable render) {
        SIDE.set(left);
        try {
            render.run();
        } finally {
            SIDE.remove();
        }
    }

    public static boolean emit(GeoQuad quad, Matrix4f matrix, Vector3f normal, VertexConsumer consumer,
                               int light, int overlay, int color) {
        Boolean left = SIDE.get();
        if (left == null) {
            return false;
        }

        // Gecko's armor pass flips X before applying the head pose.
        int sign = left ? -1 : 1;
        var vertices = quad.vertices();
        var clipped = new ArrayList<GeoVertex>(4);
        var previous = vertices[vertices.length - 1];
        for (var current : vertices) {
            boolean inside = current.posX() * sign >= 0;
            if (inside != (previous.posX() * sign >= 0)) {
                float t = previous.posX() / (previous.posX() - current.posX());
                clipped.add(new GeoVertex(0, lerp(previous.posY(), current.posY(), t), lerp(previous.posZ(), current.posZ(), t),
                        lerp(previous.texU(), current.texU(), t), lerp(previous.texV(), current.texV(), t)));
            }
            if (inside) {
                clipped.add(current);
            }
            previous = current;
        }
        if (clipped.isEmpty()) {
            return true;
        }
        if (clipped.size() != 4) {
            throw new IllegalArgumentException("Exo spike expects an axis-aligned quad cut");
        }

        var clippedQuad = new GeoQuad(clipped.toArray(GeoVertex[]::new), quad.normalX(), quad.normalY(), quad.normalZ(), quad.direction());
        SIDE.remove();
        try {
            clippedQuad.render(matrix, normal, consumer, light, overlay, color);
        } finally {
            SIDE.set(left);
        }
        return true;
    }

    private static float lerp(float first, float second, float fraction) {
        return first + (second - first) * fraction;
    }
}
