package games.alejandrocoria.mismatchedhelmets.content;

import games.alejandrocoria.mismatchedhelmets.interaction.HelmetRepair;
import games.alejandrocoria.mismatchedhelmets.tooltip.MixedHelmetTooltipFormatter;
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

    public boolean canGrindstoneRepairWith(ItemStack stack, ItemStack donor) {
        return HelmetRepair.acceptsDonor(stack, donor);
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
        var state = MixedHelmetStructure.classify(stack);
        var recovery = HelmetsContent.suspendedHelmetData(stack).orElse(null);
        if (recovery != null) {
            String diagnostic = recovery.quarantined() ? "quarantined" : recovery.conflicted() ? "conflicted" : "suspended";
            tooltip.accept(Component.translatable("tooltip.mismatchedhelmets.mixed_helmet." + diagnostic)
                    .withStyle(ChatFormatting.RED));
            return;
        }
        if (state != MixedHelmetStructure.State.VALID) {
            tooltip.accept(Component.translatable("tooltip.mismatchedhelmets.mixed_helmet.invalid")
                    .withStyle(ChatFormatting.RED));
            if (state == MixedHelmetStructure.State.BARE) {
                tooltip.accept(Component.translatable("tooltip.mismatchedhelmets.mixed_helmet.bare_hint",
                                Component.translatable("block.mismatchedthings.mismatched_workbench"))
                        .withStyle(ChatFormatting.GRAY));
            }
            return;
        }

        MixedHelmetTooltipFormatter.appendSourceSections(
                stack.get(HelmetsContent.mixedHelmetDataType()), context, flag, tooltip);
    }
}
