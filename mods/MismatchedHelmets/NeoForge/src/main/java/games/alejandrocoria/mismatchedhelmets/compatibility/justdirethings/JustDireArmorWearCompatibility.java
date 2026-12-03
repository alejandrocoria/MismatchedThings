package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.compatibility.justdirethings.JustDireArmorWear;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** Handles the HEAD entry of the shared incoming armor-wear hook. */
public final class JustDireArmorWearCompatibility {
    private static final int FE_PER_WEAR = 100;
    private static final Set<ServerPlayer> executing = Collections.newSetFromMap(new IdentityHashMap<>());
    private static boolean queryFailed;

    private JustDireArmorWearCompatibility() {
    }

    public static void initialize() {
        if (ModList.get().isLoaded("justdirethings")) {
            JustDireArmorWear.register(EquipmentSlot.HEAD, JustDireArmorWearCompatibility::handle);
        }
    }

    private static void handle(ItemStack root, int amount, LivingEntity entity, EquipmentSlot slot,
                               Operation<Void> ordinary, float originalDamage) {
        if (!consume(root, amount, entity, slot, originalDamage)) {
            ordinary.call(root, amount, entity, slot);
        }
    }

    private static boolean consume(ItemStack root, int amount, LivingEntity entity, EquipmentSlot slot, float originalDamage) {
        if (queryFailed || slot != EquipmentSlot.HEAD || !(entity instanceof ServerPlayer player)
                || !MixedHelmetStructure.isMixedItem(root) || !equipped(player, root) || !(originalDamage > 0)
                || amount <= 0 || amount > Integer.MAX_VALUE / FE_PER_WEAR || !root.isDamageableItem()
                || player.hasInfiniteMaterials() || player.isSpectator()) {
            return false;
        }
        if (!executing.add(player)) {
            return true;
        }

        try {
            var before = root.copy();
            Quote quote;
            try {
                quote = quote(player, root, amount);
            } catch (RuntimeException | LinkageError failure) {
                queryFailed = true;
                HelmetsContent.LOG.warn("Just Dire Things helmet wear query failed. Ordinary wear is available.", failure);
                return !unchanged(player, root, before);
            }
            if (!unchanged(player, root, before)) {
                return true;
            }
            if (quote == null || JustDireHelmetState.energyBinding() != quote.binding
                    || quote.providers == 1 && quote.available < quote.bill) {
                return false;
            }

            int debit = Math.min(quote.available, quote.bill);
            if (debit == 0) {
                return true;
            }
            var expected = before.copy();
            expected.set(quote.binding.charge(), quote.available - debit);
            // Check the staged stack and live slot before committing. Never overwrite an independent edit.
            try (var transaction = Transaction.openRoot()) {
                if (quote.energy.extract(debit, transaction) == debit && unchanged(player, root, before)
                        && JustDireHelmetState.energyBinding() == quote.binding
                        && ItemStack.matches(quote.access.getResource().toStack(), expected)) {
                    transaction.commit();
                    return true;
                }
            }
            return !unchanged(player, root, before);
        } finally {
            executing.remove(player);
        }
    }

    private static @Nullable Quote quote(ServerPlayer player, ItemStack root, int amount) {
        var binding = JustDireHelmetState.energyBinding();
        int providers = binding == null ? 0 : binding.poweredSources(root);
        if (providers == 0) {
            return null;
        }
        var access = ItemAccess.forStack(root);
        var energy = access.getCapability(Capabilities.Energy.ITEM);
        if (energy == null) {
            return null;
        }
        int available = energy.getAmountAsInt();
        int bill = JustDireHelmetEnergy.discountedDebit(amount * FE_PER_WEAR, player, root);
        return available < 0 ? null : new Quote(binding, providers, access, energy, available, bill);
    }

    private static boolean equipped(ServerPlayer player, ItemStack root) {
        return !root.isEmpty() && root.getCount() == 1 && player.getItemBySlot(EquipmentSlot.HEAD) == root;
    }

    private static boolean unchanged(ServerPlayer player, ItemStack root, ItemStack before) {
        return equipped(player, root) && ItemStack.matches(root, before);
    }

    private record Quote(JustDireHelmetEnergy binding, int providers, ItemAccess access, EnergyHandler energy, int available, int bill) {
    }
}
