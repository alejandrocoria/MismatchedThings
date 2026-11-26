package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.createfly;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Gui.class)
abstract class CreateFlyCardboardCameraOverlayMixin {
    @Unique
    private static final Identifier mismatchedhelmets$cardboardHelmet = Identifier.parse("create:cardboard_helmet");

    @WrapOperation(method = "extractCameraOverlays", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"),
            require = 0)
    private ItemStack mismatchedhelmets$readCardboardHelmet(LocalPlayer player, EquipmentSlot slot, Operation<ItemStack> original) {
        var worn = original.call(player, slot);
        if (slot != EquipmentSlot.HEAD) {
            return worn;
        }

        var data = MixedHelmetStructure.validData(worn).orElse(null);
        if (data == null) {
            return worn;
        }

        // Create checks the local stack's item identity when applying its native fade.
        var left = data.left().source();
        if (mismatchedhelmets$hasCardboardOverlay(left)) {
            return left;
        }

        var right = data.right().source();
        return mismatchedhelmets$hasCardboardOverlay(right) ? right : worn;
    }

    @Unique
    private static boolean mismatchedhelmets$hasCardboardOverlay(ItemStack source) {
        return mismatchedhelmets$cardboardHelmet.equals(BuiltInRegistries.ITEM.getKey(source.getItem()))
                && source.get(DataComponents.EQUIPPABLE).cameraOverlay().isPresent();
    }
}
