package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.compatibility.MismatchedWorkbenchClientRecipes;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.data.HelmetHalf;
import games.alejandrocoria.mismatchedthings.api.composition.AttributePolicy;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.storage.LevelResource;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class ViewerClientChecks {
    private enum Stage { INITIAL, REMOVED, RESTORED, DONE }

    private static final String HELMETS = HelmetsContent.MOD_ID;
    private static final String VIEWER = System.getProperty("helmets.test.viewer", "");
    private static final Set<String> SIBLINGS = Boolean.getBoolean("helmets.test.viewerFamily")
            ? Set.of("mismatchedboots", "mismatchedleggings") : Set.of();
    private static final String PACK = "helmets-viewer-reload";
    private static Stage stage = Stage.INITIAL;
    private static int ticks;
    private static int nextCheck;
    private static ViewerProbe probe;
    private static CompletableFuture<Void> reload;
    private static List<String> originalPacks;

    private ViewerClientChecks() {
    }

    static boolean enabled() {
        return !VIEWER.isEmpty();
    }

    static void tick(Minecraft client) {
        if (stage == Stage.DONE) {
            return;
        }

        try {
            require(++ticks < 3_000, "Viewer timed out at " + stage + ": " + client.screen);
            require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE
                            && client.options.getSoundSourceVolume(SoundSource.MASTER) == 0,
                    "Viewer test client became visible or audible");
            if (reload != null) {
                if (!reload.isDone()) {
                    return;
                }
                reload.join();
                reload = null;
                // The viewer receives more packets after the server reload future completes.
                nextCheck = ticks + 30;
            }
            var server = client.getSingleplayerServer();
            var rules = CompositionRuleState.synchronizedPreview();
            if (server == null || client.level == null || client.player == null || client.getOverlay() != null
                    || rules == null || rules.attributes().fallback() != AttributePolicy.MAXIMUM || ticks < nextCheck) {
                return;
            }
            if (VIEWER.equals("none")) {
                if (MismatchedWorkbenchClientRecipes.hasRecipes()) {
                    finish(client);
                }
                return;
            }
            if (probe == null) {
                probe = VIEWER.equals("jei") ? new JeiViewerProbe() : new ReiViewerProbe();
            }
            if (!probe.ready()) {
                return;
            }

            var cycles = probe.cycles();
            var owners = stage == Stage.REMOVED ? SIBLINGS : expectedOwners();
            var observed = cycles.stream().map(ViewerProbe.Cycle::owner).toList();
            if (!new HashSet<>(observed).equals(owners)) {
                // The client can receive the recipe packet after server reload completion.
                return;
            }
            require(cycles.size() == owners.size(), "Shared category contains duplicated examples: " + observed);
            if (stage == Stage.REMOVED) {
                HelmetsContent.LOG.info("Viewer removed the Helmets contribution after recipe reload");
                stage = Stage.RESTORED;
                reload = server.submit(() -> server.reloadResources(originalPacks).join());
                return;
            }

            probe.verifyCategories();
            var cycle = cycles.stream().filter(example -> example.owner().equals(HELMETS)).findFirst().orElseThrow();
            verifyCycle(cycle);
            for (int attempt = 0; attempt < 3; attempt++) {
                probe.open();
                require(client.screen != null && probe.cycles().size() == owners.size(),
                        "Repeated category opening duplicated or hid a contribution");
            }
            client.setScreen(null);
            probe.open();
            require(client.screen != null && probe.cycles().size() == owners.size(),
                    "Fresh opening duplicated or hid a contribution");
            probe.verifyOutputTooltips();
            client.setScreen(null);

            if (stage == Stage.RESTORED) {
                finish(client);
                return;
            }
            var bare = new ItemStack(BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID));
            probe.verifyUsages(List.of(bare, cycle.primary().getFirst(), cycle.inverse().getFirst()));
            stage = Stage.REMOVED;
            reload = server.submit(() -> removeHelmetRecipe(server));
        } catch (Exception | AssertionError failure) {
            failure.printStackTrace();
            stage = Stage.DONE;
            client.stop();
        }
    }

    private static Set<String> expectedOwners() {
        var owners = new HashSet<>(SIBLINGS);
        owners.add(HELMETS);
        return owners;
    }

    private static void verifyCycle(ViewerProbe.Cycle cycle) {
        int size = cycle.left().size();
        require(size > 1 && cycle.right().size() == size && cycle.primary().size() == size && cycle.inverse().size() == size,
                "The viewer lost a linked helmet input/output slot");
        boolean distinguishesRules = false;
        for (int index = 0; index < size; index++) {
            var left = cycle.left().get(index);
            var right = cycle.right().get(index);
            var primary = cycle.primary().get(index);
            var inverse = cycle.inverse().get(index);
            var primaryData = MixedHelmetStructure.validData(primary).orElseThrow();
            var inverseData = MixedHelmetStructure.validData(inverse).orElseThrow();
            require(HelmetHalf.isEligibleSource(left) && HelmetHalf.isEligibleSource(right)
                            && !left.is(Items.CARVED_PUMPKIN) && !right.is(Items.CARVED_PUMPKIN)
                            && ItemStack.matches(primaryData.left().source(), left) && ItemStack.matches(primaryData.right().source(), right)
                            && ItemStack.matches(inverseData.left().source(), right) && ItemStack.matches(inverseData.right().source(), left),
                    "The viewer included an ineligible input or lost the ordered source data");
            double expected = Math.max(armor(left), armor(right));
            require(armor(primary) == expected && armor(inverse) == expected, "The viewer ignored the synchronized maximum policy");
            distinguishesRules |= armor(left) != armor(right);
        }
        require(distinguishesRules, "The viewer fixture did not distinguish maximum from average");
    }

    private static double armor(ItemStack stack) {
        return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers().stream()
                .filter(entry -> entry.attribute().equals(Attributes.ARMOR))
                .mapToDouble(entry -> entry.modifier().amount()).sum();
    }

    private static void removeHelmetRecipe(MinecraftServer server) {
        originalPacks = List.copyOf(server.getPackRepository().getSelectedIds());
        var pack = server.getWorldPath(LevelResource.DATAPACK_DIR).resolve(PACK);
        var format = SharedConstants.getCurrentVersion().packVersion(PackType.SERVER_DATA);
        try {
            var recipes = pack.resolve("data/mismatchedhelmets/recipe");
            Files.createDirectories(recipes);
            Files.writeString(pack.resolve("pack.mcmeta"), """
                    {"pack":{"description":"Helmet viewer fixture","min_format":[%d,%d],"max_format":[%d,%d]}}
                    """.formatted(format.major(), format.minor(), format.major(), format.minor()));
            Files.writeString(recipes.resolve("mixed_helmet_workbench.json"), """
                    {"type":"minecraft:crafting_shapeless","ingredients":["minecraft:dirt"],"result":{"id":"minecraft:dirt"}}
                    """);
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot prepare the recipe-removal datapack", failure);
        }
        server.getPackRepository().reload();
        var selected = new ArrayList<>(originalPacks);
        selected.add("file/" + PACK);
        server.reloadResources(selected).join();
    }

    private static void finish(Minecraft client) throws IOException {
        Files.writeString(Path.of("viewer.ok"), VIEWER + " checked with family=" + !SIBLINGS.isEmpty() + "\n");
        stage = Stage.DONE;
        client.stop();
    }
}
