package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.rootsclassic;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "elucent.rootsclassic.util.RootsUtil", remap = false)
abstract class RootsRepairProofMixin {
    private static boolean mismatchedhelmets$rootsRepairReady() {
        return false;
    }
}
