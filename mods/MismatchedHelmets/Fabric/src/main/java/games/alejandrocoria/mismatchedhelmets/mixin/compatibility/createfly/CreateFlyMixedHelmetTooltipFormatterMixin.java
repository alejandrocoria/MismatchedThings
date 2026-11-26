package games.alejandrocoria.mismatchedhelmets.mixin.compatibility.createfly;

import com.zurrtum.create.client.foundation.item.TooltipModifier;
import com.zurrtum.create.client.infrastructure.config.AllConfigs;
import games.alejandrocoria.mismatchedhelmets.compatibility.createfly.CreateFlyDivingHelmets;
import games.alejandrocoria.mismatchedhelmets.tooltip.MixedHelmetTooltipFormatter;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@Mixin(MixedHelmetTooltipFormatter.class)
abstract class CreateFlyMixedHelmetTooltipFormatterMixin {
    @Unique
    private static final Identifier mismatchedhelmets$cardboard = Identifier.parse("create:cardboard_helmet");
    @Unique
    private static final Component mismatchedhelmets$placeholder =
            Component.literal("mismatchedhelmets-create-fly-tooltip-placeholder");

    @Inject(method = "appendSourceDetails", at = @At("HEAD"))
    private static void appendCreateFlyTooltip(
            ItemStack source,
            Item.TooltipContext context,
            TooltipDisplay display,
            TooltipFlag flag,
            Consumer<Component> tooltip,
            CallbackInfo callback) {
        var item = source.getItem();
        if (!mismatchedhelmets$cardboard.equals(BuiltInRegistries.ITEM.getKey(item)) && !CreateFlyDivingHelmets.isDivingHelmet(item)) {
            return;
        }

        Player player = Minecraft.getInstance().player;
        if (player == null || !AllConfigs.client().tooltips.get()) {
            return;
        }

        TooltipModifier modifier = TooltipModifier.REGISTRY.get(item);
        if (modifier == null) {
            return;
        }

        // Ask only Create's registry: replaying a completed source tooltip also runs foreign hooks.
        List<Component> contribution = new ArrayList<>();
        contribution.add(mismatchedhelmets$placeholder);
        modifier.modify(contribution, player);
        int placeholderIndex = -1;
        for (int index = 0; index < contribution.size(); index++) {
            if (contribution.get(index) == mismatchedhelmets$placeholder) {
                placeholderIndex = index;
                break;
            }
        }
        if (placeholderIndex < 0) {
            return;
        }
        contribution.remove(placeholderIndex);
        contribution.forEach(tooltip);
    }
}
