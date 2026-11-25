package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class SmithingChecks {
    private static final BlockPos STATION = new BlockPos(0, 65, 0);
    private static final String TEST_NAMESPACE = "helmets_structure_test";

    private SmithingChecks() {
    }

    static void verify(MinecraftServer server) {
        vanillaRecipes(server);
        grantsAndPriority(server);
        reload(server);
    }

    private static void vanillaRecipes(MinecraftServer server) {
        var upgradePair = MixedHelmetFactory.createPair(new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.IRON_HELMET));
        var trimPair = MixedHelmetFactory.createPair(new ItemStack(Items.IRON_HELMET), new ItemStack(Items.GOLDEN_HELMET));
        for (boolean inverse : List.of(false, true)) {
            var player = RepairFixtures.player(server);
            var root = decorate(server, (inverse ? upgradePair.inverse() : upgradePair.primary()).copy());
            var before = root.copy();
            var upgrade = ready(player, upgradeTemplate(), root, new ItemStack(Items.NETHERITE_INGOT, 2));
            var output = preview(upgrade);
            var data = MixedHelmetStructure.validData(output).orElseThrow();
            require(data.left().source().is(inverse ? Items.IRON_HELMET : Items.NETHERITE_HELMET)
                            && data.right().source().is(inverse ? Items.NETHERITE_HELMET : Items.IRON_HELMET),
                    "Netherite transformed the wrong helmet source");
            var derived = MixedHelmetFactory.createPair(data.left().source(), data.right().source()).primary();
            require(output.getMaxDamage() == derived.getMaxDamage()
                            && Objects.equals(output.get(DataComponents.ATTRIBUTE_MODIFIERS), derived.get(DataComponents.ATTRIBUTE_MODIFIERS))
                            && Objects.equals(output.get(DataComponents.REPAIRABLE), derived.get(DataComponents.REPAIRABLE)),
                    "Upgrade did not refresh capacity, attributes and repair materials");
            preserved(before, output);
            require(ItemStack.matches(root, before), "Upgrade preview mutated its input");
            Identifier upgradeId = recipeUsed(upgrade).id().identifier();
            paid(player, upgrade, inverse, 1, 1);
            require(SmithingCredits.count(player, upgradeId) == 1, "Upgrade recipe credit differs from the single payment");

            var trimRoot = decorate(server, (inverse ? trimPair.inverse() : trimPair.primary()).copy());
            var trim = ready(player, trimTemplate(), trimRoot, new ItemStack(Items.DIAMOND, 2));
            var trimmed = preview(trim).copy();
            var sources = MixedHelmetStructure.validData(trimmed).orElseThrow();
            require(sources.left().source().has(DataComponents.TRIM) && sources.right().source().has(DataComponents.TRIM)
                            && !trimmed.has(DataComponents.TRIM), "Trim did not reach both source snapshots");
            preserved(trimRoot, trimmed);
            Identifier trimId = recipeUsed(trim).id().identifier();
            paid(player, trim, inverse, 1, 1);
            require(SmithingCredits.count(player, trimId) == 1, "One trim recipe was credited twice");
            var repeated = ready(player, trimTemplate(), trimmed, new ItemStack(Items.DIAMOND));
            require(preview(repeated).isEmpty(), "An identical trim offered a second paid application");
        }

        var player = RepairFixtures.player(server);
        var ordinary = ready(player, upgradeTemplate(), new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.NETHERITE_INGOT, 2));
        require(preview(ordinary).is(Items.NETHERITE_HELMET), "The ordinary smithing path was intercepted");
        paid(player, ordinary, false, 1, 1);

        var bare = new ItemStack(BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID));
        var malformed = upgradePair.primary().copy();
        malformed.remove(DataComponents.EQUIPPABLE);
        for (var invalid : List.of(bare, malformed)) {
            var menu = menu(player);
            // Force an invalid stack in to exercise the server's result guard as well as slot admission.
            menu.getSlot(SmithingMenu.TEMPLATE_SLOT).set(trimTemplate());
            menu.getSlot(SmithingMenu.BASE_SLOT).set(invalid);
            menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(new ItemStack(Items.DIAMOND));
            require(preview(menu).isEmpty() && menu.quickMoveStack(player, SmithingMenu.RESULT_SLOT).isEmpty(),
                    "Invalid mixed data was accepted by the smithing menu");
        }
    }

    private static void grantsAndPriority(MinecraftServer server) {
        var enchantments = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var protection = enchantments.getOrThrow(Enchantments.PROTECTION);
        var respiration = enchantments.getOrThrow(Enchantments.RESPIRATION);
        var unbreaking = enchantments.getOrThrow(Enchantments.UNBREAKING);
        var left = new ItemStack(Items.IRON_HELMET);
        left.enchant(protection, 2);
        left.set(CompositionChecks.CHARGE, 800L);
        var right = new ItemStack(Items.GOLDEN_HELMET);
        right.set(CompositionChecks.CHARGE, 900L);
        var pair = MixedHelmetFactory.createPair(left, right);
        var firstGrants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        firstGrants.set(protection, 4);
        firstGrants.set(respiration, 1);
        firstGrants.set(unbreaking, 1);
        var secondGrants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        secondGrants.set(respiration, 2);
        secondGrants.set(unbreaking, 1);
        var first = transform("smithing_iron", Items.IRON_HELMET, Items.IRON_HELMET,
                patch(firstGrants.toImmutable(), 500L));
        var second = transform("smithing_gold", Items.GOLDEN_HELMET, Items.GOLDEN_HELMET,
                patch(secondGrants.toImmutable(), 600L));

        var original = List.copyOf(server.getRecipeManager().getRecipes());
        try {
            install(server, original, first, second);
            for (boolean inverse : List.of(false, true)) {
                var player = RepairFixtures.player(server);
                var root = decorate(server, (inverse ? pair.inverse() : pair.primary()).copy());
                root.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
                root.enchant(unbreaking, 3);
                if (inverse) {
                    root.remove(CompositionChecks.CHARGE);
                }
                var before = root.copy();
                var menu = ready(player, ItemStack.EMPTY, root, new ItemStack(Items.AMETHYST_SHARD, 2));
                var output = preview(menu);
                require(MixedHelmetStructure.validData(output).isPresent(), "Custom recipes did not produce a valid mixed helmet");
                var live = output.getEnchantments();
                require(live.getLevel(respiration) == 2 && live.getLevel(unbreaking) == 3 && live.getLevel(protection) == 0,
                        "Native grants stacked, downgraded live levels or revived a removed enchantment");
                require(Objects.equals(before.get(CompositionChecks.CHARGE), output.get(CompositionChecks.CHARGE))
                                && before.getHoverName().equals(output.getHoverName()) && ItemStack.matches(root, before),
                        "Source-wise preview overwrote a live edit or mutated an input");
                require(SmithingCredits.count(player, first.id().identifier()) == 0
                                && SmithingCredits.count(player, second.id().identifier()) == 0,
                        "Preview credited a recipe");
                paid(player, menu, inverse, 0, 1);
                require(SmithingCredits.count(player, first.id().identifier()) == 1
                                && SmithingCredits.count(player, second.id().identifier()) == 1,
                        "Two distinct source recipes did not each get one credit");
            }

            var player = RepairFixtures.player(server);
            var root = decorate(server, pair.primary().copy());
            var stale = ready(player, ItemStack.EMPTY, root, new ItemStack(Items.AMETHYST_SHARD));
            require(!preview(stale).isEmpty(), "Direct-priority fixture had no original preview");
            var mixedItem = BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID);
            var direct = transform("smithing_direct", mixedItem, mixedItem,
                    DataComponentPatch.builder().set(DataComponents.RARITY, Rarity.EPIC).build());
            install(server, original, first, second, direct);
            rejected(player, stale, true, 0, 1);
            var fresh = ready(player, ItemStack.EMPTY, root, new ItemStack(Items.AMETHYST_SHARD, 2));
            require(preview(fresh).get(DataComponents.RARITY) == Rarity.EPIC && recipeUsed(fresh) == direct,
                    "A dedicated root recipe lost priority");
            paid(player, fresh, false, 0, 1);
        } finally {
            WorkbenchChecks.applyRecipes(server, original);
        }
    }

    private static void reload(MinecraftServer server) {
        var root = decorate(server, MixedHelmetFactory.createPair(
                new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.IRON_HELMET)).primary());
        var player = RepairFixtures.player(server);
        var normal = ready(player, upgradeTemplate(), root.copy(), new ItemStack(Items.NETHERITE_INGOT, 2));
        var shift = ready(player, upgradeTemplate(), root.copy(), new ItemStack(Items.NETHERITE_INGOT, 2));
        var previous = recipeUsed(normal);
        var expected = preview(normal).copy();
        require(previous != null && !expected.isEmpty() && ItemStack.matches(preview(shift), expected),
                "Reload fixture lacks matching initial previews");

        server.reloadResources(List.copyOf(server.getPackRepository().getSelectedIds())).join();
        require(ItemStack.matches(preview(normal), expected) && ItemStack.matches(preview(shift), expected),
                "Reload refreshed the open previews before the stale take could be tested");
        rejected(player, normal, false, 2, 2);
        rejected(player, shift, true, 2, 2);
        require(SmithingCredits.count(player, previous.id().identifier()) == 0, "Stale previews credited a recipe");

        var fresh = ready(player, upgradeTemplate(), root.copy(), new ItemStack(Items.NETHERITE_INGOT, 2));
        require(recipeUsed(fresh) != previous && ItemStack.matches(preview(fresh), expected),
                "Equivalent resource reload did not produce fresh recipe holders");
        paid(player, fresh, true, 1, 1);
    }

    private static DataComponentPatch patch(ItemEnchantments enchantments, long charge) {
        return DataComponentPatch.builder().set(DataComponents.ENCHANTMENTS, enchantments)
                .set(CompositionChecks.CHARGE, charge).build();
    }

    private static RecipeHolder<SmithingRecipe> transform(String path, Item source, Item target, DataComponentPatch patch) {
        var id = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(TEST_NAMESPACE, path));
        return new RecipeHolder<>(id, new SmithingTransformRecipe(new Recipe.CommonInfo(false), Optional.empty(),
                Ingredient.of(source), Optional.of(Ingredient.of(Items.AMETHYST_SHARD)), new ItemStackTemplate(target, patch)));
    }

    private static void install(MinecraftServer server, List<RecipeHolder<?>> original, RecipeHolder<?>... additions) {
        var recipes = new ArrayList<>(original);
        recipes.addAll(List.of(additions));
        WorkbenchChecks.applyRecipes(server, recipes);
    }

    private static ItemStack decorate(MinecraftServer server, ItemStack root) {
        root.setDamageValue(Math.min(80, root.getMaxDamage() - 1));
        root.set(DataComponents.CUSTOM_NAME, Component.literal("Live smithing root"));
        root.set(DataComponents.REPAIR_COST, 17);
        root.set(CompositionChecks.CHARGE, 123L);
        root.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING), 3);
        return root;
    }

    private static void preserved(ItemStack original, ItemStack result) {
        require(!result.isEmpty() && original.getHoverName().equals(result.getHoverName())
                        && original.getEnchantments().equals(result.getEnchantments())
                        && Objects.equals(original.get(DataComponents.REPAIR_COST), result.get(DataComponents.REPAIR_COST))
                        && Objects.equals(original.get(CompositionChecks.CHARGE), result.get(CompositionChecks.CHARGE))
                        && result.getDamageValue() == Math.min(original.getDamageValue(), result.getMaxDamage()),
                "Smithing reset live name, enchantments, wear, prior work or resources");
    }

    private static ItemStack upgradeTemplate() {
        return new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 2);
    }

    private static ItemStack trimTemplate() {
        return new ItemStack(Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE, 2);
    }

    private static SmithingMenu ready(ServerPlayer player, ItemStack template, ItemStack root, ItemStack addition) {
        var menu = menu(player);
        require(menu.getSlot(SmithingMenu.BASE_SLOT).mayPlace(root), "The native smithing base slot rejected the helmet");
        menu.getSlot(SmithingMenu.TEMPLATE_SLOT).set(template);
        menu.getSlot(SmithingMenu.BASE_SLOT).set(root);
        menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(addition);
        return menu;
    }

    private static SmithingMenu menu(ServerPlayer player) {
        return new SmithingMenu(91, player.getInventory(), ContainerLevelAccess.create(player.level(), STATION));
    }

    private static ItemStack preview(SmithingMenu menu) {
        return menu.getSlot(SmithingMenu.RESULT_SLOT).getItem();
    }

    private static RecipeHolder<?> recipeUsed(SmithingMenu menu) {
        return ((ResultContainer) menu.getSlot(SmithingMenu.RESULT_SLOT).container).getRecipeUsed();
    }

    private static ItemStack take(ServerPlayer player, SmithingMenu menu, boolean shift) {
        return shift ? menu.quickMoveStack(player, SmithingMenu.RESULT_SLOT)
                : menu.getSlot(SmithingMenu.RESULT_SLOT).safeTake(1, 1, player);
    }

    private static void paid(ServerPlayer player, SmithingMenu menu, boolean shift, int templatesLeft, int additionsLeft) {
        var expected = preview(menu).copy();
        var taken = take(player, menu, shift);
        require(!taken.isEmpty() && ItemStack.matches(expected, taken) && !menu.getSlot(SmithingMenu.BASE_SLOT).hasItem()
                        && menu.getSlot(SmithingMenu.TEMPLATE_SLOT).getItem().getCount() == templatesLeft
                        && menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem().getCount() == additionsLeft
                        && take(player, menu, shift).isEmpty(), "Smithing extraction changed or duplicated the output or payment");
    }

    private static void rejected(ServerPlayer player, SmithingMenu menu, boolean shift, int templates, int additions) {
        var base = menu.getSlot(SmithingMenu.BASE_SLOT).getItem().copy();
        require(take(player, menu, shift).isEmpty() && preview(menu).isEmpty() && recipeUsed(menu) == null
                        && ItemStack.matches(base, menu.getSlot(SmithingMenu.BASE_SLOT).getItem())
                        && menu.getSlot(SmithingMenu.TEMPLATE_SLOT).getItem().getCount() == templates
                        && menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem().getCount() == additions,
                "A stale preview still paid, stayed valid or changed its inputs");
    }
}
