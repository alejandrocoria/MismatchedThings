package games.alejandrocoria.mismatchedhelmets.test;

import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.test.EquippedChecks.Submission;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.impl.client.rendering.ArmorRendererRegistryImpl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static games.alejandrocoria.mismatchedhelmets.test.EquippedChecks.area;
import static games.alejandrocoria.mismatchedhelmets.test.EquippedChecks.close;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class BetterEndRenderChecks {
    private static final int LIGHT = 15728880;

    private BetterEndRenderChecks() {
    }

    static void verify(Minecraft client) {
        try {
            var models = client.getEntityModels();
            var armorModel = new HumanoidModel<HumanoidRenderState>(models.bakeLayer(ModelLayers.PLAYER_ARMOR.head()));
            var parent = new HumanoidModel<HumanoidRenderState>(models.bakeLayer(ModelLayers.PLAYER));
            var fixture = new Fixture(EquippedChecks.equipmentRenderer(client), armorModel, parent,
                    new HumanoidRenderState(), new PoseStack());
            fixture.pose().translate(0.7, -0.3, 0.2);
            parent.root().y = 3;
            parent.head.yRot = 0.8F;
            parent.head.xRot = -0.3F;
            parent.hat.x = 0.55F;
            parent.hat.zRot = 0.14F;

            var crystalite = BetterEndChecks.item("crystalite_helmet");
            var gold = new ItemStack(Items.GOLDEN_HELMET);
            var left = EquippedScene.mix(crystalite, gold);
            var right = EquippedScene.mix(gold, crystalite);
            var both = EquippedScene.mix(crystalite, crystalite);
            var leftNodes = fixture.render(left);
            var rightNodes = fixture.render(right);
            var bothNodes = fixture.render(both);
            var missing = EquippedScene.withoutAsset();
            var complete = fixture.render(EquippedScene.mix(crystalite, missing));

            var nativeLayers = nativeLayers(fixture, crystalite);
            require(leftNodes.size() == 3 && rightNodes.size() == 3 && bothNodes.size() == 4 && complete.size() == 2,
                    "Crystalite lost a native material or emitted a partial fallback");
            for (var layer : nativeLayers) {
                verifySplit(fixture, left, layer, leftNodes, rightNodes, bothNodes, complete);
            }
            verifyDecorations(client, fixture, crystalite, nativeLayers);
            verifyHidden(fixture, left, right, both, EquippedScene.mix(crystalite, missing), leftNodes, rightNodes);
            verifyRejectedRenderer(fixture, crystalite, left, right, EquippedScene.mix(gold, missing), EquippedScene.mix(missing, gold));
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not run the Better End equipped checks", failure);
        }
    }

    private static void verifySplit(Fixture fixture, ItemStack left, NativeLayer layer, List<Submission<?>> leftNodes,
                                    List<Submission<?>> rightNodes, List<Submission<?>> bothNodes, List<Submission<?>> complete) {
        var leftPass = matching(leftNodes, layer.type());
        var rightPass = matching(rightNodes, layer.type());
        var sameMaterial = bothNodes.stream().filter(node -> node.type() == layer.type()).toList();
        require(sameMaterial.size() == 2 && leftPass.pose().pose().equals(layer.pose().pose())
                        && rightPass.pose().pose().equals(layer.pose().pose()),
                "The split lost the exact native parent head and hat pose");
        var leftVertices = leftPass.vertices();
        var rightVertices = rightPass.vertices();
        double nativeArea = area(layer.vertices());
        close(nativeArea, area(leftVertices) + area(rightVertices), "Crystalite lost or duplicated surfaces on the cut");
        close(nativeArea, sameMaterial.stream().mapToDouble(node -> area(node.vertices())).sum(),
                "Double Crystalite did not reconstruct the native surface once");
        require(matching(complete, layer.type()).vertices().equals(layer.vertices()),
                "The complete Crystalite fallback diverged from the native geometry");

        var inverse = layer.pose().pose().invert(new Matrix4f());
        require(leftVertices.stream().allMatch(vertex -> inverse.transformPosition(vertex.position(), new Vector3f()).x >= -0.00001F)
                        && rightVertices.stream().allMatch(vertex -> inverse.transformPosition(vertex.position(), new Vector3f()).x <= 0.00001F),
                "Crystalite crossed the head-local seam");

        fixture.parent().head.yRot += 0.23F;
        var moved = matching(fixture.render(left), layer.type());
        require(!moved.vertices().equals(leftVertices) && leftPass.vertices().equals(leftVertices),
                "Different Crystalite poses contaminated a queued submission");
        fixture.parent().head.yRot = 0.8F;
    }

    private static void verifyDecorations(Minecraft client, Fixture fixture, ItemStack crystalite, List<NativeLayer> nativeLayers) {
        var leather = EquippedScene.dyedLeather(client);
        var trimmed = crystalite.copy();
        trimmed.set(DataComponents.TRIM, leather.get(DataComponents.TRIM));
        trimmed.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var decoratedLayers = nativeLayers(fixture, trimmed);
        for (int index = 0; index < nativeLayers.size(); index++) {
            var original = nativeLayers.get(index);
            var decorated = decoratedLayers.get(index);
            require(decorated.type() == original.type() && decorated.vertices().equals(original.vertices()),
                    "Native Crystalite trim or foil changed its equipped draws");
        }
        var root = EquippedScene.mix(trimmed, leather);
        root.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var passes = fixture.render(root);
        require(passes.stream().filter(node -> node.type() == RenderTypes.armorEntityGlint()).count() == 2
                        && passes.stream().filter(node -> node.sprite() != null).count() == 1
                        && passes.stream().anyMatch(node -> node.color() == 0xFF3366CC),
                "Mixed root glint or the ordinary half's dye and trim were lost");
        require(ItemStack.matches(trimmed, MixedHelmetStructure.validData(root).orElseThrow().left().source()),
                "Capture changed the stored Crystalite source");
    }

    private static void verifyHidden(Fixture fixture, ItemStack left, ItemStack right, ItemStack both, ItemStack hiddenOwner,
                                     List<Submission<?>> leftNodes, List<Submission<?>> rightNodes) {
        var parent = fixture.parent();
        parent.head.visible = false;
        try {
            require(sameSinglePass(fixture.render(left), leftNodes.getLast())
                            && sameSinglePass(fixture.render(right), rightNodes.getFirst()),
                    "A hidden Crystalite side suppressed or expanded the visible ordinary half");
            require(fixture.render(both).isEmpty() && fixture.render(hiddenOwner).isEmpty(),
                    "An intentionally hidden Crystalite head triggered a visible fallback");
        } finally {
            parent.head.visible = true;
        }
        parent.root().visible = false;
        try {
            require(fixture.render(both).isEmpty(), "A hidden parent root triggered a visible fallback");
        } finally {
            parent.root().visible = true;
        }
    }

    private static void verifyRejectedRenderer(Fixture fixture, ItemStack source, ItemStack left, ItemStack right,
                                               ItemStack complete, ItemStack neutral) throws ReflectiveOperationException {
        var expectedComplete = fixture.render(complete).getFirst();
        var expectedNeutral = fixture.render(neutral).getFirst();
        var registry = rendererRegistry();
        var original = registry.remove(source.getItem());
        require(original != null, "Missing Crystalite renderer for the rejection control");
        try {
            require(sameSinglePass(fixture.render(left), expectedNeutral) && sameSinglePass(fixture.render(right), expectedComplete),
                    "An unavailable Crystalite renderer did not take the atomic fallback");
        } finally {
            registry.put(source.getItem(), original);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<Item, ArmorRenderer> rendererRegistry() throws ReflectiveOperationException {
        var field = ArmorRendererRegistryImpl.class.getDeclaredField("RENDERERS");
        field.setAccessible(true);
        return (Map<Item, ArmorRenderer>) field.get(null);
    }

    private static boolean sameSinglePass(List<Submission<?>> actual, Submission<?> expected) {
        return actual.size() == 1 && actual.getFirst().type() == expected.type()
                && actual.getFirst().vertices().equals(expected.vertices());
    }

    private static Submission<?> matching(List<Submission<?>> nodes, RenderType type) {
        return nodes.stream().filter(node -> node.type() == type).findFirst().orElseThrow();
    }

    private static List<NativeLayer> nativeLayers(Fixture fixture, ItemStack source) {
        var owner = ArmorRendererRegistryImpl.get(source.getItem());
        require(owner != null, "Better End did not register its helmet renderer");
        var result = new ArrayList<NativeLayer>();
        var collector = new SubmitNodeStorage() {
            @Override
            public SubmitNodeCollection order(int order) {
                return new SubmitNodeCollection(this) {
                    @Override
                    public void submitCustomGeometry(PoseStack pose, RenderType type, CustomGeometryRenderer draw) {
                        var geometry = new EquippedChecks.Recorder();
                        draw.render(pose.last(), geometry);
                        result.add(new NativeLayer(pose.last().copy(), type, List.copyOf(geometry.vertices)));
                    }
                };
            }
        };
        owner.render(fixture.pose(), collector, source, fixture.state(), EquipmentSlot.HEAD, LIGHT, fixture.parent());
        require(result.size() == 2 && result.get(0).type() != result.get(1).type(), "Missing native Crystalite material controls");
        return result;
    }

    private record NativeLayer(PoseStack.Pose pose, RenderType type, List<EquippedChecks.Vertex> vertices) {
    }

    private record Fixture(EquipmentLayerRenderer renderer, HumanoidModel<HumanoidRenderState> armorModel,
                           HumanoidModel<HumanoidRenderState> parent, HumanoidRenderState state, PoseStack pose) {
        List<Submission<?>> render(ItemStack root) {
            return EquippedChecks.render(renderer, armorModel, parent, state, pose, root).nodes;
        }
    }
}
