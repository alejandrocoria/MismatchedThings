package games.alejandrocoria.helmetstupefyspike.mixin;

import com.direwolf20.justdirethings.client.overlays.AbilityCooldownOverlay;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import games.alejandrocoria.helmetstupefyspike.Candidate;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = AbilityCooldownOverlay.class, priority = 1500, remap = false)
abstract class CooldownOverlayProbe {
    @WrapOperation(method = "render", require = 1, allow = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack stupefySpike$headView(Player player, EquipmentSlot slot, Operation<ItemStack> original) {
        var stack = original.call(player, slot);
        return slot == EquipmentSlot.HEAD ? Candidate.hudView(stack) : stack;
    }
}
