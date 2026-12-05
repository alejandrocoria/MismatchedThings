package games.alejandrocoria.mismatchedhelmets.client.compatibility.oritech;

import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;

/** Clipped baked quads. The draw scope uses them with GeckoLib's original matrices and material. */
public final class ExoHeadGeometry {
    private static final ThreadLocal<Map<GeoQuad, GeoQuad>> ACTIVE = new ThreadLocal<>();

    private final Map<GeoQuad, GeoQuad> left = new IdentityHashMap<>();
    private final Map<GeoQuad, GeoQuad> right = new IdentityHashMap<>();

    ExoHeadGeometry(CuboidGeoBone head) {
        if (head.pivotX() != 0 || head.parent().pivotX() != 0 || head.children().length != 0
                || head.baseRotX() != 0 || head.baseRotY() != 0 || head.baseRotZ() != 0
                || head.parent().baseRotX() != 0 || head.parent().baseRotY() != 0 || head.parent().baseRotZ() != 0) {
            throw new IllegalArgumentException("Exo head cannot be clipped at the local center plane");
        }
        for (var cube : head.cubes) {
            if (cube.rotation().lengthSqr() != 0) {
                throw new IllegalArgumentException("Exo head has a rotated cube");
            }
            for (var quad : cube.quads()) {
                if (quad != null) {
                    // GeckoLib flips X in the armor pass, so local negative X is the wearer's left.
                    putClipped(left, quad, -1);
                    putClipped(right, quad, 1);
                }
            }
        }
        if (left.isEmpty() || right.isEmpty()) {
            throw new IllegalArgumentException("Exo head has no geometry on one side");
        }
    }

    void render(boolean useLeft, Runnable draw) {
        var previous = ACTIVE.get();
        ACTIVE.set(useLeft ? left : right);
        try {
            draw.run();
        } finally {
            if (previous == null) {
                ACTIVE.remove();
            } else {
                ACTIVE.set(previous);
            }
        }
    }

    public static boolean emit(GeoQuad quad, Matrix4f matrix, Vector3f normal, VertexConsumer consumer,
                               int light, int overlay, int color) {
        var active = ACTIVE.get();
        if (active == null) {
            return false;
        }
        var clipped = active.get(quad);
        if (clipped != null) {
            ACTIVE.remove();
            try {
                clipped.render(matrix, normal, consumer, light, overlay, color);
            } finally {
                ACTIVE.set(active);
            }
        }
        return true;
    }

    private static void putClipped(Map<GeoQuad, GeoQuad> side, GeoQuad quad, int sign) {
        var vertices = quad.vertices();
        if (vertices.length != 4) {
            throw new IllegalArgumentException("Exo head has a non-quad face");
        }
        var clipped = new ArrayList<GeoVertex>(4);
        var previous = vertices[vertices.length - 1];
        boolean hasInterior = false;
        for (var vertex : vertices) {
            float x = vertex.posX() * sign;
            float previousX = previous.posX() * sign;
            if ((x > 0 && previousX < 0) || (x < 0 && previousX > 0)) {
                float t = previousX / (previousX - x);
                clipped.add(new GeoVertex(0, lerp(previous.posY(), vertex.posY(), t), lerp(previous.posZ(), vertex.posZ(), t),
                        lerp(previous.texU(), vertex.texU(), t), lerp(previous.texV(), vertex.texV(), t)));
            }
            if (x >= 0) {
                clipped.add(vertex);
            }
            hasInterior |= x > 0;
            previous = vertex;
        }
        if (!hasInterior) {
            return;
        }
        if (clipped.size() != 4) {
            throw new IllegalArgumentException("Exo head cut does not preserve quad topology");
        }
        side.put(quad, new GeoQuad(clipped.toArray(GeoVertex[]::new), quad.normalX(), quad.normalY(), quad.normalZ(), quad.direction()));
    }

    private static float lerp(float start, float end, float t) {
        return start + (end - start) * t;
    }
}
