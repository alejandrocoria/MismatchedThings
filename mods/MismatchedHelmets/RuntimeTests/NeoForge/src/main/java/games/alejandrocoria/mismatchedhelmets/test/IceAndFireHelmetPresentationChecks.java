package games.alejandrocoria.mismatchedhelmets.test;

import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.mismatchedthings.api.tooltip.TooltipSeparator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;

import java.util.ArrayList;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.IceAndFireHelmetFixtures.item;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class IceAndFireHelmetPresentationChecks {
    private static final float EPSILON = 0.00002F;
    private static final List<String> HELMETS = List.of("armor_red_helmet", "forest_troll_leather_helmet",
            "tide_green_helmet", "sheep_helmet");

    private IceAndFireHelmetPresentationChecks() {
    }

    static void verify(Minecraft client) {
        try {
            check(client);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not inspect Ice and Fire helmet presentation", failure);
        }
    }

    private static void check(Minecraft client) throws ReflectiveOperationException {
        var context = Item.TooltipContext.of(client.level);
        var registries = client.level.registryAccess();
        var trim = new ArmorTrim(registries.lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.AMETHYST),
                registries.lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.SENTRY));
        var renderer = EquippedChecks.equipmentRenderer(client);
        var model = new HumanoidModel<HumanoidRenderState>(client.getEntityModels().bakeLayer(ModelLayers.PLAYER_ARMOR.head()));

        var iron = new ItemStack(Items.IRON_HELMET);
        iron.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var nativeIron = EquippedChecks.nativeDraws(renderer, model, iron).nodes.getFirst();
        for (String name : HELMETS) {
            var helmet = item(name);
            helmet.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            helmet.set(DataComponents.TRIM, trim);
            var nativePasses = EquippedChecks.nativeDraws(renderer, model, helmet).nodes;
            boolean usesReplacement = !name.equals("sheep_helmet");
            require(nativePasses.getFirst().model().getClass().getName().endsWith(".ArmorModelBase") == usesReplacement,
                    "Unexpected native armor model for " + name);
            require(nativePasses.stream().anyMatch(pass -> pass.sprite() != null), "Missing native trim control for " + name);

            var descriptions = new ArrayList<Component>();
            helmet.getItem().appendHoverText(helmet, context, TooltipDisplay.DEFAULT, descriptions::add, TooltipFlag.NORMAL);
            require(!usesReplacement || !descriptions.isEmpty(), "Missing native description control for " + name);
            for (boolean left : List.of(true, false)) {
                var root = left ? EquippedScene.mix(helmet, iron) : EquippedScene.mix(iron, helmet);
                var mixed = EquippedChecks.render(renderer, model, model, new HumanoidRenderState(), new PoseStack(), root).nodes;

                // Requiring both material passes excludes the complete-owner fallback.
                checkPass(mixed, nativeIron, !left, name + " iron partner");
                for (var nativePass : nativePasses) {
                    checkPass(mixed, nativePass, left, name);
                }
                require(mixed.stream().filter(pass -> pass.type() == RenderTypes.armorEntityGlint()).count() == 2,
                        "Expected glint on both halves of " + name);

                var state = new HumanoidRenderState();
                state.yRot = 33;
                state.xRot = -24;
                var posed = EquippedChecks.render(renderer, model, model, state, new PoseStack(), root).nodes;
                require(posed.size() == mixed.size() && !posed.getFirst().vertices().equals(mixed.getFirst().vertices()),
                        "Helmet geometry did not follow a changed head pose for " + name);
                for (var display : List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) {
                    var sprites = ItemChecks.sprites(helmet, display);
                    require(!sprites.isEmpty() && ItemChecks.sprites(root, display).containsAll(sprites),
                            "Missing native item sprite for " + name + " in " + display);
                }
                checkTooltips(root, client, context, descriptions, left, name);
            }
        }
    }

    private static void checkPass(List<EquippedChecks.Submission<?>> mixed, EquippedChecks.Submission<?> original,
                                  boolean left, String name) {
        var interior = original.vertices().stream().filter(vertex -> side(vertex, left) > EPSILON).toList();
        require(!interior.isEmpty(), "Native helmet pass has no vertices inside the expected half for " + name);
        for (var pass : mixed) {
            if (pass.type() != original.type() || pass.sprite() != original.sprite()) {
                continue;
            }
            var vertices = pass.vertices();
            if (vertices.stream().allMatch(vertex -> side(vertex, left) >= -EPSILON)
                    && interior.stream().allMatch(expected -> vertices.stream().anyMatch(vertex -> matches(vertex, expected)))) {
                return;
            }
        }
        throw new AssertionError("Missing or incorrectly clipped " + original.type() + " pass for " + name + ", left=" + left);
    }

    private static float side(EquippedChecks.Vertex vertex, boolean left) {
        return left ? vertex.x() : -vertex.x();
    }

    private static boolean matches(EquippedChecks.Vertex first, EquippedChecks.Vertex second) {
        return Math.abs(first.x() - second.x()) <= EPSILON && Math.abs(first.y() - second.y()) <= EPSILON
                && Math.abs(first.z() - second.z()) <= EPSILON && Math.abs(first.u() - second.u()) <= EPSILON
                && Math.abs(first.v() - second.v()) <= EPSILON;
    }

    private static void checkTooltips(ItemStack root, Minecraft client, Item.TooltipContext context,
                                      List<Component> descriptions, boolean left, String name) {
        var lines = root.getTooltipLines(context, client.player, TooltipFlag.NORMAL);
        int middle = lines.indexOf(TooltipSeparator.INSTANCE);
        int end = lines.lastIndexOf(TooltipSeparator.INSTANCE);
        require(middle >= 0 && end > middle, "Helmet source tooltip separators missing for " + name);
        var source = left ? lines.subList(0, middle) : lines.subList(middle + 1, end);
        require(source.containsAll(descriptions), "Mixed tooltip lost a native description or moved it out of its source for " + name);
    }
}
