package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetItem;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.compatibility.justdirethings.JustDireRefunds;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Conserved root entitlement, returned only by the independently guarded actual-break observer. */
public final class JustDireRefundCompatibility {
    private static final DeferredRegister<DataComponentType<?>> TYPES = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, HelmetsContent.MOD_ID);
    private static final DeferredHolder<DataComponentType<?>, DataComponentType<JustDireRefundCredits>> CREDITS =
            TYPES.register("jdt_refundable_upgrades", () -> DataComponentType.<JustDireRefundCredits>builder()
                                                                             .persistent(JustDireRefundCredits.CODEC)
                                                                             .networkSynchronized(ByteBufCodecs.fromCodec(JustDireRefundCredits.CODEC))
                                                                             .build());
    private static volatile Map<String, Refund> refunds;
    private static final ThreadLocal<Set<ItemStack>> IN_FLIGHT = ThreadLocal.withInitial(() -> Collections.newSetFromMap(new IdentityHashMap<>()));

    private JustDireRefundCompatibility() {
    }

    public static void initialize(IEventBus bus) {
        TYPES.register(bus);
        if (ModList.get().isLoaded("justdirethings")) {
            // Register after item registries, independently of optional refund-item binding success.
            bus.addListener((RegisterCapabilitiesEvent event) -> JustDireRefunds.register(
                    BuiltInRegistries.ITEM.get(HelmetsContent.MIXED_HELMET_ID).orElseThrow().value(),
                    JustDireRefundCompatibility::consume));
        }
    }

    public static DataComponentType<JustDireRefundCredits> component() {
        return CREDITS.get();
    }

    /** Called only after the existing installed-upgrade binder has published its validated metadata. */
    static void bindItems(Map<String, DataComponentType<Boolean>> installedFlags) {
        try {
            var bound = new HashMap<String, Refund>();
            for (var entry : installedFlags.entrySet()) {
                String name = entry.getKey();
                var item = BuiltInRegistries.ITEM.get(Identifier.fromNamespaceAndPath("justdirethings", "upgrade_" + name)).orElseThrow().value();
                bound.put(name, new Refund(item, entry.getValue()));
            }
            refunds = Map.copyOf(bound);
        } catch (RuntimeException | LinkageError failure) {
            HelmetsContent.LOG.warn("Could not bind Just Dire Things refund items; upgrade refunds disabled", failure);
        }
    }

    static void initializeCredits(ItemStack output, List<String> ownerPurchases) {
        if (!ownerPurchases.isEmpty()) {
            output.set(component(), new JustDireRefundCredits(ownerPurchases));
        }
    }

    static void prepare(@Nullable ItemStack previous, ItemStack output) {
        // Override projection even when the optional native binding is unavailable.
        var type = component();
        var credits = previous == null ? null : previous.get(type);
        if (credits == null) {
            output.remove(type);
        } else {
            output.set(type, credits);
        }
    }

    static void addInstallation(ItemStack output, String name) {
        var previous = output.get(component());
        var names = new ArrayList<>(previous == null ? List.<String>of() : previous.names());
        names.add(name);
        output.set(component(), new JustDireRefundCredits(names));
    }

    private static void consume(ItemStack root, int count, LivingEntity owner, Operation<Void> ordinary) {
        var capture = capture(root, count, owner);
        if (capture == null) {
            ordinary.call(root, count);
            return;
        }
        // A foreign shrink wrapper can reenter before count reaches zero. Ownership lasts only this call.
        var inFlight = IN_FLIGHT.get();
        if (!inFlight.add(root)) {
            ordinary.call(root, count);
            return;
        }

        try {
            ordinary.call(root, count);
            complete(capture);
        } finally {
            inFlight.remove(root);
            if (inFlight.isEmpty()) {
                IN_FLIGHT.remove();
            }
        }
    }

    private static @Nullable Capture capture(ItemStack root, int count, LivingEntity owner) {
        var binding = refunds;
        if (binding == null || !(owner instanceof ServerPlayer player) || player.hasInfiniteMaterials() || player.isSpectator()
                || count != 1 || root.getCount() != 1
                || !(root.getItem() instanceof MixedHelmetItem)) {
            return null;
        }
        // Stupefy can break a helmet in the inventory. Combat can break it while a menu is open.
        int target = -1;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (JustDireSettingsNetwork.supportedSlot(slot) && player.getInventory().getItem(slot) == root) {
                target = slot;
                break;
            }
        }
        if (target < 0) {
            return null;
        }

        try {
            if (MixedHelmetStructure.validData(root).isEmpty() || !root.isDamageableItem() || root.getMaxDamage() <= 0
                    || root.getDamageValue() < root.getMaxDamage()) {
                return null;
            }

            var credits = root.get(component());
            if (credits == null || credits.names().isEmpty()) {
                return null;
            }

            var items = new ArrayList<Item>();
            for (String name : credits.names()) {
                var refund = binding.get(name);
                if (refund == null || !root.getOrDefault(refund.installed, false)) {
                    return null;
                }
                items.add(refund.item);
            }
            // Empty-stack getters hide their components. Retain the live map now, plus detached native lists.
            return new Capture(root, player, target, binding, snapshot(root), root.getComponents(), List.copyOf(items));
        } catch (RuntimeException malformedState) {
            return null;
        }
    }

    private static void complete(Capture capture) {
        if (refunds != capture.binding || !capture.root.isEmpty()
                || capture.player.getInventory().getItem(capture.slot) != capture.root) {
            return;
        }

        var shadow = new ItemStack(capture.before.getItem(), 1);
        List.copyOf(shadow.getComponents().keySet()).forEach(shadow::remove);
        shadow.applyComponents(capture.live);
        if (!ItemStack.matches(capture.before, shadow)) {
            return;
        }
        // Consume the receipt before world callbacks. Never retry a cancelled or throwing drop.
        for (Item item : capture.items) {
            capture.player.drop(new ItemStack(item), true);
        }
    }

    private static ItemStack snapshot(ItemStack root) {
        var copy = root.copy();
        // JDT can mutate the containers of these otherwise immutable records.
        for (String name : List.of("ability_bindings", "ability_cooldowns", "stupefy_targets")) {
            var id = Identifier.fromNamespaceAndPath("justdirethings", name);
            BuiltInRegistries.DATA_COMPONENT_TYPE.get(id).ifPresent(holder -> detachList(copy, holder.value()));
        }
        return copy;
    }

    @SuppressWarnings("unchecked")
    private static <T> void detachList(ItemStack copy, DataComponentType<T> type) {
        if (copy.get(type) instanceof List<?> list) {
            copy.set(type, (T) List.copyOf(list));
        }
    }

    private record Refund(Item item, DataComponentType<Boolean> installed) {
    }

    private record Capture(ItemStack root, ServerPlayer player, int slot, Map<String, Refund> binding,
                           ItemStack before, DataComponentMap live, List<Item> items) {
    }
}
