package games.alejandrocoria.divingspike.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.zurrtum.create.content.equipment.armor.NetheriteDivingHandler;
import games.alejandrocoria.divingspike.DivingRoot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = NetheriteDivingHandler.class, remap = false)
abstract class DivingSetProbe {
    // Only the HEAD class check sees the source item. The following lava check still reads the root.
    @WrapOperation(method = "isValidArmorSet", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;", ordinal = 0))
    private static Item helmets$recognizeDivingHelmet(ItemStack head, Operation<Item> original) {
        Item source = DivingRoot.source(head);
        return source == null ? original.call(head) : source;
    }
}
