package games.alejandrocoria.helmetsjdtspike.mixin;

import games.alejandrocoria.helmetsjdtspike.Candidate;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetPair;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRules;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MixedHelmetFactory.class)
abstract class PairMixin {
    @Inject(method = "createPair(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lgames/alejandrocoria/mismatchedhelmets/config/CompositionRules;Lnet/minecraft/core/HolderLookup$Provider;)Lgames/alejandrocoria/mismatchedhelmets/composition/MixedHelmetPair;",
            at = @At("RETURN"))
    private static void helmetsSpike$initialize(ItemStack first, ItemStack second, CompositionRules rules,
                                                 HolderLookup.Provider registries, CallbackInfoReturnable<MixedHelmetPair> ci) {
        Candidate.initialize(ci.getReturnValue().primary());
        Candidate.initialize(ci.getReturnValue().inverse());
    }
}
