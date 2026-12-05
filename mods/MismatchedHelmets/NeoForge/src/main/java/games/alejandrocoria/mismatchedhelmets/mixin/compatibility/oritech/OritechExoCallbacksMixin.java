package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.oritech;

import games.alejandrocoria.mismatchedhelmets.compatibility.oritech.OritechVisionReadiness;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "rearth.oritech.item.tools.armor.ExoArmorItem", remap = false)
abstract class OritechExoCallbacksMixin implements OritechVisionReadiness {
    @Override
    public boolean mismatchedhelmets$exoVisionReady() {
        return false;
    }
}
