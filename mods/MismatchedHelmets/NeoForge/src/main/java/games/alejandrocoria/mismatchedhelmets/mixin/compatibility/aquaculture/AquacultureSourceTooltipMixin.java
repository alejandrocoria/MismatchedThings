package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.aquaculture;

import games.alejandrocoria.mismatchedhelmets.client.compatibility.aquaculture.AquacultureTooltipClient;
import games.alejandrocoria.mismatchedhelmets.tooltip.MixedHelmetTooltipFormatter;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

@Mixin(MixedHelmetTooltipFormatter.class)
abstract class AquacultureSourceTooltipMixin {
    @Inject(method = "appendSourceDetails", at = @At("HEAD"))
    private static void mismatchedhelmets$aquacultureSource(ItemStack source, Item.TooltipContext context,
                                                            TooltipDisplay display, TooltipFlag flag,
                                                            Consumer<Component> tooltip, CallbackInfo callback) {
        AquacultureTooltipClient.appendSource(source, flag, tooltip);
    }
}
