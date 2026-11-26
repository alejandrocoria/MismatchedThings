package games.alejandrocoria.divingspike;

import com.zurrtum.create.AllItems;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class DivingRoot {
    private DivingRoot() {
    }

    public static Item source(ItemStack root) {
        var data = MixedHelmetStructure.validData(root).orElse(null);
        if (data == null) {
            return null;
        }
        Item left = data.left().source().getItem();
        if (isDiving(left)) {
            return left;
        }
        Item right = data.right().source().getItem();
        return isDiving(right) ? right : null;
    }

    private static boolean isDiving(Item item) {
        return item == AllItems.COPPER_DIVING_HELMET || item == AllItems.NETHERITE_DIVING_HELMET;
    }
}
