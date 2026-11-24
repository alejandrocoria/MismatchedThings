package games.alejandrocoria.mismatchedhelmets.content;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

public class MixedHelmetItem extends Item {
    public MixedHelmetItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return MixedHelmetStructure.canEquip(player.getItemInHand(hand))
                ? super.use(level, player, hand) : InteractionResult.PASS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        if (MixedHelmetStructure.classify(stack) != MixedHelmetStructure.State.VALID) {
            tooltip.accept(Component.translatable("tooltip.mismatchedhelmets.mixed_helmet.invalid")
                    .withStyle(ChatFormatting.RED));
        }
    }
}
