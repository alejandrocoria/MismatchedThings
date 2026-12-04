package games.alejandrocoria.mismatchedhelmets.client.compatibility.justdirethings;

import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetState;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireLavaRepair;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireSettings;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.Set;
import java.util.function.Consumer;

public final class JustDireTooltipClient {
    private static final Set<String> SOURCE_STATE = Set.of("justdirethings.festored", "justdirethings.enabled", "justdirethings.disabled",
            "justdirethings.shiftmoreinfo");
    private static Formats formats;
    private static boolean formatsFailed;

    private JustDireTooltipClient() {
    }

    public static Consumer<Component> sourceTooltip(ItemStack source, Consumer<Component> output) {
        if (!JustDireHelmetState.isNativeHelmet(source)) {
            return output;
        }
        return line -> {
            if (line.getContents() instanceof TranslatableContents text
                    && (SOURCE_STATE.contains(text.getKey()) || text.getKey().startsWith("justdirethings.ability."))) {
                return;
            }
            output.accept(line);
        };
    }

    public static void appendRootState(ItemStack root, TooltipDisplay display, Consumer<Component> tooltip) {
        if (JustDireHelmetState.nativeHelmet(root) == null) {
            return;
        }

        boolean shift = Minecraft.getInstance().hasShiftDown();
        appendEnergy(root, display, tooltip, shift);
        var global = JustDireTooltipClient.<Boolean>component("tool_enabled");
        if (global != null && display.shows(global)) {
            boolean enabled = root.getOrDefault(global, true);
            var line = Component.translatable(enabled ? "justdirethings.enabled" : "justdirethings.disabled")
                    .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.DARK_RED);
            var mapping = JustDireInputClient.toggleMapping();
            if (mapping != null) {
                line.append(Component.literal(" ").append(Component.translatable("justdirethings.presshotkey", mapping.getKey().getDisplayName())
                        .withStyle(ChatFormatting.DARK_GRAY)));
            }
            tooltip.accept(line);
        }

        var rows = new ArrayList<Component>();
        for (String name : JustDireSettings.supportedAbilities(root)) {
            var toggle = JustDireTooltipClient.<Boolean>component(name + "_toggle");
            if (toggle == null || !display.shows(toggle)) {
                continue;
            }

            var ability = Component.translatable("justdirethings.ability." + name);
            if (name.equals(JustDireLavaRepair.ABILITY)) {
                rows.add(ability.withStyle(root.getOrDefault(toggle, true) ? ChatFormatting.GREEN : ChatFormatting.DARK_RED));
                continue;
            }
            var installed = JustDireTooltipClient.<Boolean>component(name + "_upgrade_installed");
            if (installed == null || !display.shows(installed)) {
                continue;
            }
            if (root.getOrDefault(installed, false)) {
                // This describes the individual switch saved on the root.
                ability.withStyle(root.getOrDefault(toggle, true) ? ChatFormatting.GREEN : ChatFormatting.DARK_RED);
            } else {
                ability.append(Component.translatable("justdirethings.missingupgrade")).withStyle(ChatFormatting.GRAY);
            }
            rows.add(ability);
        }

        if (shift) {
            rows.forEach(tooltip);
        } else if (!rows.isEmpty()) {
            tooltip.accept(Component.translatable("justdirethings.shiftmoreinfo").withStyle(ChatFormatting.GRAY));
        }
    }

    private static void appendEnergy(ItemStack root, TooltipDisplay display, Consumer<Component> tooltip, boolean shift) {
        var type = component("forge_energy");
        if (type == null || !display.shows(type)) {
            return;
        }
        var energy = ItemAccess.forStack(root).getCapability(Capabilities.Energy.ITEM);
        if (energy == null) {
            return;
        }
        String amount = number(energy.getAmountAsInt(), shift);
        String capacity = number(energy.getCapacityAsInt(), shift);
        if (amount != null && capacity != null) {
            tooltip.accept(Component.translatable("justdirethings.festored", amount, capacity).withStyle(ChatFormatting.GREEN));
        }
    }

    private static String number(int value, boolean full) {
        if (formatsFailed) {
            return null;
        }
        try {
            if (formats == null) {
                var helpers = Class.forName("com.direwolf20.justdirethings.util.MagicHelpers");
                var lookup = MethodHandles.publicLookup();
                formats = new Formats(lookup.findStatic(helpers, "formatted", MethodType.methodType(String.class, int.class)),
                        lookup.findStatic(helpers, "tidyValue", MethodType.methodType(String.class, float.class)));
            }
            return full ? (String) formats.full.invokeExact(value) : (String) formats.compact.invokeExact((float) value);
        } catch (Throwable failure) {
            if (failure instanceof Error fatal && !(fatal instanceof LinkageError)) {
                throw fatal;
            }
            formatsFailed = true;
            HelmetsContent.LOG.warn("Just Dire Things native helmet FE formatting unavailable", failure);
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> DataComponentType<T> component(String name) {
        return (DataComponentType<T>) BuiltInRegistries.DATA_COMPONENT_TYPE.get(Identifier.fromNamespaceAndPath("justdirethings", name))
                .map(holder -> holder.value()).orElse(null);
    }

    private record Formats(MethodHandle full, MethodHandle compact) {
    }
}
