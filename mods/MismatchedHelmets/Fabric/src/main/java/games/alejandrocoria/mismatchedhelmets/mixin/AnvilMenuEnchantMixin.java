package games.alejandrocoria.mismatchedhelmets.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.interaction.HelmetEnchantments;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AnvilMenu.class)
abstract class AnvilMenuEnchantMixin {
    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;canEnchant(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean mismatchedhelmets$sourceAdmission(Enchantment enchantment, ItemStack target, Operation<Boolean> original) {
        var input = ((AnvilMenu) (Object) this).getSlot(AnvilMenu.INPUT_SLOT).getItem();
        return MixedHelmetStructure.isMixedItem(input)
                ? HelmetEnchantments.canApply(enchantment, input) : original.call(enchantment, target);
    }
}
