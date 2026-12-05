package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.oritech;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Enroll the native dispatcher for final bytecode inspection. */
@Pseudo
@Mixin(targets = "rearth.oritech.item.tools.util.ArmorEventHandler", remap = false)
interface OritechArmorEventsMixin {
}
