package games.alejandrocoria.mismatchedhelmets.composition;

import net.minecraft.world.item.ItemStack;

/** Two independently owned outputs in opposite left/right orientations. */
public record MixedHelmetPair(ItemStack primary, ItemStack inverse) {
}
