package games.alejandrocoria.mismatchedhelmets.test;

import com.mojang.blaze3d.vertex.PoseStack;
import games.alejandrocoria.mismatchedhelmets.compatibility.MismatchedWorkbenchClientRecipes;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import games.alejandrocoria.mismatchedthings.api.compatibility.forbiddenarcanus.ForbiddenModifierService;
import games.alejandrocoria.mismatchedthings.api.compatibility.forbiddenarcanus.ForbiddenModifiers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.ForbiddenArcanusHelmetChecks.id;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class ForbiddenArcanusHelmetClientChecks {
    private ForbiddenArcanusHelmetClientChecks() {
    }

    static void verify(Minecraft client) {
        try {
            verifyRendering(client);
            verifyTooltips(client);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not inspect Forbidden Arcanus rendering", failure);
        }
    }

    private static void verifyRendering(Minecraft client) throws ReflectiveOperationException {
        var registries = client.level.registryAccess();
        var trim = new ArmorTrim(registries.lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.AMETHYST),
                registries.lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.SENTRY));
        var renderer = EquippedChecks.equipmentRenderer(client);
        var model = new HumanoidModel<HumanoidRenderState>(client.getEntityModels().bakeLayer(ModelLayers.PLAYER_ARMOR.head()));
        var iron = new ItemStack(Items.IRON_HELMET);
        for (var name : List.of("draco_arcanus_helmet", "tyr_helmet")) {
            var source = ForbiddenArcanusHelmetChecks.item(name);
            source.set(DataComponents.TRIM, trim);
            var nativePasses = EquippedChecks.nativeDraws(renderer, model, source).nodes;
            require(nativePasses.stream().anyMatch(pass -> pass.sprite() != null), "Missing native trim control for " + name);
            var owner = EquippedScene.mix(source, iron);
            var inverse = EquippedScene.mix(iron, source);
            for (var root : List.of(owner, inverse)) {
                var mixedPasses = EquippedChecks.render(renderer, model, model, new HumanoidRenderState(), new PoseStack(), root).nodes;
                for (var nativePass : nativePasses) {
                    require(mixedPasses.stream().anyMatch(pass -> pass.type() == nativePass.type()
                                    && pass.sprite() == nativePass.sprite() && !pass.vertices().isEmpty()),
                            "Missing Forbidden Arcanus equipment layer for " + name);
                }
                for (var context : List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) {
                    var sprites = ItemChecks.sprites(source, context);
                    require(!sprites.isEmpty() && ItemChecks.sprites(root, context).containsAll(sprites),
                            "Missing Forbidden Arcanus sprite for " + name + " in " + context);
                }
                var lines = root.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL);
                var aureal = Component.translatable("attribute.name.generic.aureal_regeneration").getString();
                require(lines.stream().filter(line -> line.getString().contains(aureal)).count() == (root == owner ? 1 : 0),
                        "Missing, duplicated or incorrectly assigned Aureal tooltip line");
            }
        }
    }

    private static void verifyTooltips(Minecraft client) {
        var registries = client.level.registryAccess();
        var draco = ForbiddenArcanusHelmetChecks.item("draco_arcanus_helmet");
        var tyr = ForbiddenArcanusHelmetChecks.item("tyr_helmet");
        var eternal = ForbiddenModifierService.INSTANCE.finish(draco, new ForbiddenModifiers(true, false), registries);
        var soulbound = ForbiddenModifierService.INSTANCE.finish(tyr, new ForbiddenModifiers(false, true), registries);
        var iron = new ItemStack(Items.IRON_HELMET);
        checkTooltips(client, eternal, iron, true, false);
        checkTooltips(client, iron, soulbound, false, true);
        checkTooltips(client, eternal, soulbound, true, true);
    }

    private static void checkTooltips(Minecraft client, ItemStack left, ItemStack right, boolean eternal, boolean soulbound) {
        var pair = MismatchedWorkbenchClientRecipes.assemblePair(new WorkbenchInput(left, right), client.level);
        require(pair.isComplete(), "Synced workbench preview could not compose modifiers with the client registry");
        var context = Item.TooltipContext.of(client.level);
        var eternalName = Component.translatable("modifier.forbidden_arcanus.eternal").getString();
        var soulboundName = Component.translatable("modifier.forbidden_arcanus.soulbound").getString();
        for (var root : List.of(pair.primary(), pair.inverse())) {
            var before = root.copy();
            for (var flags : List.of(TooltipFlag.NORMAL, TooltipFlag.ADVANCED)) {
                var title = root.getTooltipLines(context, client.player, flags).getFirst().getString();
                require(title.contains(eternalName) == eternal && title.contains(soulboundName) == soulbound
                                && (!eternal || !soulbound || title.indexOf(eternalName) < title.indexOf(soulboundName)),
                        "Wrong native modifier prefixes for " + title);
                require(root.getTooltipLines(Item.TooltipContext.EMPTY, null, flags).getFirst().getString()
                                .equals(root.getHoverName().getString()),
                        "A tooltip without registry access changed the title");
            }
            var graphics = new GuiGraphicsExtractor(client, new GuiRenderState(), 0, 0);
            var event = NeoForge.EVENT_BUS.post(new RenderTooltipEvent.Texture(root, graphics, 0, 0, client.font, List.of(), null));
            require(id(soulbound ? "soulbound/soulbound" : "eternal/eternal").equals(event.getTexture()),
                    "Native modifier tooltip event selected the wrong background");
            require(ItemStack.matches(before, root), "Tooltip changed root or source data");

            root.set(DataComponents.CUSTOM_NAME, Component.literal("Named helmet"));
            require(root.getTooltipLines(context, client.player, TooltipFlag.NORMAL).getFirst().getString()
                            .equals(root.getHoverName().getString()),
                    "A custom helmet name acquired modifier prefixes");
        }
    }
}
