package games.alejandrocoria.helmetsjdtspike.mixin;

import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import games.alejandrocoria.helmetsjdtspike.Candidate;
import games.alejandrocoria.mismatchedhelmets.interaction.HelmetSmithing;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(HelmetSmithing.class)
abstract class SmithingMixin {
    @Inject(method = "evaluate", at = @At("HEAD"), cancellable = true)
    private static void helmetsSpike$install(ServerLevel level, ItemStack template, ItemStack root, ItemStack addition,
                                              CallbackInfoReturnable<Optional<HelmetSmithing.Result>> ci) {
        if (!addition.isEmpty() && Candidate.metadata(root).isPresent()) {
            var ability = Ability.getAbilityFromUpgradeItem(addition.getItem());
            if (ability != null) {
                // An upgrade buys a root flag. The source-wise fallback must not install it in either donor.
                ci.setReturnValue(Candidate.install(level, template, root, addition, ability));
            }
        }
    }
}
