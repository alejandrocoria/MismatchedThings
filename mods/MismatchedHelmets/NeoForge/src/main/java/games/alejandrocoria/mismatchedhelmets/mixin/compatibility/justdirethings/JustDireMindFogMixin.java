package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.justdirethings;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetPassives;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireStupefy;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.direwolf20.justdirethings.common.events.LivingEntityEvents", remap = false)
abstract class JustDireMindFogMixin {
    @WrapOperation(method = "changeTargets", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"),
            require = 0, allow = 1)
    private static ItemStack mismatchedhelmets$mindFogHead(Player player, EquipmentSlot slot, Operation<ItemStack> original) {
        var head = original.call(player, slot);
        return slot == EquipmentSlot.HEAD
               ? JustDireStupefy.targetView(head, JustDireHelmetPassives.mindFogView(head))
               : head;
    }
}
