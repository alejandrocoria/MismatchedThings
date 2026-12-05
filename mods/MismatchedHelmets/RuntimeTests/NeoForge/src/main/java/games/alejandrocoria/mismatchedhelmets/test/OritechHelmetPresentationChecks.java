package games.alejandrocoria.mismatchedhelmets.test;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Rotations;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class OritechHelmetPresentationChecks {
    private static final int LIGHT = 15728880;
    private static final float EPSILON = 0.00001F;

    private OritechHelmetPresentationChecks() {
    }

    static void verify(Minecraft client) {
        var exo = EquippedScene.exoHelmet();
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        var front = player(client, EquippedScene.mix(exo, gold), 0, 0);
        var reversed = player(client, EquippedScene.mix(gold, exo), 0, 0);
        var turned = player(client, EquippedScene.mix(exo, exo), 41, -24);
        var nativeTurned = player(client, exo, 41, -24);
        var trimmed = exo.copy();
        trimmed.set(DataComponents.TRIM, EquippedScene.dyedLeather(client).get(DataComponents.TRIM));
        trimmed.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var decoratedNative = player(client, trimmed, 41, -24);
        var decoratedOrdinary = EquippedScene.dyedLeather(client);
        decoratedOrdinary.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var decoratedMixed = EquippedScene.mix(trimmed, decoratedOrdinary);
        decoratedMixed.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);

        var frontLeft = front.geometry(1, 1).getFirst();
        var frontRight = reversed.geometry(1, 1).getFirst();
        var frontVertices = frontLeft.vertices();
        require(frontVertices.stream().allMatch(vertex -> vertex.x() >= -EPSILON)
                        && frontRight.vertices().stream().allMatch(vertex -> vertex.x() <= EPSILON),
                "The Exo HEAD halves do not match vanilla's left and right sides");
        compareHalves(nativeTurned, turned);
        require(!frontVertices.equals(turned.custom.getFirst().vertices())
                        && frontVertices.equals(frontLeft.vertices()),
                "Alternating deferred Exo requests erased or reused the earlier pose");
        require(nativeTurned.geometry(1, 0).getFirst().vertices().equals(decoratedNative.geometry(1, 0).getFirst().vertices())
                        && nativeTurned.custom.getFirst().material() == decoratedNative.custom.getFirst().material(),
                "The native Exo pass changed with trim or foil");

        var decorated = player(client, decoratedMixed, 41, -24);
        var ordinaryPasses = player(client, decoratedOrdinary, 41, -24);
        require(decorated.geometry(1, ordinaryPasses.models.size()).getFirst().vertices().equals(turned.custom.getFirst().vertices())
                        && decorated.models.equals(ordinaryPasses.models) && ordinaryPasses.models.size() >= 3,
                "The mixed root lost the Exo material or the ordinary half's trim and glint");

        var stand = new ArmorStand(EntityType.ARMOR_STAND, client.level);
        stand.setHeadPose(new Rotations(16, 33, -6));
        var standNative = stand(client, stand, exo);
        var standMixed = stand(client, stand, EquippedScene.mix(exo, exo));
        compareHalves(standNative, standMixed);
        require(!standMixed.custom.getFirst().vertices().equals(turned.custom.getFirst().vertices()),
                "Another wearer borrowed the local player's pose");

        var missing = EquippedScene.withoutAsset();
        var nativeFront = player(client, exo, 0, 0).geometry(1, 0).getFirst();
        require(nativeFront.vertices().equals(player(client, EquippedScene.mix(exo, missing), 0, 0)
                        .geometry(1, 0).getFirst().vertices()),
                "An unavailable right half prevented the complete Exo fallback");
        var neutral = player(client, EquippedScene.mix(missing, exo), 0, 0);
        neutral.geometry(0, 1);
        require(neutral.models.equals(player(client, EquippedScene.mix(missing, gold), 0, 0).models),
                "An unavailable left half did not use the ordinary neutral fallback");

        verifyItems(client, exo, gold);
    }

    private static void compareHalves(Capture nativeDraw, Capture mixed) {
        var full = nativeDraw.geometry(1, 0).getFirst();
        var halves = mixed.geometry(2, 0);
        var left = halves.getFirst().vertices();
        var right = halves.getLast().vertices();
        require(halves.stream().allMatch(draw -> draw.material() == full.material()), "The Exo split changed the native material");
        EquippedChecks.close(EquippedChecks.area(full.vertices()), EquippedChecks.area(left) + EquippedChecks.area(right),
                "Exo clipping lost or doubled part of the native surface");
        require(left.stream().filter(right::contains).count() >= 8, "The Exo seam lost matching posed positions or UVs");
    }

    private static void verifyItems(Minecraft client, ItemStack exo, ItemStack gold) {
        var message = Component.translatable("tooltip.oritech.exo_helmet").getString();
        var context = Item.TooltipContext.of(client.level);
        for (var root : List.of(EquippedScene.mix(exo, gold), EquippedScene.mix(gold, exo))) {
            for (var display : List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                    ItemDisplayContext.THIRD_PERSON_LEFT_HAND)) {
                var sprites = ItemChecks.sprites(root, display);
                require(sprites.containsAll(ItemChecks.sprites(exo, display))
                                && sprites.containsAll(ItemChecks.sprites(gold, display)) && sprites.size() >= 2,
                        "The Exo item lost a source sprite in " + display);
            }
            var lines = root.getTooltipLines(context, client.player, TooltipFlag.NORMAL);
            require(lines.stream().filter(line -> line.getString().contains(message)).count() == 1,
                    "The mixed item lost or duplicated Oritech's native tooltip");
        }
    }

    private static Capture player(Minecraft client, ItemStack stack, float yaw, float pitch) {
        var state = EquippedScene.oritechPlayer(client, stack, yaw, pitch);
        return draw(client.getEntityRenderDispatcher().getRenderer(client.player), state);
    }

    private static Capture stand(Minecraft client, ArmorStand stand, ItemStack stack) {
        stand.setItemSlot(EquipmentSlot.HEAD, stack);
        var dispatcher = client.getEntityRenderDispatcher();
        return draw(dispatcher.getRenderer(stand), (HumanoidRenderState) dispatcher.extractEntity(stand, 1));
    }

    @SuppressWarnings("unchecked")
    private static Capture draw(Object renderer, HumanoidRenderState state) {
        try {
            Field layers = LivingEntityRenderer.class.getDeclaredField("layers");
            layers.setAccessible(true);
            var armor = ((List<RenderLayer<?, ?>>) layers.get(renderer)).stream()
                    .filter(HumanoidArmorLayer.class::isInstance).findFirst().orElseThrow();
            var capture = new Capture();
            ((HumanoidArmorLayer<HumanoidRenderState, ?, ?>) armor).submit(new PoseStack(), capture, LIGHT, state, state.yRot, state.xRot);
            return capture;
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError("Cannot capture the wearer's armor layer", failure);
        }
    }

    private record Draw(PoseStack.Pose pose, RenderType material, SubmitNodeCollector.CustomGeometryRenderer renderer) {
        List<EquippedChecks.Vertex> vertices() {
            var collector = new EquippedChecks.Recorder();
            renderer.render(pose.copy(), collector);
            require(!collector.vertices.isEmpty(), "The Exo pass emitted no geometry");
            return collector.vertices;
        }
    }

    private static final class Capture extends SubmitNodeStorage {
        private final List<Draw> custom = new ArrayList<>();
        private final List<RenderType> models = new ArrayList<>();

        @Override
        public SubmitNodeCollection order(int order) {
            return new SubmitNodeCollection(this) {
                @Override
                public void submitCustomGeometry(PoseStack pose, RenderType material, CustomGeometryRenderer renderer) {
                    custom.add(new Draw(pose.last().copy(), material, renderer));
                }

                @Override
                public <S> void submitModel(Model<? super S> model, S state, PoseStack pose, RenderType type, int light,
                                            int overlay, int color, TextureAtlasSprite sprite, int outline,
                                            ModelFeatureRenderer.CrumblingOverlay crumbling) {
                    models.add(type);
                }
            };
        }

        List<Draw> geometry(int customCount, int modelCount) {
            require(custom.size() == customCount && models.size() == modelCount,
                    "Unexpected Oritech armor passes (" + custom.size() + " custom, " + models.size() + " standard)");
            return custom;
        }
    }
}
