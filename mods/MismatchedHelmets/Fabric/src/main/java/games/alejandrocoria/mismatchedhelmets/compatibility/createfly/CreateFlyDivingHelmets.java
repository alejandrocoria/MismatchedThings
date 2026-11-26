package games.alejandrocoria.mismatchedhelmets.compatibility.createfly;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class CreateFlyDivingHelmets {
    private static final Identifier COPPER = Identifier.parse("create:copper_diving_helmet");
    private static final Identifier NETHERITE = Identifier.parse("create:netherite_diving_helmet");

    private CreateFlyDivingHelmets() {
    }

    public static boolean isDivingHelmet(Item item) {
        var id = BuiltInRegistries.ITEM.getKey(item);
        return COPPER.equals(id) || NETHERITE.equals(id);
    }

    public static Item findSource(ItemStack stack) {
        var data = MixedHelmetStructure.validData(stack).orElse(null);
        if (data == null) {
            return null;
        }

        var left = data.left().source().getItem();
        if (isDivingHelmet(left)) {
            return left;
        }

        var right = data.right().source().getItem();
        return isDivingHelmet(right) ? right : null;
    }
}
