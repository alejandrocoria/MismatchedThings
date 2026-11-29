package games.alejandrocoria.mismatchedhelmets.client.compatibility.aquaculture;

import games.alejandrocoria.mismatchedhelmets.compatibility.aquaculture.AquacultureHelmets;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Reuses only the native helmet description from an isolated tooltip event. */
public final class AquacultureTooltipClient {
    private static final TagKey<Item> TOOLTIP = TagKey.create(Registries.ITEM, Identifier.parse("aquaculture:tooltip"));
    private static Method nativeTooltip;
    private static boolean disabled;

    private AquacultureTooltipClient() {
    }

    public static void appendSource(ItemStack source, TooltipFlag flag, Consumer<Component> output) {
        if (disabled || !AquacultureHelmets.isNeptuniumHelmet(source) || !source.is(TOOLTIP)) {
            return;
        }

        List<Component> lines = new ArrayList<>();
        try {
            if (nativeTooltip == null) {
                nativeTooltip = Class.forName("com.teammetallurgy.aquaculture.misc.AquaTooltip")
                                     .getMethod("onTooltip", ItemTooltipEvent.class);
            }

            // The audited handler ignores player/context, but other item branches can clear its list.
            var event = new ItemTooltipEvent(source.copy(), null, lines, flag, Item.TooltipContext.EMPTY);
            nativeTooltip.invoke(null, event);
        } catch (Throwable failure) {
            while (failure instanceof InvocationTargetException invocation && invocation.getCause() != null) {
                failure = invocation.getCause();
            }
            if (failure instanceof Error fatal && !(fatal instanceof LinkageError)) {
                throw fatal;
            }

            disabled = true;
            HelmetsContent.LOG.warn("Aquaculture helmet source tooltips disabled: native presentation unavailable", failure);
            return;
        }

        lines.forEach(output);
    }
}
