package games.alejandrocoria.mismatchedhelmets.test.mixin;

import games.alejandrocoria.mismatchedhelmets.test.JustDireNoAiChecks;
import games.alejandrocoria.mismatchedhelmets.test.JustDireStupefyChecks;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
abstract class JdtHelmetParticleProbe {
    @Inject(method = "sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I", at = @At("HEAD"))
    private void helmets$observeParticles(ParticleOptions particle, double x, double y, double z, int count,
                                      double dx, double dy, double dz, double speed, CallbackInfoReturnable<Integer> result) {
        JustDireStupefyChecks.observeParticle(particle, x, y, z, count, dx, dy, dz, speed);
        JustDireNoAiChecks.observeParticle(particle, x, y, z, count, dx, dy, dz, speed);
    }
}
