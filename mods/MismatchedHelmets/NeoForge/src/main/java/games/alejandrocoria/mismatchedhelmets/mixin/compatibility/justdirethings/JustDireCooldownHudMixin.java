package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.justdirethings;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetCooldownHud;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.direwolf20.justdirethings.client.overlays.AbilityCooldownOverlay", priority = 900, remap = false)
abstract class JustDireCooldownHudMixin {
    @Unique
    private static boolean mismatchedhelmets$cooldownHudReady() {
        return false;
    }

    // Apply after Boots so its guard still sees the native read through the Leggings Operation.
    @ModifyExpressionValue(method = "render", require = 0, expect = 0, allow = 1,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack mismatchedhelmets$cooldownHudView(ItemStack root, @Local EquipmentSlot slot) {
        return mismatchedhelmets$cooldownHudReady() ? JustDireHelmetCooldownHud.hudView(root, slot) : root;
    }
}
