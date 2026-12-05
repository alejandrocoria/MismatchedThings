package games.alejandrocoria.mismatchedhelmets.test;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import games.alejandrocoria.mismatchedhelmets.client.render.HeadGeometry;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.data.MixedHelmetData;
import games.alejandrocoria.mismatchedhelmets.test.oritech.mixin.LevelRenderStateProbe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class ExoHelmetProbe {
    private static final int LIGHT = 15728880;
    private static final Identifier EXO_HELMET = Identifier.parse("oritech:exo_helmet");

    private ExoHelmetProbe() {
    }

    static ItemStack nativeHelmet() {
        return new ItemStack(BuiltInRegistries.ITEM.get(EXO_HELMET).orElseThrow());
    }

    private static boolean isExo(ItemStack stack) {
        return EXO_HELMET.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public static <S extends HumanoidRenderState> boolean render(EquipmentLayerRenderer renderer, HumanoidModel<S> model,
            S state, LayerType layer, MixedHelmetData data, ItemStack root, PoseStack pose, SubmitNodeCollector destination,
            int light, int outline) {
        var left = data.left().source();
        var right = data.right().source();
        if (!(state instanceof AvatarRenderState) || layer != LayerType.HUMANOID
                || !(isExo(left) || isExo(right))) {
            return false;
        }
        left.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, root.hasFoil());
        right.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, root.hasFoil());
        var first = prepare(renderer, model, state, left, pose, light, outline, true);
        var second = prepare(renderer, model, state, right, pose, light, outline, false);
        if (first != null && second != null) {
            first.submit(destination);
            second.submit(destination);
            return true;
        }
        if (isExo(left)) {
            var full = prepare(renderer, model, state, left, pose, light, outline, null);
            if (full != null) {
                full.submit(destination);
                return true;
            }
        }
        return false;
    }

    private static <S extends HumanoidRenderState> Draw prepare(EquipmentLayerRenderer renderer, HumanoidModel<S> model,
            S state, ItemStack stack, PoseStack pose, int light, int outline, Boolean left) {
        try {
            if (isExo(stack)) {
                return capture(Minecraft.getInstance(), stack, state, pose, left);
            }
            var equipped = stack.get(DataComponents.EQUIPPABLE);
            if (equipped == null || equipped.assetId().isEmpty()) {
                return null;
            }
            var buffer = new Collector();
            renderer.renderLayers(LayerType.HUMANOID, equipped.assetId().orElseThrow(), model, state, stack, pose, buffer, light, outline);
            if (!buffer.custom.isEmpty() || buffer.models.isEmpty() || !buffer.supported()) {
                return null;
            }
            var halves = buffer.models.stream().map(draw -> draw.split(Boolean.TRUE.equals(left))).toList();
            return destination -> halves.forEach(draw -> draw.submit(destination));
        } catch (IllegalArgumentException unsupported) {
            return null;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static GeoDraw capture(Minecraft client, ItemStack source, HumanoidRenderState poseState, PoseStack pose, Boolean left) {
        // The disposable gallery and this probe use the local player's avatar only.
        var wearer = Objects.requireNonNull(client.player);
        var state = (HumanoidRenderState) client.getEntityRenderDispatcher().extractEntity(wearer, 1);
        var rig = new HumanoidModel<HumanoidRenderState>(client.getEntityModels().bakeLayer(ModelLayers.PLAYER_ARMOR.head()));
        rig.setupAnim(poseState);
        var frozen = new HumanoidModel<HumanoidRenderState>(rig.root()) {
            @Override
            public void setupAnim(HumanoidRenderState ignored) {
                // The rig belongs to this capture and already holds the gallery's head pose.
            }
        };

        GeoArmorRenderer renderer = GeoRenderProvider.of(source).getGeoArmorRenderer(source, EquipmentSlot.HEAD);
        if (renderer == null || !renderer.getClass().getName().equals("rearth.oritech.client.renderers.ExosuitArmorRenderer")
                || !renderer.getRenderLayers().isEmpty()) {
            throw new IllegalArgumentException("Unexpected Exo HEAD renderer");
        }
        var data = new GeoArmorRenderer.RenderData(source.copy(), EquipmentSlot.HEAD, wearer, frozen);
        renderer.fillRenderState((GeoAnimatable) source.getItem(), data, (GeoRenderState) state, 1);
        var segment = GeoArmorRenderer.ArmorSegment.HEAD;
        if (!renderer.getSegmentsForSlot(state, EquipmentSlot.HEAD).equals(List.of(segment))
                || !"armorHead".equals(renderer.getBoneNameForSegment(state, segment))) {
            throw new IllegalArgumentException("Unexpected Exo HEAD segment");
        }
        var model = renderer.getGeoModel();
        var baked = model.getBakedModel(model.getModelResource((GeoRenderState) state));
        var bone = baked.getBone("armorHead").orElse(null);
        if (!(bone instanceof CuboidGeoBone head) || head.children().length != 0 || head.pivotX() != 0
                || !"bipedHead".equals(head.parent().name()) || head.cubes.length != 2
                || Arrays.stream(head.cubes).anyMatch(cube -> cube.rotation().lengthSqr() != 0)) {
            throw new IllegalArgumentException("Unsupported HEAD topology for this spike");
        }

        var buffer = new Collector();
        var camera = ((LevelRenderStateProbe) client.levelRenderer).oritechSpike$levelState().cameraRenderState;
        renderer.performRenderPass((GeoRenderState) state, copyPose(pose.last()), buffer, camera, List.of());
        if (!buffer.models.isEmpty() || buffer.custom.size() != 1 || !buffer.supported()) {
            throw new IllegalArgumentException("Unsupported Oritech custom submissions");
        }
        var nativeDraw = buffer.custom.getFirst();
        if (nativeDraw.type() != renderer.getRenderType(state, renderer.getTextureLocation((GeoRenderState) state))) {
            throw new IllegalArgumentException("Exo HEAD submitted another material");
        }
        var vertices = new VertexBuffer();
        ExoHeadCut.capture(left, () -> nativeDraw.draw().render(nativeDraw.pose().copy(), vertices));
        if (vertices.vertices.isEmpty() || vertices.vertices.size() % 4 != 0) {
            throw new IllegalArgumentException("Incomplete Exo HEAD geometry");
        }
        return new GeoDraw(nativeDraw, List.copyOf(vertices.vertices));
    }

    static void verify(Minecraft client) throws ReflectiveOperationException {
        var exo = nativeHelmet();
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        var front = new AvatarRenderState();
        var turned = new AvatarRenderState();
        turned.yRot = 41;
        turned.xRot = -24;
        var pose = new PoseStack();
        var frontLeft = capture(client, exo, front, pose, true);
        var turnedLeft = capture(client, exo, turned, pose, true);
        require(!frontLeft.vertices().equals(turnedLeft.vertices()), "The Exo HEAD cut did not follow an altered pose");
        require(frontLeft.vertices().equals(capture(client, exo, front, pose, true).vertices()), "A later pose changed the native Exo capture");
        require(frontLeft.vertices().stream().allMatch(v -> v.x() >= -0.00001F)
                        && capture(client, exo, front, pose, false).vertices().stream().allMatch(v -> v.x() <= 0.00001F),
                "The Gecko halves do not match the anatomy of the vanilla helmet halves");

        var trimmed = exo.copy();
        trimmed.set(DataComponents.TRIM, EquippedScene.dyedLeather(client).get(DataComponents.TRIM));
        trimmed.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var nativeDecorated = capture(client, trimmed, turned, pose, null);
        var nativePlain = capture(client, exo, turned, pose, null);
        require(nativeDecorated.nativeDraw().type() == nativePlain.nativeDraw().type()
                        && nativeDecorated.vertices().equals(nativePlain.vertices()), "Native Exo decorations changed the captured passes");

        var renderer = EquippedChecks.equipmentRenderer(client);
        var model = new HumanoidModel<HumanoidRenderState>(client.getEntityModels().bakeLayer(ModelLayers.PLAYER_ARMOR.head()));
        var left = capture(client, exo, turned, pose, true);
        var right = capture(client, exo, turned, pose, false);
        EquippedChecks.close(area(nativePlain), area(left) + area(right), "Exo clipping lost or doubled native surfaces");
        require(left.vertices().stream().filter(right.vertices()::contains).count() >= 8, "Exo seam did not retain matching posed positions and UVs");

        checkPair(renderer, model, turned, EquippedScene.mix(exo, gold), 1, 1);
        checkPair(renderer, model, turned, EquippedScene.mix(gold, exo), 1, 1);
        checkPair(renderer, model, turned, EquippedScene.mix(exo, exo), 2, 0);
        var fallback = checkPair(renderer, model, front, EquippedScene.mix(exo, EquippedScene.withoutAsset()), 1, 0);
        var full = capture(client, exo, front, pose, null);
        var replay = new VertexBuffer();
        fallback.custom.getFirst().draw().render(fallback.custom.getFirst().pose().copy(), replay);
        require(full.vertices().equals(replay.vertices), "The complete Exo fallback replayed less than the full native mesh");
        var absentLeft = EquippedScene.mix(EquippedScene.withoutAsset(), exo);
        var stockFallback = EquippedChecks.render(renderer, model, model, front, pose, absentLeft);
        require(stockFallback.nodes.size() == 1 && !stockFallback.nodes.getFirst().vertices().isEmpty(),
                "The unsupported-left case did not reach the neutral fallback");
    }

    private static Collector checkPair(EquipmentLayerRenderer renderer, HumanoidModel<HumanoidRenderState> model,
                                       HumanoidRenderState state, ItemStack root, int geo, int vanilla) {
        var destination = new Collector();
        require(render(renderer, model, state, LayerType.HUMANOID, MixedHelmetStructure.validData(root).orElseThrow(),
                        root, new PoseStack(), destination, LIGHT, 0), "Exo pair did not prepare a supported draw");
        require(destination.custom.size() == geo && destination.models.size() == vanilla, "Wrong Exo/native submission count");
        return destination;
    }

    private static double area(GeoDraw draw) {
        return EquippedChecks.area(draw.vertices().stream().map(v -> new EquippedChecks.Vertex(v.x(), v.y(), v.z(), v.u(), v.v())).toList());
    }

    private static PoseStack copyPose(PoseStack.Pose frame) {
        var result = new PoseStack();
        result.last().set(frame);
        return result;
    }

    private interface Draw {
        void submit(SubmitNodeCollector destination);
    }

    private record GeoDraw(CustomDraw nativeDraw, List<Vertex> vertices) implements Draw {
        @Override
        public void submit(SubmitNodeCollector destination) {
            // These vertices already include the exact native matrix from the capture.
            destination.order(nativeDraw.order()).submitCustomGeometry(copyPose(nativeDraw.pose()), nativeDraw.type(),
                    (ignored, consumer) -> vertices.forEach(vertex -> vertex.emit(consumer)));
        }
    }

    private record CustomDraw(int order, PoseStack.Pose pose, RenderType type, SubmitNodeCollector.CustomGeometryRenderer draw) {
    }

    private record ModelDraw<S>(int order, Model<? super S> model, S state, PoseStack.Pose pose, RenderType type, int light,
                                int overlay, int color, TextureAtlasSprite sprite, int outline,
                                ModelFeatureRenderer.CrumblingOverlay crumbling) implements Draw {
        ModelDraw<S> split(boolean left) {
            return new ModelDraw<>(order, HeadGeometry.splitView(model, left), state, pose, type, light, overlay, color, sprite, outline, crumbling);
        }

        @Override
        public void submit(SubmitNodeCollector destination) {
            destination.order(order).submitModel(model, state, copyPose(pose), type, light, overlay, color, sprite, outline, crumbling);
        }
    }

    private static final class Collector extends SubmitNodeStorage {
        final List<CustomDraw> custom = new ArrayList<>();
        final List<ModelDraw<?>> models = new ArrayList<>();
        final List<SubmitNodeCollection> collections = new ArrayList<>();

        boolean supported() {
            return collections.stream().noneMatch(SubmitNodeCollection::wasUsed);
        }

        @Override
        public SubmitNodeCollection order(int order) {
            var collection = new SubmitNodeCollection(this) {
                @Override
                public void submitCustomGeometry(PoseStack pose, RenderType type, CustomGeometryRenderer draw) {
                    custom.add(new CustomDraw(order, pose.last().copy(), type, draw));
                }

                @Override
                public <S> void submitModel(Model<? super S> model, S state, PoseStack pose, RenderType type,
                                            int light, int overlay, int color, TextureAtlasSprite sprite,
                                            int outline, ModelFeatureRenderer.CrumblingOverlay crumbling) {
                    models.add(new ModelDraw<>(order, model, state, pose.last().copy(), type, light, overlay, color, sprite, outline, crumbling));
                }
            };
            collections.add(collection);
            return collection;
        }
    }

    private record Vertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        void emit(VertexConsumer consumer) {
            consumer.addVertex(x, y, z, color, u, v, overlay, light, nx, ny, nz);
        }
    }

    private static final class VertexBuffer implements VertexConsumer {
        final List<Vertex> vertices = new ArrayList<>();

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            vertices.add(new Vertex(x, y, z, color, u, v, overlay, light, nx, ny, nz));
        }

        @Override public VertexConsumer addVertex(float x, float y, float z) { throw new IllegalArgumentException("Unsupported vertex path"); }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setColor(int color) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        @Override public VertexConsumer setLineWidth(float width) { return this; }
    }
}
