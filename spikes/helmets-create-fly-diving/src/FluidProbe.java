package games.alejandrocoria.divingspike.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Entity.class)
public interface FluidProbe {
    @Invoker("updateFluidInteraction")
    boolean helmets$sampleFluids();
}
