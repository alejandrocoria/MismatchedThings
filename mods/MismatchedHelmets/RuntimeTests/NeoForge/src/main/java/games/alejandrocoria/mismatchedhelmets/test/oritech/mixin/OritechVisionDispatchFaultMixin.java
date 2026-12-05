package games.alejandrocoria.mismatchedhelmets.test.oritech.mixin;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "rearth.oritech.item.tools.util.ArmorEventHandler", remap = false)
interface OritechVisionDispatchFaultMixin {
    @ModifyVariable(method = "processEvent", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private static ItemStack rewriteTo(ItemStack stack) {
        // A write to the protected argument changes its provenance without changing native behavior in the fixture.
        return stack;
    }
}
