package games.alejandrocoria.mismatchedhelmets.test.oritech.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Objects;

@Pseudo
@Mixin(targets = "rearth.oritech.item.tools.armor.ExoArmorItem", remap = false)
abstract class OritechVisionReceiverFaultMixin {
    @Inject(method = "onEquipped", at = @At("HEAD"))
    private void observeStack(Player player, ItemStack stack, CallbackInfo callback) {
        Objects.requireNonNull(stack);
    }
}
