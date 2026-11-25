package games.alejandrocoria.mismatchedhelmets.mixin;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RepairItemRecipe.class)
abstract class RepairItemRecipeMixin {
    @Inject(method = "canCombine", at = @At("HEAD"), cancellable = true)
    private static void mismatchedhelmets$rejectMixedPair(ItemStack first, ItemStack second,
                                                          CallbackInfoReturnable<Boolean> callback) {
        // Vanilla creates a bare item and would discard both provenance and live components.
        if (MixedHelmetStructure.isMixedItem(first) || MixedHelmetStructure.isMixedItem(second)) {
            callback.setReturnValue(false);
        }
    }
}
