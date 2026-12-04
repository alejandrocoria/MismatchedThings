package games.alejandrocoria.mismatchedhelmets.test.mixin;

import games.alejandrocoria.mismatchedhelmets.test.JustDireHelmetLavaClientChecks;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
abstract class JdtLavaParticleProbe {
    @Inject(method = "createParticle", at = @At("RETURN"))
    private void observe(ParticleOptions options, double x, double y, double z, double dx, double dy, double dz,
                         CallbackInfoReturnable<Particle> result) {
        if (options.getClass().getName().endsWith(".ItemFlowParticleData")) {
            JustDireHelmetLavaClientChecks.observeParticle(result.getReturnValue());
        }
    }
}
