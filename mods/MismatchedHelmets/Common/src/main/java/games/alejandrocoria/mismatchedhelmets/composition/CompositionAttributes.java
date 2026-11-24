package games.alejandrocoria.mismatchedhelmets.composition;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** The loader's effective attribute query for a helmet source. */
public interface CompositionAttributes {
    ItemAttributeModifiers query(ItemStack source);
}
