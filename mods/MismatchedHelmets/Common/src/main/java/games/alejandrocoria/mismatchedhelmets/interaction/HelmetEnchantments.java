package games.alejandrocoria.mismatchedhelmets.interaction;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/** Future book admission is source-based; composition-time union is a separate rule. */
public final class HelmetEnchantments {
    private HelmetEnchantments() {
    }

    public static boolean canApply(Enchantment enchantment, ItemStack stack) {
        var data = MixedHelmetStructure.validData(stack).orElse(null);
        return data != null && (enchantment.canEnchant(data.left().source())
                || enchantment.canEnchant(data.right().source()));
    }
}
