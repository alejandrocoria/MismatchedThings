package games.alejandrocoria.helmetprobe.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import games.alejandrocoria.helmetprobe.ProbeData;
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
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.Rotations;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static games.alejandrocoria.helmetprobe.Reports.require;

public final class HeadChecks {
    private HeadChecks() {}

    public static void run(Minecraft client) throws ReflectiveOperationException {
        var models = client.getEntityModels();
        var state = new HumanoidRenderState();
        state.entityType = EntityType.ZOMBIE;
        state.yRot = 48;
        state.xRot = -25;
        state.isCrouching = true;
        check(new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_ARMOR.head())), state);
        state.isCrouching = false;
        state.swimAmount = 1;
        state.ageInTicks = 32;
        check(new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_SLIM_ARMOR.head())), state);
        state.isBaby = true;
        check(new HumanoidModel<>(models.bakeLayer(ModelLayers.ZOMBIE_BABY_ARMOR.head())), state);

        var stand = new ArmorStandRenderState();
        stand.entityType = EntityType.ARMOR_STAND;
        stand.headPose = new Rotations(23, 35, -8);
        stand.bodyPose = new Rotations(-10, 20, 12);
        check(new ArmorStandArmorModel(models.bakeLayer(ModelLayers.ARMOR_STAND_ARMOR.head())), stand);
        stand.isBaby = true;
        stand.isSmall = true;
        check(new ArmorStandArmorModel(models.bakeLayer(ModelLayers.ARMOR_STAND_SMALL_ARMOR.head())), stand);

        hierarchy();
        nativePasses(client);
        routing(client);
        ItemChecks.run(client);
        require(HeadGeometry.size() > 0 && HeadGeometry.size() <= 128, "Geometry cache escaped its bound");
    }

    private static <S> void check(Model<S> model, S state) {
        String original = geometry(model.root());
        Model<S> left = HeadGeometry.view(model, true);
        Model<S> right = HeadGeometry.view(model, false);
        var nativeVertices = vertices(model, state);
        var first = vertices(left, state);
        var second = vertices(right, state);
        require(!first.isEmpty() && !second.isEmpty(), "An empty helmet half escaped preflight");
        close(area(nativeVertices), area(first) + area(second), "Lost/duplicated head surfaces");
        require(first.equals(vertices(left, state)), "Queued A/B/A pose changed the first view");
        require(original.equals(geometry(model.root())), "Native geometry was mutated");
    }

    private static void hierarchy() {
        var mesh = HumanoidModel.createArmorMeshSet(CubeDeformation.NONE, new CubeDeformation(0.5F)).head();
        mesh.getRoot().getChild("head").addOrReplaceChild("ornament",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4, -1, -1, 8, 2, 2),
                PartPose.offsetAndRotation(1, -9, 0, 0.1F, 0.4F, 0.15F));
        var model = new HumanoidModel<HumanoidRenderState>(LayerDefinition.create(mesh, 64, 32).bakeRoot());
        var state = new HumanoidRenderState();
        Model<HumanoidRenderState> left = HeadGeometry.view(model, true);
        var first = vertices(left, state);
        String cut = geometry(left.root());
        var child = model.head.getChild("ornament");
        child.x += 2;
        child.zRot += 0.4F;
        state.yRot = 63;
        state.xRot = -30;
        require(!first.equals(vertices(left, state)), "Live head/child animation was frozen");
        require(cut.equals(geometry(left.root())), "Animation recut geometry instead of moving the owned view");
        check(model, state);

        // Every new seam vertex must interpolate the UVs of a native edge at the same point.
        var plain = new HumanoidModel<HumanoidRenderState>(LayerDefinition.create(
                HumanoidModel.createArmorMeshSet(CubeDeformation.NONE, new CubeDeformation(0.5F)).head(), 64, 32).bakeRoot());
        var view = HeadGeometry.view(plain, true);
        var edges = new ArrayList<ModelPart.Vertex>();
        plain.head.visit(new PoseStack(), (pose, path, index, cube) -> {
            for (var polygon : cube.polygons) {
                var vertices = polygon.vertices();
                for (int edge = 0; edge < vertices.length; edge++) {
                    var from = vertices[edge];
                    var to = vertices[(edge + 1) % vertices.length];
                    if (from.x() * to.x() < 0) {
                        float t = -from.x() / (to.x() - from.x());
                        edges.add(new ModelPart.Vertex(0, lerp(from.y(), to.y(), t), lerp(from.z(), to.z(), t),
                                lerp(from.u(), to.u(), t), lerp(from.v(), to.v(), t)));
                    }
                }
            }
        });
        var seam = new ArrayList<ModelPart.Vertex>();
        view.root().visit(new PoseStack(), (pose, path, index, cube) -> {
            for (var polygon : cube.polygons) {
                for (var vertex : polygon.vertices()) {
                    require(vertex.x() >= -0.00001F, "Anatomical left contains right-hand vertices");
                    if (Math.abs(vertex.x()) < 0.00001F) {
                        seam.add(vertex);
                    }
                }
            }
        });
        require(!seam.isEmpty() && seam.stream().allMatch(vertex -> edges.stream().anyMatch(edge ->
                near(vertex.y(), edge.y()) && near(vertex.z(), edge.z()) && near(vertex.u(), edge.u())
                        && near(vertex.v(), edge.v()))), "Cut changed native seam UVs");
    }

    private static float lerp(float from, float to, float t) {
        return (1 - t) * from + t * to;
    }

    private static boolean near(float first, float second) {
        return Math.abs(first - second) < 0.00001F;
    }

    private static void nativePasses(Minecraft client) {
        var model = new HumanoidModel<HumanoidRenderState>(client.getEntityModels().bakeLayer(ModelLayers.ZOMBIE_ARMOR.head()));
        var leather = new ItemStack(Items.LEATHER_HELMET);
        leather.set(DataComponents.DYED_COLOR, new DyedItemColor(0x3366CC));
        var registries = client.level.registryAccess();
        leather.set(DataComponents.TRIM, new ArmorTrim(registries.lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.IRON),
                registries.lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.SENTRY)));
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        var root = ProbeData.root(leather, gold);
        root.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var capture = render(model, root);
        require(capture.nodes.size() == 6, "Native dye/overlay/trim/foil passes did not survive head composition");
        require(capture.nodes.stream().anyMatch(node -> node.color() == 0xFF3366CC), "Lost native leather dye");
        require(capture.nodes.stream().anyMatch(node -> node.sprite() != null), "Lost native trim sprite");
        require(capture.nodes.stream().allMatch(node -> node.outline() == 0xFF123456), "Lost outline");
        require(ItemStack.matches(leather, root.get(ProbeData.TYPE).left()), "Rendering changed the stored source");

        var missing = new ItemStack(Items.IRON_HELMET);
        missing.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
                .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.parse("helmet_probe:absent"))).build());
        int owners = HeadRenderer.owners;
        render(model, ProbeData.root(gold, missing));
        require(HeadRenderer.owners == owners + 1, "Missing inverse source did not choose complete owner");
        int neutrals = HeadRenderer.neutrals;
        var neutral = render(model, ProbeData.root(missing, gold));
        require(HeadRenderer.neutrals == neutrals + 1 && !neutral.nodes.isEmpty(), "Missing owner did not choose neutral");

        var empty = new ModelPart(List.of(), Map.of());
        var unsupported = new ModelPart.Cube(0, 0, -4, -8, -4, 8, 8, 8, 0, 0, 0, false, 64, 32,
                Set.of(net.minecraft.core.Direction.values())) {};
        var custom = new HumanoidModel<HumanoidRenderState>(new ModelPart(List.of(), Map.of(
                "head", new ModelPart(List.of(unsupported), Map.of("hat", empty)), "body", empty,
                "left_arm", empty, "right_arm", empty, "left_leg", empty, "right_leg", empty)));
        owners = HeadRenderer.owners;
        render(custom, root);
        require(HeadRenderer.owners == owners + 1, "Custom cube compiler escaped the full-owner fallback");
    }

    private static HeadRenderer.Capture render(Model<HumanoidRenderState> model, ItemStack root) {
        var result = new HeadRenderer.Capture();
        HeadRenderer.render(HeadRenderer.nativeRenderer, model, new HumanoidRenderState(), EquipmentClientInfo.LayerType.HUMANOID,
                root, new PoseStack(), result, 15728880, 0xFF123456);
        return result;
    }

    private static void routing(Minecraft client) {
        var source = new ItemStack(Items.IRON_HELMET);
        source.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).build());
        var root = ProbeData.root(source, new ItemStack(Items.GOLDEN_HELMET));
        root.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).build());
        require(HumanoidArmorLayer.shouldRender(root, EquipmentSlot.HEAD), "Missing asset removed candidate before fallback");
        var entity = new ArmorStand(EntityType.ARMOR_STAND, client.level);
        entity.setItemSlot(EquipmentSlot.HEAD, root);
        var renderer = (ArmorStandRenderer) (Object) client.getEntityRenderDispatcher().getRenderer(entity);
        var state = renderer.createRenderState();
        renderer.extractRenderState(entity, state, 0);
        require(state.headItem.isEmpty() && state.wornHeadType == null && state.headEquipment.has(ProbeData.TYPE),
                "Mixed helmet also entered CustomHeadLayer or lost armor routing");
        entity.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CARVED_PUMPKIN));
        renderer.extractRenderState(entity, state, 0);
        require(!state.headItem.isEmpty(), "Ordinary pumpkin rendering was changed");
    }

    public static <S> List<Vertex> vertices(Model<? super S> model, S state) {
        var recorder = new Recorder();
        model.setupAnim(state);
        model.renderToBuffer(new PoseStack(), recorder, 15728880, 0);
        return List.copyOf(recorder.vertices);
    }

    private static String geometry(ModelPart root) {
        var result = new StringBuilder();
        root.visit(new PoseStack(), (pose, path, index, cube) -> {
            result.append(path);
            for (var polygon : cube.polygons) {
                for (var vertex : polygon.vertices()) { result.append(vertex); }
            }
        });
        return result.toString();
    }

    private static double area(List<Vertex> vertices) {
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

    private static void close(double expected, double actual, String message) {
        require(Math.abs(expected - actual) < 0.00001, message + ": " + expected + " != " + actual);
    }

    public record Vertex(float x, float y, float z, float u, float v) {
        Vector3f position() { return new Vector3f(x, y, z); }
    }

    private static final class Recorder implements VertexConsumer {
        private final List<Vertex> vertices = new ArrayList<>();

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
}
