package games.alejandrocoria.jdtabilitiesspike;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.Helpers;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords.AbilityCooldown;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;

import static games.alejandrocoria.jdtabilitiesspike.AbilitySpike.require;

/** Disposable native identity for the action, with per-target billing on the live mixed stack. */
public final class Candidate {
    private static final ThreadLocal<Cast> CURRENT = new ThreadLocal<>();

    private Candidate() {
    }

    static void cast(ServerPlayer player, ItemStack root, Ability ability) {
        var data = MixedHelmetStructure.validData(root).orElseThrow();
        var donor = List.of(data.left().source(), data.right().source()).stream()
                .filter(stack -> stack.getItem() instanceof ToggleableTool tool && tool.getAllAbilities().contains(ability))
                .findFirst().orElseThrow();
        var view = new ItemStack(donor.getItem());
        var installed = JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(ability);
        var toggle = JustDireDataComponents.ABILITY_TOGGLES.get(ability);
        view.set(installed, root.get(installed));
        view.set(toggle, root.get(toggle));
        view.set(JustDireDataComponents.TOOL_ENABLED, root.get(JustDireDataComponents.TOOL_ENABLED));
        view.set(JustDireDataComponents.FORGE_ENERGY, charge(root));
        view.set(DataComponents.ENCHANTMENTS, root.get(DataComponents.ENCHANTMENTS));
        List<AbilityCooldown> clocks = root.getOrDefault(JustDireDataComponents.ABILITY_COOLDOWNS, List.of());
        // JDT appends to the list it reads from the native stack.
        var nativeClocks = new ArrayList<>(clocks.stream().filter(clock -> belongsTo(clock, ability)).toList());
        view.set(JustDireDataComponents.ABILITY_COOLDOWNS, nativeClocks);
        if (ability == Ability.NOAI) {
            ToggleableTool.setCustomSetting(view, ability.getName(), ToggleableTool.getCustomSetting(root, ability.getName()));
        }

        var previous = CURRENT.get();
        CURRENT.set(new Cast(player, ability, root, view));
        try {
            AbilityChecks.runNative(player, view, ability);
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
        var next = new ArrayList<>(clocks.stream().filter(clock -> !belongsTo(clock, ability)).toList());
        next.addAll(view.getOrDefault(JustDireDataComponents.ABILITY_COOLDOWNS, List.of()));
        if (!next.isEmpty()) {
            root.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.copyOf(next));
        }
    }

    public static boolean pay(ItemStack view, LivingEntity wearer, Ability ability) {
        var cast = CURRENT.get();
        if (cast == null || cast.view != view || cast.player != wearer || cast.ability != ability) {
            return false;
        }
        require(cast.player.getItemBySlot(EquipmentSlot.HEAD) == cast.root, "The live HEAD stack changed during payment");
        int before = charge(view);
        Helpers.damageTool(view, wearer, ability);
        int debit = before - charge(view);
        if (debit > 0) {
            var wallet = ItemAccess.forStack(cast.root).getCapability(Capabilities.Energy.ITEM);
            try (var transaction = Transaction.openRoot()) {
                require(wallet != null && wallet.extract(debit, transaction) == debit, "The live mixed root could not settle " + debit + " FE");
                transaction.commit();
            }
        }
        require(charge(cast.root) == charge(view), "A per-target payment left the view and live root out of sync");
        return true;
    }

    static int charge(ItemStack stack) {
        return stack.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0);
    }

    private static boolean belongsTo(AbilityCooldown clock, Ability ability) {
        return clock.abilityName().equals(ability.getName());
    }

    private record Cast(ServerPlayer player, Ability ability, ItemStack root, ItemStack view) {
    }
}
