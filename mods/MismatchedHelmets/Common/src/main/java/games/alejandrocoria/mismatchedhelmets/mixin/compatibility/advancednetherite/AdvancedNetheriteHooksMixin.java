package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.advancednetherite;

import com.autovw.advancednetherite.api.impl.IAdvancedHooks;
import com.autovw.advancednetherite.common.item.AdvancedArmorItem;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetItem;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.function.Predicate;

@Mixin(MixedHelmetItem.class)
public abstract class AdvancedNetheriteHooksMixin implements IAdvancedHooks {
    @Override
    public boolean pacifyEndermen(ItemStack stack) {
        return mismatchedhelmets$anySource(stack, AdvancedNetheriteHooksMixin::mismatchedhelmets$pacifiesEndermen);
    }

    @Override
    public boolean pacifyPhantoms(ItemStack stack) {
        return mismatchedhelmets$anySource(stack, AdvancedNetheriteHooksMixin::mismatchedhelmets$pacifiesPhantoms);
    }

    @Unique
    private static boolean mismatchedhelmets$anySource(ItemStack stack, Predicate<ItemStack> predicate) {
        var data = MixedHelmetStructure.validData(stack).orElse(null);
        return data != null && (predicate.test(data.left().source()) || predicate.test(data.right().source()));
    }

    @Unique
    private static boolean mismatchedhelmets$pacifiesEndermen(ItemStack source) {
        var item = source.getItem();
        return item instanceof AdvancedArmorItem armor && armor.pacifiesEndermen(source)
                || item instanceof IAdvancedHooks hooks && hooks.pacifyEndermen(source);
    }

    @Unique
    private static boolean mismatchedhelmets$pacifiesPhantoms(ItemStack source) {
        var item = source.getItem();
        return item instanceof AdvancedArmorItem armor && armor.pacifiesPhantoms(source)
                || item instanceof IAdvancedHooks hooks && hooks.pacifyPhantoms(source);
    }
}
