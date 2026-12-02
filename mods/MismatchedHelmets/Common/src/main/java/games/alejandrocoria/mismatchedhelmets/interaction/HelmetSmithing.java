package games.alejandrocoria.mismatchedhelmets.interaction;

import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetComposition;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetRecomposer;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.data.HelmetHalf;
import games.alejandrocoria.mismatchedhelmets.mixin.IngredientAccessor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.Optional;

public final class HelmetSmithing {
    private HelmetSmithing() {
    }

    public static Optional<Result> evaluate(ServerLevel level, ItemStack template, ItemStack root, ItemStack addition) {
        var data = MixedHelmetStructure.validData(root).orElse(null);
        if (data == null || addition.isEmpty()) {
            return Optional.empty();
        }
        var upgrade = JustDireHelmetComposition.INSTANCE.smithing(level, template, root, addition, data);
        if (upgrade.handled()) {
            return upgrade.result();
        }
        ItemStack oldLeft = data.left().source();
        ItemStack oldRight = data.right().source();
        var left = source(level, template, oldLeft, addition);
        var right = source(level, template, oldRight, addition);
        if (left.recipe() == null && right.recipe() == null) {
            return Optional.empty();
        }
        try {
            var output = MixedHelmetRecomposer.recompose(root, left.stack(), right.stack(), level.registryAccess());
            inheritNewEnchantments(output, oldLeft, left.stack());
            inheritNewEnchantments(output, oldRight, right.stack());
            var primary = left.recipe() != null ? left.recipe() : right.recipe();
            var additional = left.recipe() != null && right.recipe() != null && !left.recipe().id().equals(right.recipe().id())
                    ? right.recipe() : null;
            return Optional.of(new Result(output, primary, additional));
        } catch (IllegalArgumentException exception) {
            HelmetsContent.LOG.debug("Rejected source-wise helmets smithing: {}", exception.getMessage());
            return Optional.empty();
        }
    }

    /** Generic native trim admission is not a dedicated recipe for the mixed root. */
    public static boolean isGenericRootTrim(RecipeHolder<?> recipe) {
        return recipe != null && recipe.value().getClass() == SmithingTrimRecipe.class
                && ((IngredientAccessor) (Object) ((SmithingTrimRecipe) recipe.value()).baseIngredient()).mismatchedhelmets$values()
                .unwrapKey().filter(ItemTags.TRIMMABLE_ARMOR::equals).isPresent();
    }

    public static boolean hasDirectResult(ServerLevel level, ItemStack template, ItemStack root, ItemStack addition) {
        var input = new SmithingRecipeInput(template.copy(), root.copy(), addition.copy());
        var match = level.recipeAccess().getRecipeFor(RecipeType.SMITHING, input, level).orElse(null);
        return match != null && !isGenericRootTrim(match) && !match.value().assemble(input).isEmpty();
    }

    private static Side source(ServerLevel level, ItemStack template, ItemStack source, ItemStack addition) {
        var input = new SmithingRecipeInput(template.copy(), source.copy(), addition.copy());
        var match = level.recipeAccess().getRecipeFor(RecipeType.SMITHING, input, level).orElse(null);
        if (match != null) {
            var result = match.value().assemble(input);
            if (HelmetHalf.isValidSource(result) && !ItemStack.matches(source, result)) {
                return new Side(result, match);
            }
        }
        return new Side(source, null);
    }

    private static void inheritNewEnchantments(ItemStack output, ItemStack previous, ItemStack transformed) {
        var before = previous.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        var after = transformed.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        var current = output.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        var result = new ItemEnchantments.Mutable(current);
        boolean changed = false;

        // Only native upgrade grants cross this boundary; rebuilding from sources would undo live disenchanting.
        for (var enchantment : after.keySet()) {
            int level = after.getLevel(enchantment);
            if (before.getLevel(enchantment) == 0 && level > current.getLevel(enchantment)) {
                result.set(enchantment, level);
                changed = true;
            }
        }
        if (changed) {
            output.set(DataComponents.ENCHANTMENTS, result.toImmutable());
        }
    }

    public record Result(ItemStack output, RecipeHolder<SmithingRecipe> primary, RecipeHolder<SmithingRecipe> additional) {
    }

    private record Side(ItemStack stack, RecipeHolder<SmithingRecipe> recipe) {
    }
}
