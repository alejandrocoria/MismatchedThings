package games.alejandrocoria.mismatchedhelmets.test;

import com.autovw.advancednetherite.core.util.ModTooltips;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import games.alejandrocoria.mismatchedhelmets.client.render.HeadGeometry;
import games.alejandrocoria.mismatchedhelmets.client.render.MixedHelmetEquipmentRenderer;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.object.armorstand.ArmorStandArmorModel;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.core.Direction;
import net.minecraft.core.Rotations;
import net.minecraft.core.component.DataComponents;
import net.minecraft.data.AtlasIds;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class EquippedChecks {
    private static final int LIGHT = 15728880;
    private static final int OUTLINE = 0xFF123456;
    private static final EquipmentClientInfo.LayerType HUMANOID = EquipmentClientInfo.LayerType.HUMANOID;

    private EquippedChecks() {
    }

    static ModelPart verify(Minecraft client) throws ReflectiveOperationException {
        var models = client.getEntityModels();
        var standing = new HumanoidRenderState();
        var crouching = new HumanoidRenderState();
        crouching.isCrouching = true;
        crouching.yRot = 48;
        crouching.xRot = -25;
        var swimming = new HumanoidRenderState();
        swimming.swimAmount = 1;
        swimming.ageInTicks = 32;
        swimming.xRot = 29;
        check(new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_ARMOR.head())), crouching, standing);
        check(new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_SLIM_ARMOR.head())), swimming, crouching);
        check(new HumanoidModel<>(models.bakeLayer(ModelLayers.ZOMBIE_BABY_ARMOR.head())), crouching, swimming);

        var stand = new ArmorStandRenderState();
        stand.headPose = new Rotations(23, 35, -8);
        stand.bodyPose = new Rotations(-10, 20, 12);
        var alternateStand = new ArmorStandRenderState();
        alternateStand.headPose = new Rotations(-20, 12, 9);
        check(new ArmorStandArmorModel(models.bakeLayer(ModelLayers.ARMOR_STAND_ARMOR.head())), stand, alternateStand);
        check(new ArmorStandArmorModel(models.bakeLayer(ModelLayers.ARMOR_STAND_SMALL_ARMOR.head())), stand, alternateStand);

        seamAndChild();
        nativePasses(client);
        routing(client);
        if (Boolean.getBoolean("helmets.test.betterend")) {
            BetterEndTooltips.verify(client);
        }
        ModelPart last = null;
        for (int index = 0; index < 130; index++) {
            var model = new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_ARMOR.head()));
            HeadGeometry.splitView(model, true);
            last = model.head;
        }
        require(cache().size() == 128 && cached(last), "Reference geometry must be cached with a fixed bound");
        return last;
    }

    static boolean cached(ModelPart part) throws ReflectiveOperationException {
        return cache().containsKey(part);
    }

    private static Map<?, ?> cache() throws ReflectiveOperationException {
        var field = HeadGeometry.class.getDeclaredField("CACHE");
        field.setAccessible(true);
        return (Map<?, ?>) field.get(null);
    }

    private static <S> void check(Model<S> model, S firstState, S secondState) {
        String originalGeometry = geometry(model.root());
        var nativeVertices = vertices(model, firstState);
        var originalPose = model.root().getAllParts().stream().map(Pose::capture).toList();
        var left = HeadGeometry.splitView(model, true);
        var right = HeadGeometry.splitView(model, false);
        var first = vertices(left, firstState);
        var second = vertices(right, firstState);
        require(!first.isEmpty() && !second.isEmpty(), "A supported model produced an empty half");
        close(area(nativeVertices), area(first) + area(second), "The cut lost or duplicated surfaces");
        require(!first.equals(vertices(left, secondState)), "Deferred view ignored another live pose");
        require(first.equals(vertices(left, firstState)), "A queued pose contaminated a later submission");
        require(originalGeometry.equals(geometry(model.root()))
                        && originalPose.equals(model.root().getAllParts().stream().map(Pose::capture).toList()),
                "Rendering altered the native model geometry or pose");
    }

    private static void seamAndChild() {
        var mesh = HumanoidModel.createArmorMeshSet(CubeDeformation.NONE, new CubeDeformation(0.5F)).head();
        mesh.getRoot().getChild("head").addOrReplaceChild("ornament",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4, -1, -1, 8, 2, 2),
                PartPose.offsetAndRotation(1, -9, 0, 0.1F, 0.4F, 0.15F));
        var model = new HumanoidModel<HumanoidRenderState>(LayerDefinition.create(mesh, 64, 32).bakeRoot()) {
            @Override
            public void setupAnim(HumanoidRenderState state) {
                super.setupAnim(state);
                head.getChild("ornament").zRot += state.ageInTicks * 0.035F;
            }
        };
        var firstState = new HumanoidRenderState();
        var secondState = new HumanoidRenderState();
        secondState.ageInTicks = 13;
        check(model, firstState, secondState);
        var left = HeadGeometry.splitView(model, true);
        var geometry = geometry(left.root());
        left.setupAnim(secondState);
        var animated = left.root().getChild("head").getChild("ornament");
        require(near(animated.zRot, model.head.getChild("ornament").getInitialPose().zRot() + 13 * 0.035F)
                        && geometry.equals(geometry(left.root())),
                "The clipped child lost its live pose or was recut in animated space");

        var plain = new HumanoidModel<HumanoidRenderState>(LayerDefinition.create(
                HumanoidModel.createArmorMeshSet(CubeDeformation.NONE, new CubeDeformation(0.5F)).head(), 64, 32).bakeRoot());
        var edges = new ArrayList<ModelPart.Vertex>();
        plain.head.visit(new PoseStack(), (pose, path, index, cube) -> {
            for (var polygon : cube.polygons) {
                var vertices = polygon.vertices();
                for (int edge = 0; edge < vertices.length; edge++) {
                    var from = vertices[edge];
                    var to = vertices[(edge + 1) % vertices.length];
                    if (from.x() * to.x() < 0) {
                        float t = -from.x() / (to.x() - from.x());
                        edges.add(new ModelPart.Vertex(0, mix(from.y(), to.y(), t), mix(from.z(), to.z(), t),
                                mix(from.u(), to.u(), t), mix(from.v(), to.v(), t)));
                    }
                }
            }
        });
        var seam = new ArrayList<ModelPart.Vertex>();
        HeadGeometry.splitView(plain, true).root().visit(new PoseStack(), (pose, path, index, cube) -> {
            for (var face : cube.polygons) {
                for (var vertex : face.vertices()) {
                    require(vertex.x() >= -0.00001F, "Anatomical left contains vertices on the opposite side");
                    if (near(vertex.x(), 0)) {
                        seam.add(vertex);
                    }
                }
            }
        });
        require(!seam.isEmpty() && seam.stream().allMatch(vertex -> edges.stream().anyMatch(edge ->
                near(vertex.y(), edge.y()) && near(vertex.z(), edge.z()) && near(vertex.u(), edge.u()) && near(vertex.v(), edge.v()))),
                "A new seam vertex did not interpolate its native edge UVs");
    }

    private static void nativePasses(Minecraft client) throws ReflectiveOperationException {
        var renderer = equipmentRenderer(client);
        var model = new HumanoidModel<HumanoidRenderState>(client.getEntityModels().bakeLayer(ModelLayers.PLAYER_ARMOR.head()));
        var leather = EquippedScene.dyedLeather(client);
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        var root = EquippedScene.mix(leather, gold);
        root.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var split = render(renderer, model, root);
        require(split.nodes.size() == 6 && split.nodes.stream().filter(node -> node.type() == RenderTypes.armorEntityGlint()).count() == 2,
                "The native material, trim or root-foil passes were lost");
        require(split.nodes.stream().anyMatch(node -> node.color() == 0xFF3366CC)
                        && split.nodes.stream().anyMatch(node -> node.sprite() != null)
                        && split.nodes.stream().allMatch(node -> node.light() == LIGHT && node.outline() == OUTLINE
                                                         && node.overlay() == OverlayTexture.NO_OVERLAY),
                "The helmet changed native dye, trim, light, outline or overlay data");
        require(ItemStack.matches(leather, MixedHelmetStructure.validData(root).orElseThrow().left().source()),
                "The renderer changed the saved source components");

        if (Boolean.getBoolean("helmets.test.advancednetherite")) {
            advancedNetherite(client, renderer, model, gold);
        }

        var missing = EquippedScene.withoutAsset();
        var complete = render(renderer, model, EquippedScene.mix(gold, missing));
        var neutral = render(renderer, model, EquippedScene.mix(missing, gold));
        var goldPass = nativeMaterial(renderer, model, gold);
        var ironPass = nativeMaterial(renderer, model, new ItemStack(Items.IRON_HELMET));
        require(complete.nodes.size() == 1 && complete.nodes.getFirst().type() == goldPass.type(),
                "A missing right source did not keep only the complete left material");
        close(area(goldPass.vertices()), area(complete.nodes.getFirst().vertices()), "Complete owner lost part of its head");
        require(neutral.nodes.size() == 1 && neutral.nodes.getFirst().type() == ironPass.type()
                        && !neutral.nodes.getFirst().vertices().isEmpty(),
                "A missing left source did not use the neutral helmet");

        var empty = new ModelPart(List.of(), Map.of());
        var customCube = new ModelPart.Cube(0, 0, -4, -8, -4, 8, 8, 8, 0, 0, 0, false, 64, 32,
                EnumSet.allOf(Direction.class)) {};
        var customModel = new HumanoidModel<HumanoidRenderState>(new ModelPart(List.of(), Map.of(
                "head", new ModelPart(List.of(customCube), Map.of("hat", empty)), "body", empty,
                "left_arm", empty, "right_arm", empty, "left_leg", empty, "right_leg", empty)));
        var customNative = nativeMaterial(renderer, customModel, gold);
        var customMixed = render(renderer, customModel, EquippedScene.mix(gold, new ItemStack(Items.IRON_HELMET)));
        require(customMixed.nodes.size() == 1 && customMixed.nodes.getFirst().type() == customNative.type(),
                "A custom cube compiler did not select the complete left appearance");
        close(area(customNative.vertices()), area(customMixed.nodes.getFirst().vertices()), "Custom fallback clipped the head");
    }

    private static void advancedNetherite(Minecraft client, EquipmentLayerRenderer renderer,
                                           HumanoidModel<HumanoidRenderState> model, ItemStack gold) {
        var source = EquippedScene.trimmedAdvancedNetherite(client);
        var advancedMaterial = nativeMaterial(renderer, model, source).type();
        var goldMaterial = nativeMaterial(renderer, model, gold).type();
        var context = Item.TooltipContext.of(client.level);
        require(!client.hasShiftDown() && source.getTooltipLines(context, client.player, TooltipFlag.NORMAL)
                                               .contains(ModTooltips.SHIFT_KEY_TOOLTIP),
                "The native helmet did not provide the expected tooltip control");
        for (var root : List.of(EquippedScene.mix(source, gold), EquippedScene.mix(gold, source))) {
            var passes = render(renderer, model, root).nodes;
            require(passes.stream().anyMatch(node -> node.type() == advancedMaterial && !node.vertices().isEmpty())
                            && passes.stream().anyMatch(node -> node.type() == goldMaterial && !node.vertices().isEmpty())
                            && passes.stream().anyMatch(node -> node.sprite() != null && !node.vertices().isEmpty()),
                    "Mixed helmet lost a native material or the Advanced Netherite trim");
            require(root.getTooltipLines(context, client.player, TooltipFlag.NORMAL).contains(ModTooltips.SHIFT_KEY_TOOLTIP),
                    "The Advanced Netherite source tooltip did not reach the mixed helmet");
        }
    }

    private static Capture render(EquipmentLayerRenderer renderer, HumanoidModel<HumanoidRenderState> model, ItemStack root) {
        return render(renderer, model, model, new HumanoidRenderState(), new PoseStack(), root);
    }

    static Capture render(EquipmentLayerRenderer renderer, HumanoidModel<HumanoidRenderState> model, HumanoidModel<?> parent,
                          HumanoidRenderState state, PoseStack pose, ItemStack root) {
        var result = new Capture();
        MixedHelmetEquipmentRenderer.render(renderer, model, parent, state, HUMANOID,
                MixedHelmetStructure.validData(root).orElseThrow(), root, pose, result, LIGHT, OUTLINE);
        return result;
    }

    static EquipmentLayerRenderer equipmentRenderer(Minecraft client) throws ReflectiveOperationException {
        var dispatcher = client.getEntityRenderDispatcher();
        var assets = EntityRenderDispatcher.class.getDeclaredField("equipmentAssets");
        assets.setAccessible(true);
        var atlases = EntityRenderDispatcher.class.getDeclaredField("atlasManager");
        atlases.setAccessible(true);
        return new EquipmentLayerRenderer((EquipmentAssetManager) assets.get(dispatcher),
                ((AtlasManager) atlases.get(dispatcher)).getAtlasOrThrow(AtlasIds.ARMOR_TRIMS));
    }

    private static Submission<?> nativeMaterial(EquipmentLayerRenderer renderer, HumanoidModel<HumanoidRenderState> model,
                                                ItemStack stack) {
        return nativeDraws(renderer, model, stack).nodes.getFirst();
    }

    static Capture nativeDraws(EquipmentLayerRenderer renderer, HumanoidModel<HumanoidRenderState> model, ItemStack stack) {
        var capture = new Capture();
        var equipment = stack.get(DataComponents.EQUIPPABLE);
        renderer.renderLayers(HUMANOID, equipment.assetId().orElseThrow(), model, new HumanoidRenderState(),
                stack, new PoseStack(), capture, LIGHT, OUTLINE);
        return capture;
    }

    private static void routing(Minecraft client) {
        var root = EquippedScene.mix(EquippedScene.withoutAsset(), new ItemStack(Items.GOLDEN_HELMET));
        require(HumanoidArmorLayer.shouldRender(root, EquipmentSlot.HEAD)
                        && !HumanoidArmorLayer.shouldRender(root, EquipmentSlot.LEGS),
                "The asset-less helmet was lost before fallback or admitted in another slot");
        var dispatcher = client.getEntityRenderDispatcher();
        var stand = new ArmorStand(EntityType.ARMOR_STAND, client.level);
        stand.setItemSlot(EquipmentSlot.HEAD, root);
        assertArmorRoute(root, (HumanoidRenderState) dispatcher.extractEntity(stand, 0));
        stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CARVED_PUMPKIN));
        require(!((HumanoidRenderState) dispatcher.extractEntity(stand, 0)).headItem.isEmpty(),
                "An ordinary pumpkin no longer uses the generic head layer");

        var player = client.player;
        var original = player.getItemBySlot(EquipmentSlot.HEAD);
        try {
            player.setItemSlot(EquipmentSlot.HEAD, root);
            assertArmorRoute(root, (HumanoidRenderState) dispatcher.extractEntity(player, 1));
        } finally {
            player.setItemSlot(EquipmentSlot.HEAD, original);
        }
    }

    private static void assertArmorRoute(ItemStack expected, HumanoidRenderState state) {
        require(state.headItem.isEmpty() && state.wornHeadType == null && ItemStack.matches(state.headEquipment, expected),
                "The mixed helmet entered the generic head layer or lost the armor route");
    }

    private static float mix(float first, float second, float t) {
        return first + (second - first) * t;
    }

    private static boolean near(float first, float second) {
        return Math.abs(first - second) < 0.00001F;
    }

    private static <S> List<Vertex> vertices(Model<? super S> model, S state) {
        return vertices(model, state, new PoseStack());
    }

    private static <S> List<Vertex> vertices(Model<? super S> model, S state, PoseStack pose) {
        var recorder = new Recorder();
        model.setupAnim(state);
        model.renderToBuffer(pose, recorder, LIGHT, OverlayTexture.NO_OVERLAY);
        return List.copyOf(recorder.vertices);
    }

    private static String geometry(ModelPart root) {
        var result = new StringBuilder();
        root.visit(new PoseStack(), (pose, path, index, cube) -> {
            result.append(path);
            for (var face : cube.polygons) {
                for (var vertex : face.vertices()) {
                    result.append(vertex);
                }
            }
        });
        return result.toString();
    }

    static double area(List<Vertex> vertices) {
        double result = 0;
        require(vertices.size() % 4 == 0, "Incomplete native quad");
        for (int index = 0; index < vertices.size(); index += 4) {
            var a = vertices.get(index).position();
            var b = vertices.get(index + 1).position().sub(a);
            var c = vertices.get(index + 2).position().sub(a);
            var d = vertices.get(index + 3).position().sub(a);
            result += b.cross(c, new Vector3f()).length() / 2.0;
            result += c.cross(d, new Vector3f()).length() / 2.0;
        }
        return result;
    }

    static void close(double expected, double actual, String message) {
        require(Math.abs(expected - actual) < 0.00001, message + " (" + expected + " vs " + actual + ")");
    }

    private record Pose(PartPose transform, boolean visible, boolean skipDraw) {
        static Pose capture(ModelPart part) {
            return new Pose(new PartPose(part.x, part.y, part.z, part.xRot, part.yRot, part.zRot,
                    part.xScale, part.yScale, part.zScale), part.visible, part.skipDraw);
        }
    }

    record Vertex(float x, float y, float z, float u, float v) {
        Vector3f position() {
            return new Vector3f(x, y, z);
        }
    }

    static final class Recorder implements VertexConsumer {
        final List<Vertex> vertices = new ArrayList<>();

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light,
                              float nx, float ny, float nz) {
            vertices.add(new Vertex(x, y, z, u, v));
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

    static final class Capture extends SubmitNodeStorage {
        final List<Submission<?>> nodes = new ArrayList<>();

        @Override
        public SubmitNodeCollection order(int order) {
            return new SubmitNodeCollection(this) {
                @Override
                public <S> void submitModel(Model<? super S> model, S state, PoseStack pose, RenderType type,
                                            int light, int overlay, int color, TextureAtlasSprite sprite,
                                            int outline, ModelFeatureRenderer.CrumblingOverlay crumbling) {
                    nodes.add(new Submission<>(model, state, pose.last().copy(), type, light, overlay, color, sprite, outline));
                }
            };
        }
    }

    record Submission<S>(Model<? super S> model, S state, PoseStack.Pose pose, RenderType type, int light, int overlay,
                         int color, TextureAtlasSprite sprite, int outline) {
        List<Vertex> vertices() {
            var stack = new PoseStack();
            stack.last().set(pose);
            return EquippedChecks.vertices(model, state, stack);
        }
    }
}
