package games.alejandrocoria.mismatchedhelmets.client.render;

import games.alejandrocoria.mismatchedhelmets.mixin.client.ModelPartAccessor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Head-local reference geometry. Animated poses belong to a submitted view, not the cache. */
public final class HeadGeometry {
    private static final int CACHE_LIMIT = 128;
    private static final float SEAM_EPSILON = 0.00001F;
    private static final LinkedHashMap<ModelPart, EnumMap<Side, Template>> CACHE = new LinkedHashMap<>(16, 0.75F, true);
    private static final ModelPart.Cube NEUTRAL_CUBE = new ModelPart.Cube(0, 0, -4, -8, -4, 8, 8, 8,
            0.5F, 0.5F, 0.5F, false, 64, 32, EnumSet.allOf(Direction.class));

    private HeadGeometry() {
    }

    public static void clear() {
        CACHE.clear();
    }

    public static <S> Model<S> splitView(Model<? super S> source, boolean left) {
        return view(source, left ? Side.LEFT : Side.RIGHT);
    }

    static <S> Model<S> completeView(Model<? super S> source) {
        return view(source, Side.FULL);
    }

    static <S> Model<S> neutralView(HumanoidModel<? super S> source) {
        var head = new ModelPart(List.of(NEUTRAL_CUBE), Map.of());
        return new HeadView<>(source, head, List.of(new Binding(source.head, head)));
    }

    private static <S> Model<S> view(Model<? super S> source, Side side) {
        if (!(source instanceof HumanoidModel<?> humanoid) || !source.root().isEmpty()) {
            throw new IllegalArgumentException("Unsupported head model root");
        }

        var head = humanoid.head;
        var templates = CACHE.computeIfAbsent(head, ignored -> new EnumMap<>(Side.class));
        if (CACHE.size() > CACHE_LIMIT) {
            CACHE.pollFirstEntry();
        }
        var template = templates.computeIfAbsent(side, key -> build(head, new Matrix4f(), key));
        if (!template.drawable()) {
            throw new IllegalArgumentException("Empty helmet geometry");
        }
        var bindings = new ArrayList<Binding>();
        var owned = bind(template, head, bindings);
        return new HeadView<>(source, owned, List.copyOf(bindings));
    }

    private static Template build(ModelPart source, Matrix4f reference, Side side) {
        if (!reference.isFinite() || Math.abs(reference.determinant()) < 0.00000001F) {
            throw new IllegalArgumentException("Unsupported head reference transform");
        }

        var part = (ModelPartAccessor) (Object) source;
        var cubes = new ArrayList<ModelPart.Cube>();
        for (var cube : part.mismatchedhelmets$cubes()) {
            if (side == Side.FULL) {
                validate(cube);
                cubes.add(cube);
            } else {
                clip(cube, reference, side == Side.LEFT, cubes);
            }
        }

        Map<String, Template> children = new LinkedHashMap<>();
        part.mismatchedhelmets$children().forEach((name, child) -> {
            // Child transforms use model units, like the cube vertices. The seam ignores the head's pose.
            var initial = child.getInitialPose();
            var transform = new Matrix4f(reference).translate(initial.x(), initial.y(), initial.z())
                    .rotateZYX(initial.zRot(), initial.yRot(), initial.xRot())
                    .scale(initial.xScale(), initial.yScale(), initial.zScale());
            children.put(name, build(child, transform, side));
        });

        boolean drawable = !cubes.isEmpty() || children.values().stream().anyMatch(Template::drawable);
        return new Template(List.copyOf(cubes), Collections.unmodifiableMap(children), drawable);
    }

    private static ModelPart bind(Template template, ModelPart source, List<Binding> bindings) {
        Map<String, ModelPart> children = new LinkedHashMap<>();
        template.children().forEach((name, child) -> children.put(name, bind(child, source.getChild(name), bindings)));
        var owned = new ModelPart(template.cubes(), children);
        bindings.add(new Binding(source, owned));
        return owned;
    }

    private static void clip(ModelPart.Cube cube, Matrix4f reference, boolean left, List<ModelPart.Cube> clipped) {
        if (cube.getClass() != ModelPart.Cube.class) {
            throw new IllegalArgumentException("Unsupported custom cube compiler");
        }

        for (var face : cube.polygons) {
            var vertices = face.vertices();
            if (vertices.length != 4 || !face.normal().isFinite()) {
                throw new IllegalArgumentException("Unsupported helmet face");
            }
            var distances = new float[vertices.length];
            boolean onSeam = true;
            for (int index = 0; index < vertices.length; index++) {
                distances[index] = distance(vertices[index], reference);
                onSeam &= distances[index] == 0;
            }
            if (onSeam && !left) {
                continue;
            }

            var output = new ArrayList<ModelPart.Vertex>(5);
            int previous = vertices.length - 1;
            for (int current = 0; current < vertices.length; current++) {
                float before = distances[previous];
                float after = distances[current];
                if ((before < 0 && after > 0) || (before > 0 && after < 0)) {
                    output.add(intersection(vertices[previous], vertices[current], before / (before - after)));
                }
                if (left ? after >= 0 : after <= 0) {
                    output.add(vertices[current]);
                }
                previous = current;
            }

            if (output.size() == 4) {
                clipped.add(face(output.toArray(ModelPart.Vertex[]::new), face));
            } else {
                // Native submission uses quads. A repeated last vertex encodes a triangle.
                for (int index = 1; index + 1 < output.size(); index++) {
                    var end = output.get(index + 1);
                    clipped.add(face(new ModelPart.Vertex[]{output.getFirst(), output.get(index), end, end}, face));
                }
            }
        }
    }

    private static void validate(ModelPart.Cube cube) {
        for (var face : cube.polygons) {
            if (!face.normal().isFinite()) {
                throw new IllegalArgumentException("Non-finite helmet normal");
            }
            for (var vertex : face.vertices()) {
                validate(vertex);
            }
        }
    }

    private static void validate(ModelPart.Vertex vertex) {
        if (!Float.isFinite(vertex.x()) || !Float.isFinite(vertex.y()) || !Float.isFinite(vertex.z())
                || !Float.isFinite(vertex.u()) || !Float.isFinite(vertex.v())) {
            throw new IllegalArgumentException("Non-finite helmet vertex");
        }
    }

    private static float distance(ModelPart.Vertex vertex, Matrix4f reference) {
        validate(vertex);
        float x = reference.m00() * vertex.x() + reference.m10() * vertex.y()
                + reference.m20() * vertex.z() + reference.m30();
        if (!Float.isFinite(x)) {
            throw new IllegalArgumentException("Non-finite helmet clipping coordinate");
        }
        return Math.abs(x) < SEAM_EPSILON ? 0 : x;
    }

    private static ModelPart.Vertex intersection(ModelPart.Vertex first, ModelPart.Vertex second, float t) {
        return new ModelPart.Vertex(
                mix(first.x(), second.x(), t), mix(first.y(), second.y(), t), mix(first.z(), second.z(), t),
                mix(first.u(), second.u(), t), mix(first.v(), second.v(), t));
    }

    private static float mix(float first, float second, float t) {
        return first + (second - first) * t;
    }

    private static ModelPart.Cube face(ModelPart.Vertex[] vertices, ModelPart.Polygon original) {
        var cube = new ModelPart.Cube(0, 0, 0, 0, 0, 1, 1, 1,
                0, 0, 0, false, 64, 32, Set.of(Direction.UP));
        cube.polygons[0] = new ModelPart.Polygon(vertices, new Vector3f(original.normal()));
        return cube;
    }

    private enum Side { LEFT, RIGHT, FULL }

    private record Template(List<ModelPart.Cube> cubes, Map<String, Template> children, boolean drawable) {
    }

    private record Binding(ModelPart source, ModelPart owned) {
    }

    private record PartState(PartPose pose, boolean visible, boolean skipDraw) {
        static PartState capture(ModelPart part) {
            var pose = new PartPose(part.x, part.y, part.z, part.xRot, part.yRot, part.zRot, part.xScale, part.yScale, part.zScale);
            return new PartState(pose, part.visible, part.skipDraw);
        }

        void apply(ModelPart part) {
            part.loadPose(pose);
            part.visible = visible;
            part.skipDraw = skipDraw;
        }
    }

    private static final class HeadView<S> extends Model<S> {
        private final Model<? super S> source;
        private final List<Binding> bindings;
        private final List<ModelPart> sourceParts;
        private final PartState[] saved;

        private HeadView(Model<? super S> source, ModelPart head, List<Binding> bindings) {
            super(new ModelPart(List.of(), Map.of("head", head)), source.renderType());
            this.source = source;
            this.bindings = bindings;
            this.sourceParts = source.root().getAllParts();
            this.saved = new PartState[sourceParts.size()];
        }

        @Override
        public void setupAnim(S state) {
            for (int index = 0; index < sourceParts.size(); index++) {
                saved[index] = PartState.capture(sourceParts.get(index));
            }
            try {
                source.setupAnim(state);
                PartState.capture(source.root()).apply(root);
                for (var binding : bindings) {
                    PartState.capture(binding.source()).apply(binding.owned());
                }
            } finally {
                // Native animation mutates the shared model. Only this deferred view keeps the resulting pose.
                for (int index = 0; index < sourceParts.size(); index++) {
                    saved[index].apply(sourceParts.get(index));
                }
            }
        }
    }
}
