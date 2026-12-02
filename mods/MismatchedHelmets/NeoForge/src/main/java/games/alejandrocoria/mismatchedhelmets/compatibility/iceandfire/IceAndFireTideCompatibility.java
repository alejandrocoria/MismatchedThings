package games.alejandrocoria.mismatchedhelmets.compatibility.iceandfire;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.mixin.compatibility.iceandfire.IceAndFireTideArmorAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

/** Audited Tide consumer only: never forwards a source item's tick or lends its snapshot. */
public final class IceAndFireTideCompatibility {
    private static final String NATIVE_CLASS = "com.iafenvoy.iceandfire.item.armor.SeaSerpentArmorItem";
    private static final Identifier RECEIVER_ID = Identifier.parse("iceandfire:tide_blue_helmet");
    private static final AtomicBoolean WARNED = new AtomicBoolean();
    private static Item receiver;
    private static volatile boolean disabled;

    private IceAndFireTideCompatibility() {
    }

    public static void initialize() {
        var api = IceAndFireTideApi.inspect();
        if (!api.available()) {
            disabled = true;
            if (api.present()) {
                disable(api.reason());
            }
        }
    }

    public static boolean recognizes(Entity entity, EquipmentSlot slot) {
        if (disabled || slot != EquipmentSlot.HEAD || !(entity instanceof Player player)) {
            return false;
        }
        try {
            return MixedHelmetStructure.validData(player.getItemBySlot(slot)).filter(data ->
                    nativeHelmet(data.left().source().getItem()) || nativeHelmet(data.right().source().getItem())).isPresent()
                    && ready();
        } catch (LinkageError failure) {
            // Preflight only: native gameplay may already have side effects and must not be retried.
            disable("pre-invocation linkage failure: " + failure.getClass().getSimpleName());
            return false;
        }
    }

    private static boolean nativeHelmet(Item item) {
        return item != null && item.getClass().getName().equals(NATIVE_CLASS)
                && item instanceof IceAndFireTideArmorAccess access
                && access.mismatchedhelmets$tideArmorType() != null
                && access.mismatchedhelmets$tideArmorType().getSlot() == EquipmentSlot.HEAD;
    }

    private static boolean ready() {
        if (receiver == null) {
            receiver = resolveReceiver();
        }
        boolean ready = nativeHelmet(receiver)
                && receiver instanceof IceAndFireTideReadiness entry && entry.mismatchedhelmets$tideEntryReady()
                && receiver instanceof IceAndFireTideReadiness.Base base && base.mismatchedhelmets$tideBaseReady();
        if (!ready) {
            disable("fixed receiver or final entry/base readiness unavailable");
        }
        return ready;
    }

    private static Item resolveReceiver() {
        return BuiltInRegistries.ITEM.get(RECEIVER_ID).map(holder -> holder.value()).orElse(null);
    }

    private static void disable(String reason) {
        disabled = true;
        if (WARNED.compareAndSet(false, true)) {
            LoggerFactory.getLogger(IceAndFireTideCompatibility.class).warn("Ice and Fire Tide adapter disabled: {}", reason);
        }
    }

    public static void activate(ItemStack root, ServerLevel level, Entity entity, EquipmentSlot tickSlot) {
        if (tickSlot != EquipmentSlot.HEAD || !(entity instanceof Player player)
                || player.getItemBySlot(EquipmentSlot.HEAD) != root || !recognizes(player, EquipmentSlot.HEAD)) {
            return;
        }
        // Final proof permits this fixed receiver + disposable carrier, not arbitrary item dispatch.
        // Equipment and both stored sources remain owned by the player/root throughout the call.
        receiver.inventoryTick(new ItemStack(receiver), level, player, EquipmentSlot.HEAD);
    }
}
