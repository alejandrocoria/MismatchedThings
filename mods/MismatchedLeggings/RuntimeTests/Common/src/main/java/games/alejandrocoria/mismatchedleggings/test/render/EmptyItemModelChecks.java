package games.alejandrocoria.mismatchedleggings.test.render;

import games.alejandrocoria.mismatchedleggings.mixin.client.ItemStackRenderStateAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import static games.alejandrocoria.mismatchedleggings.test.SkeletonChecks.require;

/** Requires complete diagnostic rendering without changing valid source data. */
public final class EmptyItemModelChecks {
    static final String EMPTY_LAYER_LEFT = "Layer left";
    static final String EMPTY_LAYER_RIGHT = "Layer right";

    private static final EnumSet<ItemDisplayContext> BOOTS_SUBMITTED = EnumSet.noneOf(ItemDisplayContext.class);
    private static final EnumSet<ItemDisplayContext> LEGGINGS_SUBMITTED = EnumSet.noneOf(ItemDisplayContext.class);
    private static List<Sample> samples = List.of();

    private EmptyItemModelChecks() {
    }

    public static void run(Minecraft client) {
        require(Boolean.getBoolean("leggings.test.boots") && !Boolean.getBoolean("leggings.test.previousBoots"),
                "Empty-model comparison requires both current products");
        if (samples.isEmpty()) {
            var created = new ArrayList<Sample>();
            for (boolean boots : List.of(true, false)) {
                created.add(sample(boots, "Normal", "red", "blue"));
                created.add(sample(boots, "Empty left", "empty", "red"));
                created.add(sample(boots, "Empty right", "red", "empty"));
                created.add(sample(boots, "Both empty", "empty", "empty"));
                created.add(sample(boots, EMPTY_LAYER_LEFT, "empty_layer", "red"));
                created.add(sample(boots, EMPTY_LAYER_RIGHT, "red", "empty_layer"));
                created.add(sample(boots, "Both layers", "empty_layer", "empty_layer"));
            }
            samples = List.copyOf(created);
        }
        var missingFallbacks = new ArrayList<String>();
        for (ItemDisplayContext context : ItemDisplayContext.values()) {
            var empty = ItemChecks.resolve(source(true, "empty"), context);
            require(empty.isEmpty() && ((ItemStackRenderStateAccessor) (Object) empty).mismatchedleggings$getActiveLayerCount() == 0,
                    "Empty fixture resolved to a missing-texture model instead of zero layers");
            var emptyLayer = ItemChecks.resolve(source(true, "empty_layer"), context);
            require(!emptyLayer.isEmpty() && ItemChecks.faces(emptyLayer).isEmpty(),
                    "Empty-layer fixture did not produce a layer without geometry in " + context);
            for (var sample : samples) {
                var state = ItemChecks.resolve(sample.root(), context);
                var faces = ItemChecks.faces(state);
                var diagnosticState = ItemChecks.resolve(diagnostic(sample.root()), context);
                var diagnostic = ItemChecks.faces(diagnosticState);
                require(!diagnostic.isEmpty(), "Bare diagnostic control is unexpectedly invisible");
                boolean red = faces.stream().anyMatch(face -> face.texture().contains("redstone_block"));
                boolean blue = faces.stream().anyMatch(face -> face.texture().contains("lapis_block"));
                boolean completeDiagnostic = faces.equals(diagnostic);
                if (sample.label().equals("Normal")) {
                    require(red && blue, "Normal two-source item control lost its geometry");
                } else {
                    if (!completeDiagnostic) {
                        missingFallbacks.add((sample.boots() ? "Boots" : "Leggings") + "/" + sample.label() + "/" + context);
                        continue;
                    }
                    require(state.getModelIdentity().equals(diagnosticState.getModelIdentity())
                                    && state.isAnimated() == diagnosticState.isAnimated()
                                    && state.isOversizedInGui() == diagnosticState.isOversizedInGui(),
                            "Discarded source state leaked into the diagnostic fallback: " + sample);
                    checkFoil(sample, context);
                }
                if (context == ItemDisplayContext.FIXED) {
                    checkAppendedLayers(client, sample, faces);
                }
            }
        }
        require(missingFallbacks.isEmpty(), "Empty sources missed the complete diagnostic fallback: " + missingFallbacks);
    }

    static List<Sample> samples(boolean boots) {
        return samples.stream().filter(sample -> sample.boots() == boots).toList();
    }

    static ItemStack sampleRoot(boolean boots, String label) {
        return samples.stream().filter(sample -> sample.boots() == boots && sample.label().equals(label))
                      .findFirst().orElseThrow().root();
    }

    private static ItemStack diagnostic(ItemStack root) {
        var stack = new ItemStack(root.getItem());
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, root.hasFoil());
        return stack;
    }

    private static void checkFoil(Sample sample, ItemDisplayContext context) {
        var before = sample.root().copy();
        for (boolean foil : List.of(false, true)) {
            var root = sample.root().copy();
            root.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, foil);
            var diagnostic = new ItemStack(root.getItem());
            diagnostic.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, foil);
            var faces = ItemChecks.faces(ItemChecks.resolve(root, context));
            require(faces.equals(ItemChecks.faces(ItemChecks.resolve(diagnostic, context))),
                    "Diagnostic fallback lost geometry or effective root foil: " + sample);
            require(faces.stream().allMatch(face -> face.foil() == foil), "Diagnostic foil does not match the root");
            var expected = before.copy();
            expected.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, foil);
            require(ItemStack.matches(root, expected), "Rendering changed root components or source provenance");
        }
        require(ItemStack.matches(sample.root(), before), "Rendering changed the original pair");
    }

    private static void checkAppendedLayers(Minecraft client, Sample sample, List<ItemChecks.Face> expectedFaces) {
        var output = ItemChecks.resolve(new ItemStack(Items.DIAMOND), ItemDisplayContext.FIXED);
        var prefixFaces = ItemChecks.faces(output);
        require(!prefixFaces.isEmpty(), "Prefix-layer control is unexpectedly invisible");
        // Populate the native bounds cache before replacing only this pair's newly appended ranges.
        output.getModelBoundingBox();
        output.setAnimated();
        output.setOversizedInGui(true);
        client.getItemModelResolver().appendItemLayers(output, sample.root(), ItemDisplayContext.FIXED,
                client.level, client.player, 0);
        var combined = ItemChecks.faces(output);
        var expected = new ArrayList<>(prefixFaces);
        expected.addAll(expectedFaces);
        require(combined.equals(expected), "Mixed item rendering removed or altered preceding layers: " + sample);
        require(output.isAnimated() && output.isOversizedInGui(),
                "Mixed item rendering removed flags from preceding layers: " + sample);
        if (!sample.label().equals("Normal")) {
            var diagnosticOutput = ItemChecks.resolve(new ItemStack(Items.DIAMOND), ItemDisplayContext.FIXED);
            client.getItemModelResolver().appendItemLayers(diagnosticOutput, diagnostic(sample.root()),
                    ItemDisplayContext.FIXED, client.level, client.player, 0);
            require(output.getModelIdentity().equals(diagnosticOutput.getModelIdentity()),
                    "Diagnostic fallback altered the preceding model identity or retained discarded sources: " + sample);
        }
    }

    private static Sample sample(boolean boots, String label, String left, String right) {
        var first = source(boots, left);
        var second = source(boots, right);
        if (!boots) {
            return new Sample(false, label, RenderFixture.pair(first, second));
        }
        try {
            var factory = Class.forName("games.alejandrocoria.mismatchedboots.composition.MixedBootsFactory");
            var pair = factory.getMethod("createPair", ItemStack.class, ItemStack.class).invoke(null, first, second);
            return new Sample(true, label, (ItemStack) pair.getClass().getMethod("primary").invoke(pair));
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError("Cannot construct optional Boots empty-model sample", failure);
        }
    }

    private static ItemStack source(boolean boots, String model) {
        var source = new ItemStack(boots ? Items.IRON_BOOTS : Items.IRON_LEGGINGS);
        source.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("leggings_test", model));
        return source;
    }

    public static void resetSubmissions() {
        BOOTS_SUBMITTED.clear();
        LEGGINGS_SUBMITTED.clear();
    }

    public static void observe(ItemDisplayContext context, List<ItemChecks.Face> faces) {
        if (faces.isEmpty()) {
            return;
        }
        if (faces.stream().anyMatch(face -> face.texture().contains("iron_boots"))
                && faces.stream().anyMatch(face -> face.texture().contains("golden_boots"))) {
            BOOTS_SUBMITTED.add(context);
        }
        if (faces.stream().anyMatch(face -> face.texture().contains("iron_leggings"))
                && faces.stream().anyMatch(face -> face.texture().contains("golden_leggings"))) {
            LEGGINGS_SUBMITTED.add(context);
        }
    }

    public static boolean thirdPersonComplete() {
        return submitted(ItemDisplayContext.THIRD_PERSON_LEFT_HAND, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
    }

    public static boolean firstPersonComplete() {
        return submitted(ItemDisplayContext.FIRST_PERSON_LEFT_HAND, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
    }

    private static boolean submitted(ItemDisplayContext left, ItemDisplayContext right) {
        return BOOTS_SUBMITTED.containsAll(List.of(left, right)) && LEGGINGS_SUBMITTED.containsAll(List.of(left, right));
    }

    public static void hold(Minecraft client, int ticks) {
        boolean boots = ticks % 50 < 25;
        client.player.setItemInHand(InteractionHand.MAIN_HAND, sampleRoot(boots, EMPTY_LAYER_LEFT));
        client.player.setItemInHand(InteractionHand.OFF_HAND, sampleRoot(boots, EMPTY_LAYER_RIGHT));
    }

    public record Sample(boolean boots, String label, ItemStack root) {
    }
}
