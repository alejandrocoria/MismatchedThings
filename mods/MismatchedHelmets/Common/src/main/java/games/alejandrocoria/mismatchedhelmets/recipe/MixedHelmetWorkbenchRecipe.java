package games.alejandrocoria.mismatchedhelmets.recipe;

import com.mojang.serialization.MapCodec;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRules;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.data.HelmetHalf;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import games.alejandrocoria.mismatchedthings.api.WorkbenchRecipe;
import games.alejandrocoria.mismatchedthings.api.WorkbenchResult;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public final class MixedHelmetWorkbenchRecipe implements WorkbenchRecipe {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(HelmetsContent.MOD_ID, "mixed_helmet_workbench");
    private static final MixedHelmetWorkbenchRecipe INSTANCE = new MixedHelmetWorkbenchRecipe();
    public static final RecipeSerializer<MixedHelmetWorkbenchRecipe> SERIALIZER = new RecipeSerializer<>(
            MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE));

    public static void registerContributor() {
        MismatchedWorkbench.registerContributor(
                Identifier.fromNamespaceAndPath(HelmetsContent.MOD_ID, "helmets"),
                HelmetHalf::isEligibleSource, InventoryMenu.EMPTY_ARMOR_SLOT_HELMET);
    }

    @Override
    public boolean matches(WorkbenchInput input, Level level) {
        return HelmetHalf.isEligibleSource(input.left()) && HelmetHalf.isEligibleSource(input.right());
    }

    @Override
    public WorkbenchResult assemblePair(WorkbenchInput input) {
        return assemble(input, CompositionRuleState.server());
    }

    @Override
    public WorkbenchResult assemblePreview(WorkbenchInput input, Level level) {
        var snapshot = CompositionRuleState.synchronizedPreview();
        return snapshot == null ? WorkbenchResult.EMPTY : assemble(input, snapshot);
    }

    private WorkbenchResult assemble(WorkbenchInput input, CompositionRules rules) {
        try {
            var pair = MixedHelmetFactory.createPair(input.left(), input.right(), rules);
            return new WorkbenchResult(pair.primary(), pair.inverse());
        } catch (IllegalArgumentException exception) {
            HelmetsContent.LOG.debug("Rejected helmet workbench composition: {}", exception.getMessage());
            return WorkbenchResult.EMPTY;
        }
    }

    @Override
    public RecipeSerializer<MixedHelmetWorkbenchRecipe> getSerializer() {
        return SERIALIZER;
    }
}
