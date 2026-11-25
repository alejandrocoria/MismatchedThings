package games.alejandrocoria.mismatchedhelmets;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetItem;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

public final class NeoForgeMixedHelmetItem extends MixedHelmetItem {
    public NeoForgeMixedHelmetItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canGrindstoneRepairWith(ItemStack stack, ItemStack donor) {
        return super.canGrindstoneRepairWith(stack, donor)
                && stack.isCombineRepairable() && donor.isCombineRepairable();
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        var data = MixedHelmetStructure.validData(stack).orElse(null);
        return data != null && (data.left().source().supportsEnchantment(enchantment)
                || data.right().source().supportsEnchantment(enchantment));
    }
}
