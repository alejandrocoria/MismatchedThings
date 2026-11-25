package games.alejandrocoria.mismatchedhelmets.compatibility;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class HelmetBehaviorTags {
    private HelmetBehaviorTags() {
    }

    public static boolean projects(ItemStack stack, TagKey<?> tag) {
        if (ItemTags.PIGLIN_SAFE_ARMOR.equals(tag)) {
            return hasSourceTag(stack, ItemTags.PIGLIN_SAFE_ARMOR);
        }
        if (ItemTags.FREEZE_IMMUNE_WEARABLES.equals(tag)) {
            return hasSourceTag(stack, ItemTags.FREEZE_IMMUNE_WEARABLES);
        }
        return false;
    }

    private static boolean hasSourceTag(ItemStack stack, TagKey<Item> tag) {
        var data = MixedHelmetStructure.validData(stack).orElse(null);
        return data != null && (data.left().source().is(tag) || data.right().source().is(tag));
    }
}
