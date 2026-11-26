package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.createfly;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.zurrtum.create.content.equipment.armor.DivingHelmetItem;
import games.alejandrocoria.mismatchedhelmets.compatibility.createfly.CreateFlyDivingHelmets;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.zurrtum.create.content.equipment.armor.NetheriteDivingHandler", remap = false)
abstract class CreateFlyNetheriteDivingHandlerMixin {
    @WrapOperation(method = "isValidArmorSet(Lnet/minecraft/world/entity/player/Player;)Z",
            at = @At(value = "games.alejandrocoria.mismatchedhelmets.compatibility.createfly.CreateFlyDivingHeadCheck", remap = false),
            require = 0, expect = 0, allow = 1)
    private static Item mismatchedhelmets$recognizeDivingHead(ItemStack head, Operation<Item> original) {
        var item = original.call(head);
        if (item instanceof DivingHelmetItem) {
            return item;
        }

        // Only the class check sees the source identity. Create keeps checking the live stack and the rest of the set.
        var source = CreateFlyDivingHelmets.findSource(head);
        return source instanceof DivingHelmetItem ? source : item;
    }
}
