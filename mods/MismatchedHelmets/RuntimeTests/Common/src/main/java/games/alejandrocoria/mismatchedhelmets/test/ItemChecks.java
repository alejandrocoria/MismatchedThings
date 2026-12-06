package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.mixin.client.ItemStackRenderStateAccessor;
import games.alejandrocoria.mismatchedhelmets.mixin.client.LayerRenderStateAccessor;
import games.alejandrocoria.mismatchedhelmets.mixin.client.TrackingItemStackRenderStateAccessor;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class ItemChecks {
    static final int RED = 0xFF4030;
    static final int BLUE = 0x307FFF;
    private static final float EPSILON = 0.0001F;
    private static final Field FOIL_TYPE = field("foilType");
    private static final Field TINT_LAYERS = field("tintLayers");

    private ItemChecks() {
    }

    static void verify(Minecraft client) {
        var iron = new ItemStack(Items.IRON_HELMET);
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        var cube = EquippedScene.mix(model("red"), model("blue"));
        var first = EquippedScene.mix(iron, gold);
        var inverse = EquippedScene.mix(gold, iron);
        var dyed = EquippedScene.dyedLeather(client);
        dyed.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var styled = EquippedScene.mix(dyed, gold);

        for (var context : ItemDisplayContext.values()) {
            var normal = resolve(first, context);
            assertSide(faces(normal, "iron_helmet"), true, false, context);
            assertSide(faces(normal, "golden_helmet"), false, false, context);
            var swapped = resolve(inverse, context);
            assertSide(faces(swapped, "golden_helmet"), true, false, context);
            assertSide(faces(swapped, "iron_helmet"), false, false, context);
            require(!normal.getModelIdentity().equals(swapped.getModelIdentity()), "The GUI identity lost source order");

            var geometry = resolve(cube, context);
            var red = tintedFaces(geometry, RED);
            var blue = tintedFaces(geometry, BLUE);
            assertSide(red, true, false, context);
            assertSide(blue, false, false, context);
            double expected = area(faces(resolve(model("red"), context), "white_concrete")) / 2;
            require(Math.abs(area(red) - expected) < EPSILON && Math.abs(area(blue) - expected) < EPSILON,
                    "The 3D model lost surfaces or changed scale in " + context);

            for (boolean foil : new boolean[] {false, true}) {
                styled.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, foil);
                var rendered = resolve(styled, context);
                assertSide(tintedFaces(rendered, 0x3366CC), true, foil, context);
                assertSide(faces(rendered, "helmet_trim"), true, foil, context);
                assertSide(faces(rendered, "golden_helmet"), false, foil, context);
            }
        }
        require(ItemStack.matches(dyed, MixedHelmetStructure.validData(styled).orElseThrow().left().source()),
                "Item rendering mutated a stored source");

        verifyFallbacks(client);
    }

    private static void verifyFallbacks(Minecraft client) {
        var special = special();
        var red = model("red");
        for (var context : List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                ItemDisplayContext.FIRST_PERSON_LEFT_HAND, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                ItemDisplayContext.THIRD_PERSON_LEFT_HAND, ItemDisplayContext.GROUND, ItemDisplayContext.FIXED)) {
            var plainLayers = layers(resolve(red, context));
            var specialLayers = layers(resolve(special, context));
            require(specialLayers.stream().anyMatch(layer -> fields(layer).mismatchedhelmets$getSpecialRenderer() != null),
                    "The special fixture did not reach the native renderer");
            for (boolean reverse : new boolean[] {false, true}) {
                var root = EquippedScene.mix(reverse ? special : red, reverse ? red : special);
                var rotated = layers(resolve(root, context));
                var first = reverse ? specialLayers : plainLayers;
                var second = reverse ? plainLayers : specialLayers;
                require(rotated.size() == first.size() + second.size(), "Fallback dropped a source in " + context);
                assertRotation(rotated.subList(0, first.size()), first, -1);
                assertRotation(rotated.subList(first.size(), rotated.size()), second, 1);
            }

            var bare = resolve(bare(), context);
            require(!faces(bare, "chainmail_helmet").isEmpty() && !faces(bare, "golden_helmet").isEmpty(),
                    "The owned bare diagnostic asset did not resolve");
            for (var name : List.of("empty", "empty_layer")) {
                var empty = model(name);
                var control = resolve(empty, context);
                require(faces(control, "").isEmpty() && (name.equals("empty") || !layers(control).isEmpty()),
                        "The empty-model fixture did not exercise " + name);
                for (boolean reverse : new boolean[] {false, true}) {
                    var root = EquippedScene.mix(reverse ? empty : red, reverse ? red : empty);
                    var state = resolve(root, context);
                    require(faces(state, "").equals(faces(bare, "")) && state.getModelIdentity().equals(bare.getModelIdentity()),
                            "Discarded sources leaked into the diagnostic layers or GUI identity in " + context);
                }
            }
        }

        var diamond = new ItemStack(Items.DIAMOND);
        var prefix = resolve(diamond, ItemDisplayContext.GUI);
        var originalIdentity = layersIdentity(prefix);
        var originalFaces = faces(prefix, "");
        var emptyPair = EquippedScene.mix(red, model("empty_layer"));
        client.getItemModelResolver().appendItemLayers(prefix, emptyPair, ItemDisplayContext.GUI, client.level, client.player, 0);
        require(faces(prefix, "diamond").equals(originalFaces)
                        && layersIdentity(prefix).subList(0, originalIdentity.size()).equals(originalIdentity)
                        && tintedFaces(prefix, RED).isEmpty(),
                "The diagnostic fallback altered earlier layers when appended");

        diamond.set(HelmetsContent.mixedHelmetDataType(), MixedHelmetStructure.validData(emptyPair).orElseThrow());
        require(faces(resolve(diamond, ItemDisplayContext.GUI), "").equals(originalFaces),
                "A foreign item carrying mixed data was intercepted");
    }

    private static List<Object> layersIdentity(TrackingItemStackRenderState state) {
        return List.copyOf(((TrackingItemStackRenderStateAccessor) state).mismatchedhelmets$getModelIdentityElements());
    }

    private static void assertRotation(List<LayerRenderState> rotated, List<LayerRenderState> originals, int angle) {
        var center = new Vector3f(0.5F);
        var expected = new Matrix4f().translation(center).rotateY((float) Math.toRadians(angle)).translate(-0.5F, -0.5F, -0.5F);
        for (int index = 0; index < originals.size(); index++) {
            var before = fields(originals.get(index));
            var after = fields(rotated.get(index));
            require(before.mismatchedhelmets$getQuads().equals(after.mismatchedhelmets$getQuads())
                            && before.mismatchedhelmets$getSpecialRenderer() == after.mismatchedhelmets$getSpecialRenderer(),
                    "Fallback changed a native source's geometry");
            var transform = new Matrix4f(expected).mul(before.mismatchedhelmets$getLocalTransform());
            require(transform.equals(after.mismatchedhelmets$getLocalTransform(), EPSILON),
                    "Fallback moved, scaled or rotated its source around the wrong center");
        }
    }

    private static void assertSide(List<Face> faces, boolean viewerRight, boolean foil, ItemDisplayContext context) {
        require(!faces.isEmpty(), "The expected item layers were lost in " + context);
        for (var face : faces) {
            require(face.foil() == foil, "The layer did not use live root glint in " + context);
            for (var vertex : face.vertices()) {
                require(viewerRight ? vertex.x >= 0.5F - EPSILON : vertex.x <= 0.5F + EPSILON,
                        "Geometry crossed the viewer's midpoint in " + context);
            }
        }
    }

    private static double area(List<Face> faces) {
        double area = 0;
        for (var face : faces) {
            var vertices = face.vertices();
            var first = vertices.getFirst();
            var b = new Vector3f(vertices.get(1)).sub(first);
            var c = new Vector3f(vertices.get(2)).sub(first);
            var d = new Vector3f(vertices.get(3)).sub(first);
            area += (b.cross(c, new Vector3f()).length() + c.cross(d, new Vector3f()).length()) / 2;
        }
        return area;
    }

    private static List<Face> tintedFaces(ItemStackRenderState state, int color) {
        return faces(state, "").stream().filter(face -> face.tint() == color).toList();
    }

    static Set<String> sprites(ItemStack stack, ItemDisplayContext context) {
        var sprites = new HashSet<String>();
        for (var layer : layers(resolve(stack, context))) {
            for (var quad : fields(layer).mismatchedhelmets$getQuads()) {
                sprites.add(quad.materialInfo().sprite().contents().name().toString());
            }
        }
        return sprites;
    }

    static Set<Integer> tints(ItemStack stack, ItemDisplayContext context, String sprite) {
        return faces(resolve(stack, context), sprite).stream().map(Face::tint).collect(Collectors.toSet());
    }

    private static List<Face> faces(ItemStackRenderState state, String sprite) {
        var result = new ArrayList<Face>();
        for (var layer : layers(state)) {
            var fields = fields(layer);
            for (var quad : fields.mismatchedhelmets$getQuads()) {
                String texture = quad.materialInfo().sprite().contents().name().toString();
                if (!texture.contains(sprite)) {
                    continue;
                }
                var positions = new ArrayList<Vector3f>();
                for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
                    positions.add(fields.mismatchedhelmets$getLocalTransform().transformPosition(new Vector3f(quad.position(vertex))));
                }
                result.add(new Face(texture, List.copyOf(positions), tint(layer, quad), read(FOIL_TYPE, layer) != FoilType.NONE));
            }
        }
        return result;
    }

    static boolean isCuboidPair(ItemStackRenderState state) {
        boolean red = false;
        boolean blue = false;
        for (var layer : layers(state)) {
            for (var quad : fields(layer).mismatchedhelmets$getQuads()) {
                int tint = tint(layer, quad);
                red |= tint == RED;
                blue |= tint == BLUE;
                if (red && blue) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int tint(LayerRenderState layer, BakedQuad quad) {
        var tints = (IntList) read(TINT_LAYERS, layer);
        int index = quad.materialInfo().tintIndex();
        return tints != null && index >= 0 && index < tints.size() ? tints.getInt(index) & 0xFFFFFF : -1;
    }

    private static List<LayerRenderState> layers(ItemStackRenderState state) {
        var fields = (ItemStackRenderStateAccessor) state;
        return List.of(fields.mismatchedhelmets$getLayers()).subList(0, fields.mismatchedhelmets$getActiveLayerCount());
    }

    private static LayerRenderStateAccessor fields(LayerRenderState layer) {
        return (LayerRenderStateAccessor) (Object) layer;
    }

    private static Field field(String name) {
        try {
            var field = LayerRenderState.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static Object read(Field field, LayerRenderState layer) {
        try {
            return field.get(layer);
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException(failure);
        }
    }

    static TrackingItemStackRenderState resolve(ItemStack stack, ItemDisplayContext context) {
        var client = Minecraft.getInstance();
        var state = new TrackingItemStackRenderState();
        client.getItemModelResolver().updateForTopItem(state, stack, context, client.level, client.player, 0);
        return state;
    }

    static ItemStack model(String name) {
        var source = new ItemStack(Items.IRON_HELMET);
        source.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("helmets_structure_test", name));
        return source;
    }

    static ItemStack special() {
        var source = new ItemStack(Items.IRON_HELMET);
        source.set(DataComponents.ITEM_MODEL, Identifier.withDefaultNamespace("player_head"));
        return source;
    }

    static ItemStack bare() {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID));
    }

    private record Face(String sprite, List<Vector3f> vertices, int tint, boolean foil) {
    }
}
