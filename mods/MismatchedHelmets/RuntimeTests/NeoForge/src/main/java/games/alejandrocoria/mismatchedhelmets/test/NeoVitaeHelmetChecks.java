package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import games.alejandrocoria.mismatchedthings.api.WorkbenchResult;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class NeoVitaeHelmetChecks {
    private static final String NAMESPACE = "neovitae";
    private static final List<String> SET_TAGS = List.of("sentient_upgrade_set/sentient", "sentient_upgrade_set");
    private static boolean ran;

    private NeoVitaeHelmetChecks() {
    }

    static void tick(MinecraftServer server) {
        if (!server.isDedicatedServer() || ran || !NeoVitaeHelmetHellforgedChecks.ready(server)) {
            return;
        }
        ran = true;
        try {
            var helper = Class.forName("com.breakinblocks.neovitae.common.sentient.SentientHelper");
            verifySet(server, helper.getMethod("hasFullSet", Player.class));
            NeoVitaeHelmetInfusionChecks.verify(server);
            NeoVitaeHelmetHellforgedChecks.verify(server);
            Files.writeString(Path.of("structure.ok"), "Neo Vitae Sentient helmet, Spiritus, Blood Mending and Hellforging checks passed\n");
        } catch (IOException | ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not complete the native Neo Vitae helmet checks", failure);
        } finally {
            server.halt(false);
        }
    }

    private static void verifySet(MinecraftServer server, Method fullSet) throws ReflectiveOperationException {
        var player = FakePlayerFactory.getMinecraft(server.overworld());
        var sentient = item("sentient_helmet");
        var chest = item("sentient_plate");
        var boots = item("sentient_boots");
        var leggings = item("sentient_leggings");
        var iron = new ItemStack(Items.IRON_HELMET);
        require(sentient.is(ItemTags.HEAD_ARMOR), "Native Sentient helmet cannot enter the workbench");
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        player.setItemSlot(EquipmentSlot.LEGS, leggings);
        player.setItemSlot(EquipmentSlot.HEAD, sentient);
        require(complete(fullSet, player), "Native Sentient set control failed");
        var nativeModifiers = rebuildChest(player, chest, iron, sentient);
        require(!nativeModifiers.modifiers().isEmpty(), "Native HEAD change did not rebuild chest attributes");

        var helmets = pair(server, sentient, iron);
        for (var root : List.of(helmets.primary(), helmets.inverse())) {
            player.setItemSlot(EquipmentSlot.HEAD, root);
            require(complete(fullSet, player), "Native set did not recognize mixed HEAD in one orientation");
            require(nativeModifiers.equals(rebuildChest(player, chest, iron, root)),
                    "Mixed HEAD change did not rebuild the native chest attributes");
        }

        if (ModList.get().isLoaded("mismatchedboots") && ModList.get().isLoaded("mismatchedleggings")) {
            var mixedBoots = pair(server, boots, new ItemStack(Items.IRON_BOOTS));
            var mixedLeggings = pair(server, leggings, new ItemStack(Items.IRON_LEGGINGS));
            player.setItemSlot(EquipmentSlot.FEET, mixedBoots.inverse());
            player.setItemSlot(EquipmentSlot.LEGS, mixedLeggings.primary());
            for (var root : List.of(helmets.primary(), helmets.inverse())) {
                player.setItemSlot(EquipmentSlot.HEAD, root);
                require(complete(fullSet, player), "Native set required an original item outside CHEST");
            }
        }

        var damagedChest = chest.copy();
        damagedChest.setDamageValue(chest.getMaxDamage() - 1);
        player.setItemSlot(EquipmentSlot.CHEST, damagedChest);
        require(!complete(fullSet, player), "Mixed HEAD bypassed the native chestplate integrity gate");
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.MAINHAND, helmets.primary());
        var unrelated = pair(server, iron, new ItemStack(Items.GOLDEN_HELMET)).primary();
        var malformed = helmets.primary().copy();
        malformed.remove(DataComponents.EQUIPPABLE);
        for (var root : List.of(unrelated, malformed)) {
            player.setItemSlot(EquipmentSlot.HEAD, root);
            for (var name : SET_TAGS) {
                require(!root.is(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(NAMESPACE, name))),
                        "Unrelated or malformed helmet acquired the Sentient tag " + name);
            }
            require(!complete(fullSet, player), "Invalid HEAD or a held Sentient helmet completed the native set");
        }
    }

    private static boolean complete(Method fullSet, Player player) throws ReflectiveOperationException {
        return (boolean) fullSet.invoke(null, player);
    }

    private static ItemAttributeModifiers rebuildChest(Player player, ItemStack chest, ItemStack before, ItemStack after) {
        chest.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        NeoForge.EVENT_BUS.post(new LivingEquipmentChangeEvent(player, EquipmentSlot.HEAD, before, after));
        return chest.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
    }

    private static WorkbenchResult pair(MinecraftServer server, ItemStack first, ItemStack second) {
        var level = server.overworld();
        var input = new WorkbenchInput(first, second);
        var recipe = level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input, level).orElseThrow();
        var pair = recipe.value().assemblePair(input, level.registryAccess());
        require(pair.isComplete(), "The workbench declined Sentient test sources: " + first + " and " + second);
        return pair;
    }

    static ItemStack item(String path) {
        var id = Identifier.fromNamespaceAndPath(NAMESPACE, path);
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(id).orElseThrow());
    }
}
