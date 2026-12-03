package games.alejandrocoria.helmetlavaprobe.mixin;

import games.alejandrocoria.helmetlavaprobe.LavaCandidate;
import games.alejandrocoria.mismatchedhelmets.NeoForgeMixedHelmetItem;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetItem;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/** Candidate callbacks on the packaged Helmets item, enabled only by this spike. */
@Mixin(NeoForgeMixedHelmetItem.class)
abstract class LavaItemMixin extends MixedHelmetItem {
    protected LavaItemMixin(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canBeHurtBy(ItemStack root, DamageSource source) {
        return !(source.is(DamageTypeTags.IS_FIRE) && LavaCandidate.eligible(root)) && super.canBeHurtBy(root, source);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack root, ItemEntity entity) {
        LavaCandidate.tick(root, entity);
        return false;
    }
}
