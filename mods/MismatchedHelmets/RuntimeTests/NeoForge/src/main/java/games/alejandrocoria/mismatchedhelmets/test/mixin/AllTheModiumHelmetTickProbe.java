package games.alejandrocoria.mismatchedhelmets.test.mixin;

import games.alejandrocoria.mismatchedhelmets.test.AllTheModiumHelmetChecks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.allthemods.allthemodium.common.items.ModiumHelmetItem", remap = false)
abstract class AllTheModiumHelmetTickProbe {
    @Inject(method = "inventoryTick", at = @At("HEAD"))
    private void helmets$observeNativeTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot, CallbackInfo result) {
        if (Boolean.getBoolean("helmets.test.allthemodium")) {
            AllTheModiumHelmetChecks.observe(stack);
        }
    }
}
