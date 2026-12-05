package games.alejandrocoria.mismatchedhelmets.compatibility.rootsclassic;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Add mixed HEAD recognition to the native slot result. */
public final class RootsSetCompatibility {
    private static final Identifier SYLVAN = Identifier.parse("rootsclassic:sylvan_hood");
    private static final Identifier WILDWOOD = Identifier.parse("rootsclassic:wildwood_mask");

    private RootsSetCompatibility() {
    }

    public static boolean sylvan(ItemStack head, boolean original) {
        return original || recognizes(head, SYLVAN);
    }

    public static boolean wildwood(ItemStack head, Item actual, Object expected) {
        return actual == expected || recognizes(head, WILDWOOD);
    }

    private static boolean recognizes(ItemStack root, Identifier item) {
        var data = MixedHelmetStructure.validData(root).orElse(null);
        return data != null && (item.equals(BuiltInRegistries.ITEM.getKey(data.left().source().getItem()))
                || item.equals(BuiltInRegistries.ITEM.getKey(data.right().source().getItem())));
    }
}
