package games.alejandrocoria.helmetspike.mixin;

import games.alejandrocoria.mismatchedhelmets.compatibility.HelmetBehaviorTags;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HelmetBehaviorTags.class)
abstract class CrystaliteTagProbe {
    @Unique
    private static final TagKey<Item> SPIKE_SET =
            TagKey.create(Registries.ITEM, Identifier.parse("betterend:armor_set/crystalite"));

    @Inject(method = "projects", at = @At("HEAD"), cancellable = true)
    private static void projectCrystalite(ItemStack root, TagKey<?> tag, CallbackInfoReturnable<Boolean> result) {
        if (SPIKE_SET.equals(tag)) {
            var data = MixedHelmetStructure.validData(root).orElse(null);
            result.setReturnValue(data != null && (data.left().source().is(SPIKE_SET) || data.right().source().is(SPIKE_SET)));
        }
    }
}
