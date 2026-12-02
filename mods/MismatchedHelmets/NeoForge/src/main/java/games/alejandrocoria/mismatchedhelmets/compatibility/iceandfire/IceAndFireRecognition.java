package games.alejandrocoria.mismatchedhelmets.compatibility.iceandfire;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Boolean source recognition only; the native event owns selection, coefficients and set logic. */
public final class IceAndFireRecognition {
    private IceAndFireRecognition() {}

    public static boolean armor(ItemStack head, boolean original, Class<?> nativeType) {
        if (original) { return true; }
        return MixedHelmetStructure.validData(head).filter(data ->
                nativeType.isInstance(data.left().source().getItem())
                        || nativeType.isInstance(data.right().source().getItem())).isPresent();
    }

    public static boolean lightning(ItemStack head, Object exactItem, boolean original) {
        if (original) { return true; }
        return exactItem instanceof Item item && MixedHelmetStructure.validData(head).filter(data ->
                data.left().source().is(item) || data.right().source().is(item)).isPresent();
    }
}
