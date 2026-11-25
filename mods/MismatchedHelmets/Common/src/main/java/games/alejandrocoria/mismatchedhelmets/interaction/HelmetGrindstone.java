package games.alejandrocoria.mismatchedhelmets.interaction;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetItem;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

public final class HelmetGrindstone {
    private HelmetGrindstone() {
    }

    public static boolean rejects(ItemStack first, ItemStack second) {
        if (!MixedHelmetStructure.isMixedItem(first) && !MixedHelmetStructure.isMixedItem(second)) {
            return false;
        }
        if (first.isEmpty() || second.isEmpty()) {
            return MixedHelmetStructure.validData(first.isEmpty() ? second : first).isEmpty();
        }
        return !canRepair(first, second) && !canRepair(second, first);
    }

    public static boolean canRepair(ItemStack mixed, ItemStack donor) {
        return mixed.getItem() instanceof MixedHelmetItem item && item.canGrindstoneRepairWith(mixed, donor);
    }

    public static ItemStack restoreDurability(ItemStack result, ItemStack mixed, ItemStack donor) {
        if (!result.isEmpty()) {
            // Native merge uses the larger input capacity; the mixed root keeps its paid capacity.
            result.set(DataComponents.MAX_DAMAGE, mixed.getMaxDamage());
            result.setDamageValue(HelmetRepair.craftingDamage(mixed, donor));
        }
        return result;
    }
}
