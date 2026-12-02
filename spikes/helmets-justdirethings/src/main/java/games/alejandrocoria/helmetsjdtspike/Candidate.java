package games.alejandrocoria.helmetsjdtspike;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.PoweredItem;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.datagen.recipes.AbilityRecipe;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.interaction.HelmetSmithing;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

/** Candidate confined to the opt-in mod. The real mixed item keeps its item identity. */
public final class Candidate {
    private static final List<String> TIERS = List.of("ferricore_helmet", "blazegold_helmet", "celestigem_helmet", "eclipsealloy_helmet");

    private Candidate() {
    }

    public static List<ItemStack> sources(ItemStack root) {
        return MixedHelmetStructure.validData(root).map(data -> List.of(data.left().source(), data.right().source()))
                .orElseGet(List::of);
    }

    private static int tier(ItemStack source) {
        var id = BuiltInRegistries.ITEM.getKey(source.getItem());
        return id.getNamespace().equals("justdirethings") ? TIERS.indexOf(id.getPath()) : -1;
    }

    private static List<ItemStack> donors(ItemStack root) {
        return sources(root).stream().filter(source -> tier(source) >= 0)
                .sorted(Comparator.comparingInt(Candidate::tier).reversed()).toList();
    }

    public static Optional<Item> metadata(ItemStack root) {
        return donors(root).stream().findFirst().map(ItemStack::getItem);
    }

    public static ToggleableTool donor(ItemStack root, Ability ability) {
        return donors(root).stream().map(source -> (ToggleableTool) source.getItem()).filter(tool -> tool.hasAbility(ability))
                .findFirst().orElseThrow();
    }

    public static EnumSet<Ability> abilities(ItemStack root) {
        var result = EnumSet.noneOf(Ability.class);
        donors(root).forEach(source -> result.addAll(((ToggleableTool) source.getItem()).getAbilities()));
        return result;
    }

    public static int capacity(ItemStack root) {
        return donors(root).stream().mapToInt(source -> source.getItem() instanceof PoweredItem item ? item.getMaxEnergy() : 0)
                .max().orElse(0);
    }

    public static void initialize(ItemStack root) {
        var donors = donors(root);
        if (donors.isEmpty()) {
            return;
        }
        JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.forEach((ability, component) -> {
            if (donors.stream().anyMatch(source -> ((ToggleableTool) source.getItem()).getAllAbilities().contains(ability)
                    && source.getOrDefault(component, false))) {
                root.set(component, true);
            } else {
                root.remove(component);
            }
        });
        if (capacity(root) > 0) {
            int total = donors.stream().filter(source -> source.getItem() instanceof PoweredItem)
                    .mapToInt(source -> source.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0)).sum();
            root.set(JustDireDataComponents.FORGE_ENERGY, total / 2);
        } else {
            root.remove(JustDireDataComponents.FORGE_ENERGY);
        }
    }

    public static Optional<HelmetSmithing.Result> install(ServerLevel level, ItemStack template, ItemStack root,
                                                         ItemStack addition, Ability ability) {
        var component = JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(ability);
        if (component == null || root.getOrDefault(component, false)) {
            return Optional.empty();
        }
        for (ItemStack source : donors(root)) {
            var probe = source.copy();
            probe.remove(component);
            var input = new SmithingRecipeInput(template.copy(), probe, addition.copy());
            var recipe = level.recipeAccess().getRecipeFor(RecipeType.SMITHING, input, level).orElse(null);
            if (recipe != null && recipe.value() instanceof AbilityRecipe nativeRecipe
                    && nativeRecipe.assemble(input).getOrDefault(component, false)) {
                var output = root.copy();
                output.set(component, true);
                return Optional.of(new HelmetSmithing.Result(output, recipe, null));
            }
        }
        return Optional.empty();
    }
}
