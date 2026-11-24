package games.alejandrocoria.helmetprobe.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Head-local adaptation of Leggings' reference-geometry technique, isolated to this spike. */
public final class HeadGeometry {
    private static final int LIMIT = 128;
    private static final Map<ModelPart, Template[]> CACHE = new IdentityHashMap<>();
    private static final ArrayDeque<ModelPart> ORDER = new ArrayDeque<>();
    private static long generation;

    private HeadGeometry() {}

    public static long generation() { return generation; }
    public static int size() { return CACHE.size(); }

    public static void clear() {
        CACHE.clear();
        ORDER.clear();
        generation++;
    }

    public static <S> Model<S> view(Model<? super S> source, boolean left) {
        if (!(source instanceof HumanoidModel<?> humanoid) || !source.root().isEmpty()) {
            throw new IllegalArgumentException("Unsupported head model root");
        }
        ModelPart head = humanoid.head;
        Template[] sides = CACHE.get(head);
        int side = left ? 0 : 1;
        if (sides == null || sides[side] == null) {
            Template built = build(head, new Matrix4f(), left);
            if (sides == null) {
                if (CACHE.size() == LIMIT) { CACHE.remove(ORDER.removeFirst()); }
                sides = new Template[2];
                CACHE.put(head, sides);
                ORDER.addLast(head);
            }
            sides[side] = built;
        }
        var bindings = new ArrayList<Binding>();
        ModelPart owned = bind(sides[side], head, bindings);
        return new HeadView<>(source, owned, List.copyOf(bindings));
    }

    private static Template build(ModelPart source, Matrix4f reference, boolean left) {
        if (!reference.isFinite() || Math.abs(reference.determinant()) < 0.00000001F) {
            throw new IllegalArgumentException("Unsupported head reference transform");
        }
        var cubes = new ArrayList<ModelPart.Cube>();
        var children = new LinkedHashMap<String, Template>();
        // visit exposes native hierarchy names without opening private child maps.
        source.visit(new PoseStack(), (pose, path, index, cube) -> {
            if (path.isEmpty()) { cubes.addAll(clip(cube, reference, left)); }
        });
        source.visit(new PoseStack(), (pose, path, index, cube) -> {
            if (!path.isEmpty()) {
                String name = path.substring(1).split("/")[0];
                children.computeIfAbsent(name, ignored -> {
                    ModelPart child = source.getChild(name);
                    var initial = child.getInitialPose();
                    var transform = new Matrix4f(reference).translate(initial.x(), initial.y(), initial.z())
                            .rotateZYX(initial.zRot(), initial.yRot(), initial.xRot())
                            .scale(initial.xScale(), initial.yScale(), initial.zScale());
                    return build(child, transform, left);
                });
            }
        });
        return new Template(List.copyOf(cubes), java.util.Collections.unmodifiableMap(children));
    }

    private static ModelPart bind(Template template, ModelPart source, List<Binding> bindings) {
        var children = new LinkedHashMap<String, ModelPart>();
        template.children().forEach((name, child) -> children.put(name, bind(child, source.getChild(name), bindings)));
        var owned = new ModelPart(template.cubes(), children);
        bindings.add(new Binding(source, owned));
        return owned;
    }

    private static List<ModelPart.Cube> clip(ModelPart.Cube cube, Matrix4f reference, boolean left) {
        if (cube.getClass() != ModelPart.Cube.class) {
            throw new IllegalArgumentException("Unsupported custom cube compiler");
        }
        var result = new ArrayList<ModelPart.Cube>();
        for (var face : cube.polygons) {
            var output = new ArrayList<ModelPart.Vertex>();
            var vertices = face.vertices();
            if (vertices.length != 4 || !face.normal().isFinite()) { throw new IllegalArgumentException("Unsupported face"); }
            boolean centerOnly = true;
            for (var vertex : vertices) { centerOnly &= distance(vertex, reference) == 0; }
            if (centerOnly && !left) { continue; }
            var previous = vertices[3];
            float previousDistance = distance(previous, reference);
            for (var current : vertices) {
                float currentDistance = distance(current, reference);
                boolean previousInside = left ? previousDistance >= 0 : previousDistance <= 0;
                boolean currentInside = left ? currentDistance >= 0 : currentDistance <= 0;
                if (previousInside != currentInside) {
                    float t = previousDistance / (previousDistance - currentDistance);
                    output.add(new ModelPart.Vertex(mix(previous.x(), current.x(), t), mix(previous.y(), current.y(), t),
                            mix(previous.z(), current.z(), t), mix(previous.u(), current.u(), t), mix(previous.v(), current.v(), t)));
                }
                if (currentInside) { output.add(current); }
                previous = current;
                previousDistance = currentDistance;
            }
            if (output.size() < 3) { continue; }
            if (output.size() == 4) {
                result.add(face(output.toArray(ModelPart.Vertex[]::new), face));
            } else {
                for (int index = 1; index + 1 < output.size(); index++) {
                    result.add(face(new ModelPart.Vertex[]{output.getFirst(), output.get(index),
                            output.get(index + 1), output.get(index + 1)}, face));
                }
            }
        }
        return result;
    }

    private static float distance(ModelPart.Vertex vertex, Matrix4f reference) {
        if (!Float.isFinite(vertex.x()) || !Float.isFinite(vertex.y()) || !Float.isFinite(vertex.z())
                || !Float.isFinite(vertex.u()) || !Float.isFinite(vertex.v())) {
            throw new IllegalArgumentException("Nonfinite vertex");
        }
        float x = reference.transformPosition(vertex.x(), vertex.y(), vertex.z(), new Vector3f()).x;
        if (!Float.isFinite(x)) { throw new IllegalArgumentException("Nonfinite clipping coordinate"); }
        return Math.abs(x) < 0.00001F ? 0 : x;
    }

    private static float mix(float a, float b, float t) { return a + (b - a) * t; }

    private static ModelPart.Cube face(ModelPart.Vertex[] vertices, ModelPart.Polygon original) {
        var result = new ModelPart.Cube(0, 0, 0, 0, 0, 1, 1, 1,
                0, 0, 0, false, 64, 32, Set.of(Direction.UP));
        result.polygons[0] = new ModelPart.Polygon(vertices, new Vector3f(original.normal()));
        return result;
    }

    private static void copy(ModelPart from, ModelPart to) {
        to.x = from.x;
        to.y = from.y;
        to.z = from.z;
        to.xRot = from.xRot;
        to.yRot = from.yRot;
        to.zRot = from.zRot;
        to.xScale = from.xScale;
        to.yScale = from.yScale;
        to.zScale = from.zScale;
        to.visible = from.visible;
        to.skipDraw = from.skipDraw;
    }

    private record Template(List<ModelPart.Cube> cubes, Map<String, Template> children) {}
    private record Binding(ModelPart source, ModelPart owned) {}

    private static final class HeadView<S> extends Model<S> {
        private final Model<? super S> source;
        private final List<Binding> bindings;

        private HeadView(Model<? super S> source, ModelPart head, List<Binding> bindings) {
            super(new ModelPart(List.of(), Map.of("head", head)), source.renderType());
            this.source = source;
            this.bindings = bindings;
        }

        @Override
        public void setupAnim(S state) {
            source.setupAnim(state);
            copy(source.root(), root);
            bindings.forEach(binding -> copy(binding.source(), binding.owned()));
        }
    }
}
