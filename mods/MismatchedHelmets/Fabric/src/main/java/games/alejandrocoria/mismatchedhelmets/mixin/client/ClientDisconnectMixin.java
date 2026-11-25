package games.alejandrocoria.mismatchedhelmets.mixin.client;

import games.alejandrocoria.mismatchedhelmets.client.MismatchedHelmetsClientFabric;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class ClientDisconnectMixin {
    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("TAIL"))
    private void mismatchedhelmets$resetPreview(CallbackInfo callback) {
        // Reset on the main thread after vanilla discards pending client tasks.
        MismatchedHelmetsClientFabric.onClientDisconnected();
    }
}
