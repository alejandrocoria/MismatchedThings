package games.alejandrocoria.mismatchedhelmets.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
abstract class PlayerMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;isEquipped(Lnet/minecraft/world/item/Item;)Z"))
    private boolean mismatchedhelmets$recognizeTurtleShell(Player player, Item item, Operation<Boolean> original) {
        if (original.call(player, item)) {
            return true;
        }
        if (item != Items.TURTLE_HELMET) {
            return false;
        }

        var data = MixedHelmetStructure.validData(player.getItemBySlot(EquipmentSlot.HEAD)).orElse(null);
        return data != null && (data.left().source().is(Items.TURTLE_HELMET)
                || data.right().source().is(Items.TURTLE_HELMET));
    }
}
