package games.alejandrocoria.mismatchedhelmets.test.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Player.class)
public interface ArmorWearInvoker {
    @Invoker("hurtArmor")
    void helmets$hurtArmor(DamageSource source, float amount);
}
