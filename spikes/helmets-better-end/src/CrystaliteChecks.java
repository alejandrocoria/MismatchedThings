package games.alejandrocoria.mismatchedhelmets.test;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import games.alejandrocoria.helmetspike.CrystaliteHelmetCapture;
import games.alejandrocoria.mismatchedhelmets.client.render.MixedHelmetEquipmentRenderer;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.fabricmc.fabric.impl.client.rendering.ArmorRendererRegistryImpl;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import org.joml.Vector3f;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class CrystaliteChecks {
    private static final int LIGHT = 15728880;
    private static final String BONUS = "tooltip.armor.crystalite_set";
    private static final String IMMUNITY = "tooltip.armor.crystalite_helmet";
    private static int passes;

    private CrystaliteChecks() {
    }

    static ItemStack nativeHelmet() {
        return item("crystalite_helmet");
    }

    static void verify(Minecraft client) throws ReflectiveOperationException {
        var crystalite = nativeHelmet();
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        var source = crystalite.copy();
        var leather = EquippedScene.dyedLeather(client);
        crystalite.set(DataComponents.TRIM, leather.get(DataComponents.TRIM));
        crystalite.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var state = new HumanoidRenderState();
        var outerPose = new PoseStack();
        outerPose.translate(0.7, -0.3, 0.2);
        var parent = new HumanoidModel<HumanoidRenderState>(client.getEntityModels().bakeLayer(ModelLayers.PLAYER));
        parent.root().y = 3;
        parent.head.yRot = 0.8F;
        parent.head.xRot = -0.3F;
        parent.hat.x = 0.55F;
        parent.hat.zRot = 0.14F;
        var wearer = new HumanoidModel<HumanoidRenderState>(client.getEntityModels().bakeLayer(ModelLayers.PLAYER_ARMOR.head()));
        var renderer = renderer(client);
        var owner = ArmorRendererRegistryImpl.get(crystalite.getItem());
        require(owner != null, "Better End native renderer is not registered");
        var nativeLayers = CrystaliteHelmetCapture.nativeLayers(owner, crystalite, state, outerPose, parent, LIGHT);
        var bareLayers = CrystaliteHelmetCapture.nativeLayers(owner, source, state, outerPose, parent, LIGHT);
        require(nativeLayers.size() == 2 && nativeLayers.stream().map(CrystaliteHelmetCapture.Layer::type).toList()
                        .equals(bareLayers.stream().map(CrystaliteHelmetCapture.Layer::type).toList()),
                "Native trim or source foil changed Crystalite's material contract");

        var left = EquippedScene.mix(source, gold);
        var right = EquippedScene.mix(gold, source);
        var both = EquippedScene.mix(source, source);
        var leftNodes = render(renderer, wearer, parent, state, outerPose, left);
        var rightNodes = render(renderer, wearer, parent, state, outerPose, right);
        var bothNodes = render(renderer, wearer, parent, state, outerPose, both);
        var complete = render(renderer, wearer, parent, state, outerPose, EquippedScene.mix(source, EquippedScene.withoutAsset()));
        require(leftNodes.size() == 3 && rightNodes.size() == 3 && bothNodes.size() == 4 && complete.size() == 2,
                "Crystalite lost a material or emitted a partial fallback");

        for (var layer : nativeLayers) {
            var nativeVertices = new Recorder();
            layer.draw().render(layer.pose(), nativeVertices);
            var leftPass = matching(leftNodes, layer.type());
            var rightPass = matching(rightNodes, layer.type());
            var bothPasses = bothNodes.stream().filter(node -> node.type() == layer.type()).toList();
            var full = matching(complete, layer.type());
            require(bothPasses.size() == 2 && leftPass.pose().pose().equals(layer.pose().pose())
                            && rightPass.pose().pose().equals(layer.pose().pose()),
                    "The split did not retain the exact native attachment pose");
            var leftVertices = leftPass.vertices();
            var rightVertices = rightPass.vertices();
            near(area(nativeVertices.points), area(leftVertices) + area(rightVertices));
            near(area(nativeVertices.points), bothPasses.stream().mapToDouble(node -> area(node.vertices())).sum());
            require(full.vertices().equals(nativeVertices.points), "The complete Crystalite fallback diverged from native geometry");

            var reverse = layer.pose().pose().invert(new org.joml.Matrix4f());
            require(leftVertices.stream().allMatch(v -> reverse.transformPosition(v, new Vector3f()).x >= -0.00001F)
                            && rightVertices.stream().allMatch(v -> reverse.transformPosition(v, new Vector3f()).x <= 0.00001F),
                    "Crystalite crossed the head-local seam");
            parent.head.yRot += 0.23F;
            var moved = matching(render(renderer, wearer, parent, state, outerPose, left), layer.type());
            require(!moved.vertices().equals(leftVertices) && leftPass.vertices().equals(leftVertices),
                    "The render queue did not isolate poses for different submissions");
            parent.head.yRot = 0.8F;
        }

        var decorated = EquippedScene.mix(crystalite, leather);
        decorated.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var decorations = render(renderer, wearer, parent, state, outerPose, decorated);
        require(decorations.stream().filter(node -> node.type() == RenderTypes.armorEntityGlint()).count() == 2
                        && decorations.stream().filter(node -> node.sprite() != null).count() == 1
                        && decorations.stream().anyMatch(node -> node.color() == 0xFF3366CC),
                "Mixed root foil or the ordinary side dye/trim was lost");
        require(ItemStack.matches(crystalite, MixedHelmetStructure.validData(decorated).orElseThrow().left().source()),
                "Capture changed the saved Crystalite source");

        CrystaliteHelmetCapture.rejectForTest = true;
        try {
            for (var root : List.of(left, right)) {
                var fallback = render(renderer, wearer, parent, state, outerPose, root);
                require(fallback.size() == 1 && nativeLayers.stream().noneMatch(layer -> layer.type() == fallback.getFirst().type())
                                && !fallback.getFirst().vertices().isEmpty(),
                        "A rejected Crystalite capture leaked partial submissions or made the helmet disappear");
            }
        } finally {
            CrystaliteHelmetCapture.rejectForTest = false;
        }
        tooltips(client, crystalite, left, right, both);
        passes++;
    }

    static void afterReload() throws IOException {
        require(passes == 2, "Skipped Crystalite checks before or after reload");
        Files.writeString(Path.of("crystalite-spike.ok"),
                "Native layers, head/hat pose, both halves, complete fallback, decorations and tooltips passed twice\n");
    }

    private static void tooltips(Minecraft client, ItemStack... helmets) {
        var slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        var player = client.player;
        var original = slots.stream().map(player::getItemBySlot).toList();
        var context = Item.TooltipContext.of(client.level);
        String immunity = Component.translatable(IMMUNITY).getString();
        String bonus = Component.translatable(BONUS).getString();
        try {
            player.setItemSlot(EquipmentSlot.CHEST, item("crystalite_chestplate"));
            player.setItemSlot(EquipmentSlot.LEGS, item("crystalite_leggings"));
            for (var helmet : helmets) {
                player.setItemSlot(EquipmentSlot.HEAD, helmet);
                for (boolean complete : List.of(false, true)) {
                    player.setItemSlot(EquipmentSlot.FEET, complete ? item("crystalite_boots") : ItemStack.EMPTY);
                    for (var flag : List.of(TooltipFlag.NORMAL, TooltipFlag.ADVANCED)) {
                        var tooltip = helmet.getTooltipLines(context, player, flag);
                        require(tooltip.stream().anyMatch(line -> line.getString().equals(immunity)),
                                "Native blindness-immunity line did not reach the tooltip");
                        var lines = tooltip.stream().filter(line -> line.getString().equals(bonus)).toList();
                        var expected = complete ? ChatFormatting.BLUE : ChatFormatting.DARK_GRAY;
                        require(lines.size() == 1 && lines.getFirst().getStyle().getColor().getValue() == expected.getColor(),
                                "Crystalite set tooltip lost its native count or color");
                    }
                }
            }
        } finally {
            for (int index = 0; index < slots.size(); index++) {
                player.setItemSlot(slots.get(index), original.get(index));
            }
        }
    }

    private static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.parse("betterend:" + id)).orElseThrow());
    }

    private static EquipmentLayerRenderer renderer(Minecraft client) throws ReflectiveOperationException {
        var dispatcher = client.getEntityRenderDispatcher();
        var assets = EntityRenderDispatcher.class.getDeclaredField("equipmentAssets");
        assets.setAccessible(true);
        var atlases = EntityRenderDispatcher.class.getDeclaredField("atlasManager");
        atlases.setAccessible(true);
        return new EquipmentLayerRenderer((EquipmentAssetManager) assets.get(dispatcher),
                ((AtlasManager) atlases.get(dispatcher)).getAtlasOrThrow(AtlasIds.ARMOR_TRIMS));
    }

    private static List<Node<?>> render(EquipmentLayerRenderer renderer, HumanoidModel<HumanoidRenderState> wearer,
                                         HumanoidModel<?> parent, HumanoidRenderState state, PoseStack pose, ItemStack root) {
        var capture = new SubmitNodeStorage() {
            final List<Node<?>> nodes = new ArrayList<>();

            @Override
            public SubmitNodeCollection order(int order) {
                return new SubmitNodeCollection(this) {
                    @Override
                    public <S> void submitModel(Model<? super S> model, S state, PoseStack pose, RenderType type,
                                                int light, int overlay, int color, TextureAtlasSprite sprite,
                                                int outline, ModelFeatureRenderer.CrumblingOverlay crumbling) {
                        nodes.add(new Node<>(model, state, pose.last().copy(), type, color, sprite));
                    }
                };
            }
        };
        CrystaliteHelmetCapture.withParent(parent, () -> MixedHelmetEquipmentRenderer.render(renderer, wearer, state,
                EquipmentClientInfo.LayerType.HUMANOID, MixedHelmetStructure.validData(root).orElseThrow(), root,
                pose, capture, LIGHT, 0));
        return capture.nodes;
    }

    private static Node<?> matching(List<Node<?>> nodes, RenderType type) {
        return nodes.stream().filter(node -> node.type() == type).findFirst().orElseThrow();
    }

    private static double area(List<Vector3f> points) {
        require(!points.isEmpty() && points.size() % 4 == 0, "Missing or incomplete helmet quads");
        double result = 0;
        for (int index = 0; index < points.size(); index += 4) {
            var a = points.get(index);
            var b = points.get(index + 1).sub(a, new Vector3f());
            var c = points.get(index + 2).sub(a, new Vector3f());
            var d = points.get(index + 3).sub(a, new Vector3f());
            result += (b.cross(c, new Vector3f()).length() + c.cross(d, new Vector3f()).length()) / 2.0;
        }
        return result;
    }

    private static void near(double expected, double actual) {
        require(Math.abs(expected - actual) < 0.00001, "The Crystalite split lost or duplicated surfaces");
    }

    private record Node<S>(Model<? super S> model, S state, PoseStack.Pose pose, RenderType type, int color,
                           TextureAtlasSprite sprite) {
        List<Vector3f> vertices() {
            var recorder = new Recorder();
            var stack = new PoseStack();
            stack.last().set(pose);
            model.setupAnim(state);
            model.renderToBuffer(stack, recorder, LIGHT, OverlayTexture.NO_OVERLAY);
            return recorder.points;
        }
    }

    private static final class Recorder implements VertexConsumer {
        final List<Vector3f> points = new ArrayList<>();

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light,
                              float nx, float ny, float nz) {
            points.add(new Vector3f(x, y, z));
        }

        @Override public VertexConsumer addVertex(float x, float y, float z) { return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setColor(int color) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        @Override public VertexConsumer setLineWidth(float width) { return this; }
    }
}
