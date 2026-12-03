package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.justdirethings;

import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetPassives;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
abstract class JustDireNightVisionMixin {
    @Shadow @Final private Minecraft minecraft;

    @Inject(method = "extract", at = @At("RETURN"), require = 0)
    private void mismatchedhelmets$nightVisionLightmap(LightmapRenderState state, float partialTicks, CallbackInfo callback) {
        var player = minecraft.player;
        if (state.needsUpdate && minecraft.level != null && player != null
                && JustDireHelmetPassives.nightVision(player.getItemBySlot(EquipmentSlot.HEAD))) {
            state.nightVisionEffectIntensity = 1.0F;
        }
    }
}
