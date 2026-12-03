package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

import java.util.Map;

record JustDireHelmetEnergy(DataComponentType<Integer> charge, Map<Item, Integer> capacities) {
    static int discountedDebit(int base, ServerPlayer player, ItemStack root) {
        int unbreaking = root.getEnchantmentLevel(player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.UNBREAKING));
        return (int) Math.max(0, base - base * Math.min(1, unbreaking * .1));
    }

    static @Nullable EnergyHandler access(ItemStack stack) {
        return ItemAccess.forStack(stack).getCapability(Capabilities.Energy.ITEM);
    }

    void register(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.Energy.ITEM, (stack, access) -> {
            var handler = new LiveHandler(access);
            return handler.current() == null ? null : handler;
        }, BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID));
    }

    void prepare(@Nullable ItemStack previous, ItemStack output, ItemStack left, ItemStack right) {
        int leftCapacity = sourceCapacity(left);
        int rightCapacity = sourceCapacity(right);
        int capacity = Math.max(leftCapacity, rightCapacity);
        output.remove(charge);
        if (previous == null) {
            if (capacity > 0) {
                long total = (long) sourceCharge(left, leftCapacity) + sourceCharge(right, rightCapacity);
                output.set(charge, (int) (total / 2));
            }
            return;
        }

        int previousCapacity = rootCapacity(previous);
        if (previousCapacity > 0 && !hasValidCharge(previous, previousCapacity)) {
            throw new IllegalArgumentException("Invalid live Just Dire Things helmet charge");
        }
        // A first powered tier starts empty. A source snapshot never refills a live root.
        if (previousCapacity > 0 && capacity > 0 && previous.has(charge)) {
            output.set(charge, Math.min(previous.getOrDefault(charge, 0), capacity));
        }
    }

    private int sourceCapacity(ItemStack source) {
        return capacities.getOrDefault(source.getItem(), 0);
    }

    int poweredSources(ItemStack root) {
        var data = MixedHelmetStructure.validData(root).orElse(null);
        if (data == null) {
            return 0;
        }
        int left = sourceCapacity(data.left().source()) > 0 ? 1 : 0;
        int right = sourceCapacity(data.right().source()) > 0 ? 1 : 0;
        return left + right;
    }

    private int rootCapacity(ItemStack root) {
        var data = MixedHelmetStructure.validData(root).orElse(null);
        return data == null ? 0 : Math.max(sourceCapacity(data.left().source()), sourceCapacity(data.right().source()));
    }

    private int sourceCharge(ItemStack source, int capacity) {
        if (capacity == 0) {
            return 0;
        }
        if (!hasValidCharge(source, capacity)) {
            throw new IllegalArgumentException("Invalid Just Dire Things helmet source charge");
        }
        return source.getOrDefault(charge, 0);
    }

    private boolean hasValidCharge(ItemStack stack, int capacity) {
        int amount = stack.getOrDefault(charge, 0);
        return amount >= 0 && amount <= capacity;
    }

    /** A retained capability follows the current slot, including its amount and eligible sources. */
    private final class LiveHandler implements EnergyHandler {
        private final ItemAccess access;

        private LiveHandler(ItemAccess access) {
            this.access = access;
        }

        private @Nullable EnergyHandler current() {
            if (access.getAmount() != 1) {
                return null;
            }
            var root = access.getResource().toStack();
            int capacity = rootCapacity(root);
            return capacity > 0 && hasValidCharge(root, capacity) ? new ItemAccessEnergyHandler(access, charge, capacity) : null;
        }

        @Override
        public long getAmountAsLong() {
            var handler = current();
            return handler == null ? 0 : handler.getAmountAsLong();
        }

        @Override
        public long getCapacityAsLong() {
            var handler = current();
            return handler == null ? 0 : handler.getCapacityAsLong();
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            TransferPreconditions.checkNonNegative(amount);
            var handler = current();
            return handler == null ? 0 : handler.insert(amount, transaction);
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            TransferPreconditions.checkNonNegative(amount);
            var handler = current();
            return handler == null ? 0 : handler.extract(amount, transaction);
        }
    }
}
