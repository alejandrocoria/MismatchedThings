package games.alejandrocoria.mismatchedhelmets.test.mixin;

import games.alejandrocoria.mismatchedhelmets.test.JustDireDebuffRemoverChecks;
import games.alejandrocoria.mismatchedhelmets.test.JustDireHelmetWearChecks;
import games.alejandrocoria.mismatchedhelmets.test.JustDireNoAiChecks;
import games.alejandrocoria.mismatchedhelmets.test.JustDireStupefyChecks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetEnergy$LiveHandler")
abstract class JdtHelmetDebitProbe {
    @ModifyVariable(method = "extract", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int helmets$interruptDebit(int amount) {
        int abilityDebit = JustDireNoAiChecks.probeDebit(JustDireDebuffRemoverChecks.probeDebit(JustDireStupefyChecks.probeDebit(amount)));
        return JustDireHelmetWearChecks.probeDebit(abilityDebit);
    }
}
