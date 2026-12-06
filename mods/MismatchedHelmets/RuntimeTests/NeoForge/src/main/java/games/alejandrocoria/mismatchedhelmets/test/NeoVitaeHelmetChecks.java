package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import games.alejandrocoria.mismatchedthings.api.WorkbenchResult;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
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
        if (!server.isDedicatedServer() || ran) {
            return;
        }
        ran = true;
        try {
            var helper = Class.forName("com.breakinblocks.neovitae.common.sentient.SentientHelper");
            verifySet(server, helper.getMethod("hasFullSet", Player.class));
            verifyDirectInfusion(server);
            Files.writeString(Path.of("structure.ok"), "Neo Vitae Sentient helmet and direct Spiritus infusion checks passed\n");
        } catch (IOException | ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not complete the native Neo Vitae helmet checks", failure);
        } finally {
            server.halt(false);
        }
    }

    @SuppressWarnings("unchecked")
    private static void verifyDirectInfusion(MinecraftServer server) throws ReflectiveOperationException {
        var level = server.overworld();
        var id = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(NAMESPACE, "hellfire_forge/spiritus_infusion"));
        var recipe = (Recipe<RecipeInput>) server.getRecipeManager().byKey(id).orElseThrow().value();
        var inputType = Class.forName("com.breakinblocks.neovitae.common.recipe.forge.ForgeInput");
        var input = inputType.getConstructor(List.class, ItemStack.class, int.class);
        var helper = Class.forName("com.breakinblocks.neovitae.spiritus.SpiritusHelper");
        var aspect = Class.forName("com.breakinblocks.neovitae.common.datacomponent.SpiritusType");
        var raw = aspect.getField("RAW").get(null);
        var fill = helper.getMethod("fillSpiritus", ItemStack.class, aspect, double.class, boolean.class);
        var drain = helper.getMethod("drainSpiritus", ItemStack.class, aspect, double.class, boolean.class);
        var amount = helper.getMethod("getSpiritus", ItemStack.class, aspect);
        var maximum = helper.getMethod("resolveMaxSpiritus", ItemStack.class);
        var currentType = helper.getMethod("getCurrentType", ItemStack.class);

        var gem = item("spiritus_gem_petty");
        var fuel = item("spiritus_gem_common");
        require((double) fill.invoke(null, fuel, raw, 16D, true) == 16D, "Could not seed native forge fuel");
        double capacity = (double) maximum.invoke(null, gem);
        require(capacity > 16D, "The native test gem does not have the required capacity");

        // Ordinary trimmable helmets qualify without a Sentient source or equipped set.
        var pair = pair(server, new ItemStack(Items.IRON_HELMET), new ItemStack(Items.GOLDEN_HELMET));
        for (var root : List.of(pair.primary(), pair.inverse())) {
            root.setDamageValue(7);
            var before = root.copy();
            var forgeInput = (RecipeInput) input.newInstance(List.of(root, gem, ItemStack.EMPTY, ItemStack.EMPTY), fuel, 4);
            require(recipe.matches(forgeInput, level), "The native forge refused a mixed helmet orientation");
            var infused = recipe.assemble(forgeInput);
            require(infused.is(root.getItem()) && infused.getDamageValue() == before.getDamageValue()
                            && MixedHelmetStructure.validData(infused).equals(MixedHelmetStructure.validData(before))
                            && ItemStack.matches(root, before),
                    "Spiritus infusion changed the mixed helmet or its source history");
            require((double) maximum.invoke(null, infused) == capacity && raw.equals(currentType.invoke(null, infused))
                            && (double) amount.invoke(null, infused, raw) == 0D,
                    "Spiritus infusion did not install an empty, gem-sized root container");
            require((double) fill.invoke(null, infused, raw, 16D, true) == 16D
                            && (double) amount.invoke(null, infused, raw) == 16D
                            && (double) drain.invoke(null, infused, raw, 16D, true) == 16D
                            && (double) amount.invoke(null, infused, raw) == 0D,
                    "Neo Vitae did not charge and drain the live mixed helmet");

            var repeated = (RecipeInput) input.newInstance(List.of(infused, gem, ItemStack.EMPTY, ItemStack.EMPTY), fuel, 4);
            require(!recipe.matches(repeated, level), "The native forge accepted an already infused mixed helmet");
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
