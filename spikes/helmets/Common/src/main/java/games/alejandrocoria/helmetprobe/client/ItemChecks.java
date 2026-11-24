package games.alejandrocoria.helmetprobe.client;

import games.alejandrocoria.mismatchedthings.api.client.geometry.BakedQuadClipper;
import games.alejandrocoria.mismatchedthings.api.client.geometry.QuadClipper.Side;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static games.alejandrocoria.helmetprobe.Reports.require;

/** Native item model resolution, followed by the family clipping/fallback at layer level. */
final class ItemChecks {
    private ItemChecks() {}

    static void run(Minecraft client) throws ReflectiveOperationException {
        var iron = new ItemStack(Items.IRON_HELMET);
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        for (var context : List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, ItemDisplayContext.THIRD_PERSON_LEFT_HAND)) {
            checkPair(client, iron, gold, context);
            checkPair(client, gold, iron, context);
        }

        var special = iron.copy();
        special.set(DataComponents.ITEM_MODEL, Identifier.withDefaultNamespace("player_head"));
        for (var context : List.of(ItemDisplayContext.GUI, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)) {
            var left = resolve(client, gold, context);
            var right = resolve(client, special, context);
            require(right.stream().anyMatch(Layer::special), "Special-model control did not load");
            var before = left.stream().map(layer -> List.copyOf(layer.quads())).toList();
            require(!compose(left, right), "Special model took the ordinary clipping route");
            for (int index = 0; index < left.size(); index++) {
                require(left.get(index).quads().equals(before.get(index)), "Fallback partially clipped its ordinary source");
            }
            checkRotation(left, Side.RIGHT);
            checkRotation(right, Side.LEFT);
        }
    }

    private static void checkPair(Minecraft client, ItemStack leftSource, ItemStack rightSource,
                                  ItemDisplayContext context) throws ReflectiveOperationException {
        var left = resolve(client, leftSource, context);
        var right = resolve(client, rightSource, context);
        require(compose(left, right), "Native helmet models failed to clip in " + context);
        checkSide(left, Side.RIGHT);
        checkSide(right, Side.LEFT);
    }

    private static List<Layer> resolve(Minecraft client, ItemStack stack, ItemDisplayContext context)
            throws ReflectiveOperationException {
        var state = new ItemStackRenderState();
        client.getItemModelResolver().updateForTopItem(state, stack, context, client.level, client.player, 0);
        var layers = (LayerRenderState[]) field(ItemStackRenderState.class, "layers", state);
        int count = (int) field(ItemStackRenderState.class, "activeLayerCount", state);
        var result = new ArrayList<Layer>(count);
        for (int index = 0; index < count; index++) {
            var layer = layers[index];
            result.add(new Layer(layer, layer.prepareQuadList(),
                    new Matrix4f((Matrix4f) field(LayerRenderState.class, "localTransform", layer)),
                    field(LayerRenderState.class, "specialRenderer", layer) != null));
        }
        require(!result.isEmpty(), "Native item model resolved to no layers");
        return result;
    }

    private static Object field(Class<?> owner, String name, Object instance) throws ReflectiveOperationException {
        var field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }

    private static boolean compose(List<Layer> anatomicalLeft, List<Layer> anatomicalRight) {
        var plans = new ArrayList<Replacement>();
        if (plan(anatomicalLeft, Side.RIGHT, plans) && plan(anatomicalRight, Side.LEFT, plans)) {
            for (var replacement : plans) {
                replacement.layer().quads().clear();
                replacement.layer().quads().addAll(replacement.quads());
            }
            return true;
        }
        rotate(anatomicalLeft, Side.RIGHT);
        rotate(anatomicalRight, Side.LEFT);
        return false;
    }

    private static boolean plan(List<Layer> source, Side side, List<Replacement> plans) {
        boolean nonempty = false;
        for (var layer : source) {
            if (layer.special()) {
                return false;
            }
            var quads = new ArrayList<BakedQuad>();
            for (var quad : layer.quads()) {
                var result = BakedQuadClipper.clip(quad, layer.originalTransform(), side,
                        BakedQuadClipper.ExtensionMetadata.NONE);
                switch (result.decision()) {
                    case KEEP, SPLIT -> quads.addAll(result.quads());
                    case DROP -> {}
                    case INCOMPATIBLE -> { return false; }
                }
            }
            nonempty |= !quads.isEmpty();
            plans.add(new Replacement(layer, quads));
        }
        return nonempty;
    }

    private static void checkSide(List<Layer> source, Side side) {
        int vertices = 0;
        for (var layer : source) {
            for (var quad : layer.quads()) {
                for (int index = 0; index < BakedQuad.VERTEX_COUNT; index++) {
                    float x = layer.originalTransform().transformPosition(new Vector3f(quad.position(index))).x;
                    require(side == Side.RIGHT ? x >= 0.49999F : x <= 0.50001F, "Front-facing item side was reversed");
                    vertices++;
                }
            }
        }
        require(vertices > 0, "Clipping produced an empty native helmet side");
    }

    private static void rotate(List<Layer> source, Side side) {
        float angle = (float) Math.toRadians(side == Side.LEFT ? 1 : -1);
        for (var layer : source) {
            layer.state().setLocalTransform(new Matrix4f().translation(0.5F, 0.5F, 0.5F)
                    .rotateY(angle).translate(-0.5F, -0.5F, -0.5F).mul(layer.originalTransform()));
        }
    }

    private static void checkRotation(List<Layer> source, Side side) throws ReflectiveOperationException {
        for (var layer : source) {
            var transform = (Matrix4f) field(LayerRenderState.class, "localTransform", layer.state());
            var relative = new Matrix4f(transform).mul(new Matrix4f(layer.originalTransform()).invert());
            var center = relative.transformPosition(new Vector3f(0.5F));
            var offset = relative.transformDirection(new Vector3f(1, 0, 0));
            require(center.distance(new Vector3f(0.5F)) < 0.00001F && Math.abs(offset.length() - 1) < 0.00001F
                    && (side == Side.LEFT ? offset.z < 0 : offset.z > 0), "Fallback moved, scaled or misoriented a source");
        }
    }

    private record Layer(LayerRenderState state, List<BakedQuad> quads, Matrix4f originalTransform, boolean special) {}
    private record Replacement(Layer layer, List<BakedQuad> quads) {}
}
