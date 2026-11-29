package games.alejandrocoria.mismatchedhelmets.test;

import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.mismatchedhelmets.mixin.client.ItemStackRenderStateAccessor;
import games.alejandrocoria.mismatchedhelmets.mixin.client.LayerRenderStateAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.client.renderer.fog.environment.LavaFogEnvironment;
import net.minecraft.client.renderer.fog.environment.WaterFogEnvironment;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class AllTheModiumHelmetClientChecks {
    private static BackupConfirmScreen confirmed;

    private AllTheModiumHelmetClientChecks() {
    }

    static boolean confirmExperimentalWorld(Minecraft client) {
        if (client.player != null || !(client.screen instanceof BackupConfirmScreen backup)) {
            return false;
        }
        if (confirmed != backup) {
            confirmed = backup;
            require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE,
                    "The AllTheModium test client became visible");
            // Confirm only the disposable test world's normal experimental-world prompt.
            backup.children().stream().filter(child -> child instanceof Button button
                            && button.getMessage().equals(Component.translatable("selectWorld.backupJoinSkipButton")))
                    .map(Button.class::cast).findFirst().orElseThrow().onPress(new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0));
        }
        return true;
    }

    static void verify(Minecraft client) {
        try {
            presentationAndFog(client);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not inspect AllTheModium helmet rendering", failure);
        }
    }

    private static void presentationAndFog(Minecraft client) throws ReflectiveOperationException {
        var player = client.player;
        var original = player.getItemBySlot(EquipmentSlot.HEAD);
        var camera = new Camera();
        camera.setEntity(player);
        var registries = client.level.registryAccess();
        var trim = new ArmorTrim(registries.lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(
                ResourceKey.create(Registries.TRIM_MATERIAL, Identifier.parse("allthemodium:vibranium"))),
                registries.lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.SENTRY));
        var renderer = EquippedChecks.equipmentRenderer(client);
        var model = new HumanoidModel<HumanoidRenderState>(client.getEntityModels().bakeLayer(ModelLayers.PLAYER_ARMOR.head()));
        var iron = new ItemStack(Items.IRON_HELMET);
        try {
            for (var tier : List.of("allthemodium", "vibranium", "unobtainium")) {
                var nativeHead = AllTheModiumHelmetChecks.item(tier + "_helmet");
                nativeHead.set(DataComponents.TRIM, trim);
                player.setItemSlot(EquipmentSlot.HEAD, nativeHead);
                fog(camera, true);
                var nativePasses = EquippedChecks.nativeDraws(renderer, model, nativeHead).nodes;
                require(nativePasses.stream().anyMatch(pass -> pass.sprite() != null), "No native trim pass for " + tier);
                for (var root : List.of(EquippedScene.mix(nativeHead, iron), EquippedScene.mix(iron, nativeHead))) {
                    player.setItemSlot(EquipmentSlot.HEAD, root);
                    fog(camera, true);
                    var mixPasses = EquippedChecks.render(renderer, model, model, new HumanoidRenderState(), new PoseStack(), root).nodes;
                    for (var pass : nativePasses) {
                        require(mixPasses.stream().anyMatch(candidate -> candidate.type() == pass.type()
                                        && candidate.sprite() == pass.sprite() && !candidate.vertices().isEmpty()),
                                "Missing native equipped layer or trim for " + tier);
                    }
                    for (var context : List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) {
                        var sprites = sprites(nativeHead, context);
                        require(sprites.stream().anyMatch(sprite -> sprite.contains("helmet_trim_vibranium"))
                                        && sprites(root, context).containsAll(sprites), "Missing item trim for " + tier + " in " + context);
                    }
                }
            }
            player.setItemSlot(EquipmentSlot.HEAD, iron);
            fog(camera, false);
        } finally {
            player.setItemSlot(EquipmentSlot.HEAD, original);
        }
    }

    private static void fog(Camera camera, boolean expected) {
        fog(camera, new AtmosphericFogEnvironment(), FogType.NONE, expected);
        fog(camera, new LavaFogEnvironment(), FogType.LAVA, expected);
        fog(camera, new WaterFogEnvironment(), FogType.WATER, expected);
    }

    private static void fog(Camera camera, FogEnvironment environment, FogType medium, boolean expected) {
        var event = new ViewportEvent.RenderFog(environment, medium, camera, 0, new FogData());
        event.setFarPlaneDistance(10);
        NeoForge.EVENT_BUS.post(event);
        require(event.getFarPlaneDistance() == (expected ? 50 : 10), "Wrong native fog multiplier for " + medium);
    }

    private static Set<String> sprites(ItemStack stack, ItemDisplayContext context) {
        var state = (ItemStackRenderStateAccessor) ItemChecks.resolve(stack, context);
        var sprites = new HashSet<String>();
        for (int index = 0; index < state.mismatchedhelmets$getActiveLayerCount(); index++) {
            var layer = (LayerRenderStateAccessor) (Object) state.mismatchedhelmets$getLayers()[index];
            for (var quad : layer.mismatchedhelmets$getQuads()) {
                sprites.add(quad.materialInfo().sprite().contents().name().toString());
            }
        }
        return sprites;
    }
}
