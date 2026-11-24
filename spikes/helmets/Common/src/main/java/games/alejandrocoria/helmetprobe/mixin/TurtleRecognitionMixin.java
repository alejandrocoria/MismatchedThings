package games.alejandrocoria.helmetprobe.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import games.alejandrocoria.helmetprobe.ProbeData;
import games.alejandrocoria.helmetprobe.ProbeServer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
abstract class TurtleRecognitionMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;isEquipped(Lnet/minecraft/world/item/Item;)Z"))
    private boolean helmetprobe$nativeTurtle(Player player, Item item, Operation<Boolean> original) {
        return original.call(player, item) || (ProbeServer.bridgeEnabled && item == Items.TURTLE_HELMET
                && ProbeData.turtle(player.getItemBySlot(EquipmentSlot.HEAD)));
    }
}
