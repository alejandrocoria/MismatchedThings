package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.iceandfire;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Enroll the optional handler for final, independently guarded HEAD edits. */
@Pseudo
@Mixin(targets = "com.iafenvoy.iceandfire.event.handler.ServerEvents", remap = false)
abstract class IceAndFireDamageTargetMixin {}
