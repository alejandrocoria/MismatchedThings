package games.alejandrocoria.helmetstupefyspike;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.AbilityMethods;
import com.direwolf20.justdirethings.common.items.interfaces.Helpers;
import com.direwolf20.justdirethings.common.items.interfaces.PoweredItem;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords.AbilityCooldown;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static games.alejandrocoria.helmetstupefyspike.StupefySpike.require;

/** Temporary experiment. Native identity is projected into a detached stack, never into the inventory. */
public final class Candidate {
    static final Ability ABILITY = Ability.STUPEFY;
    private static final ThreadLocal<Cast> CAST = new ThreadLocal<>();

    private Candidate() {
    }

    static ItemStack view(ItemStack root) {
        var history = MixedHelmetStructure.validData(root).orElse(null);
        if (history == null || !root.getOrDefault(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(ABILITY), false)) {
            return ItemStack.EMPTY;
        }
        var donor = List.of(history.left().source(), history.right().source()).stream()
                .filter(source -> source.getItem() instanceof ToggleableTool tool && tool.getAllAbilities().contains(ABILITY))
                .max(Comparator.comparingInt(source -> source.getItem() instanceof PoweredItem powered ? powered.getMaxEnergy() : 0))
                .orElse(ItemStack.EMPTY);
        if (donor.isEmpty()) {
            return ItemStack.EMPTY;
        }
        var view = new ItemStack(donor.getItem());
        project(root, view);
        copy(root, view, DataComponents.MAX_DAMAGE);
        copy(root, view, DataComponents.DAMAGE);
        copy(root, view, DataComponents.ENCHANTMENTS);
        copy(root, view, JustDireDataComponents.FORGE_ENERGY.get());
        copy(root, view, JustDireDataComponents.TOOL_ENABLED.get());
        return view;
    }

    public static ItemStack targetView(ItemStack root, ItemStack mindFog) {
        var stupefy = view(root);
        if (stupefy.isEmpty() || ToggleableTool.getCooldown(stupefy, ABILITY, true) < 0) {
            return mindFog;
        }
        if (mindFog == root) {
            return stupefy;
        }
        // The highest Mind Fog provider also supports Stupefy whenever the root has a Stupefy provider.
        require(mindFog.getItem() == stupefy.getItem(), "The two native target branches require different tier views");
        project(root, mindFog);
        return mindFog;
    }

    public static ItemStack hudView(ItemStack root) {
        var view = view(root);
        return !view.isEmpty() && view.has(JustDireDataComponents.ABILITY_COOLDOWNS) ? view : root;
    }

    static boolean cast(ServerPlayer player) {
        var root = player.getItemBySlot(EquipmentSlot.HEAD);
        var view = view(root);
        if (view.isEmpty() || ToggleableTool.getAnyCooldown(view, ABILITY) >= 0) {
            return false;
        }
        CAST.set(new Cast(root, view, player));
        try {
            AbilityMethods.stupefy(player.level(), player, view);
        } finally {
            CAST.remove();
        }
        // Native Stupefy returns false even after success. The accepted native clock is the witness.
        if (ToggleableTool.getCooldown(view, ABILITY, true) < 0) {
            return false;
        }
        if (!root.isEmpty()) {
            publish(view, root);
        }
        return true;
    }

    public static boolean pay(ItemStack view, LivingEntity wearer, Ability ability) {
        var cast = CAST.get();
        if (cast == null || cast.view != view || cast.player != wearer || ability != ABILITY) {
            return false;
        }
        require(wearer.getItemBySlot(EquipmentSlot.HEAD) == cast.root, "The real HEAD stack was replaced during the cast");
        if (cast.player.isCreative()) {
            return true;
        }
        if (view.getItem() instanceof PoweredItem) {
            int before = charge(view);
            Helpers.damageTool(view, wearer, ability);
            int bill = before - charge(view);
            var wallet = ItemAccess.forStack(cast.root).getCapability(Capabilities.Energy.ITEM);
            try (var transaction = Transaction.openRoot()) {
                require(wallet != null && wallet.extract(bill, transaction) == bill,
                        "The live root could not pay " + bill + " FE from " + charge(cast.root));
                transaction.commit();
            }
        } else {
            cast.root.hurtAndBreak(ability.getDurabilityCost(), wearer, EquipmentSlot.HEAD);
        }
        return true;
    }

    static void tick(ServerPlayer player, ItemStack root) {
        if (player.getItemBySlot(EquipmentSlot.HEAD) != root) {
            return;
        }
        var view = view(root);
        if (!view.isEmpty() && view.has(JustDireDataComponents.ABILITY_COOLDOWNS)) {
            ToggleableTool.tickCooldowns(player.level(), view, player);
            publish(view, root);
        }
    }

    private static void project(ItemStack root, ItemStack view) {
        view.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(ABILITY), true);
        copy(root, view, JustDireDataComponents.ABILITY_TOGGLES.get(ABILITY).get());
        ToggleableTool.setCustomSetting(view, ABILITY.getName(), ToggleableTool.getCustomSetting(root, ABILITY.getName()));
        copy(root, view, JustDireDataComponents.STUPEFY_TARGETS.get());
        var clock = clocks(root).stream().filter(Candidate::stupefy).toList();
        if (!clock.isEmpty()) {
            view.set(JustDireDataComponents.ABILITY_COOLDOWNS, clock);
        }
    }

    private static void publish(ItemStack view, ItemStack root) {
        var next = new ArrayList<AbilityCooldown>();
        clocks(root).stream().filter(clock -> !stupefy(clock)).forEach(next::add);
        next.addAll(clocks(view));
        if (next.isEmpty()) {
            root.remove(JustDireDataComponents.ABILITY_COOLDOWNS);
        } else {
            root.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.copyOf(next));
        }
        copy(view, root, JustDireDataComponents.STUPEFY_TARGETS.get());
    }

    private static boolean stupefy(AbilityCooldown clock) {
        return clock.abilityName().equals(ABILITY.getName());
    }

    private static List<AbilityCooldown> clocks(ItemStack stack) {
        return stack.getOrDefault(JustDireDataComponents.ABILITY_COOLDOWNS, List.of());
    }

    static int charge(ItemStack stack) {
        return stack.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0);
    }

    private static <T> void copy(ItemStack from, ItemStack to, DataComponentType<T> type) {
        T value = from.get(type);
        if (value == null) {
            to.remove(type);
        } else {
            to.set(type, value);
        }
    }

    private record Cast(ItemStack root, ItemStack view, ServerPlayer player) {
    }
}
