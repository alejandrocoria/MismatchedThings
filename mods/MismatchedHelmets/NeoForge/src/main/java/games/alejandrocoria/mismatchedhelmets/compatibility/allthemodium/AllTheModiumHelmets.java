package games.alejandrocoria.mismatchedhelmets.compatibility.allthemodium;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Modifier;

/** One audited native wearer tick, without ticking or rewriting stored sources. */
public final class AllTheModiumHelmets {
    private static final ResourceKey<Item> ALLTHEMODIUM = key("allthemodium_helmet");
    private static final ResourceKey<Item> VIBRANIUM = key("vibranium_helmet");
    private static final ResourceKey<Item> UNOBTAINIUM = key("unobtainium_helmet");
    private static final String RECEIVER = "net.allthemods.allthemodium.common.items.ModiumHelmetItem";
    private static final ClassValue<Boolean> TICK_READY = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            boolean ready = type.getName().equals(RECEIVER) && declaresTick(type);
            if (!ready) {
                HelmetsContent.LOG.warn("AllTheModium mixed helmet tick disabled: incompatible receiver {}", type.getName());
            }
            return ready;
        }
    };

    private AllTheModiumHelmets() {
    }

    public static boolean eligible(ItemStack root) {
        return receiver(root) != null;
    }

    public static ItemStack recognize(ItemStack original, Player player, EquipmentSlot slot) {
        if (!original.isEmpty() || slot != EquipmentSlot.HEAD) {
            return original;
        }

        var head = player.getItemBySlot(slot);
        // Native HEAD consumers only test presence in their damage and fog handlers.
        return eligible(head) ? head : original;
    }

    public static void tick(ItemStack root, ServerLevel level, Entity entity, EquipmentSlot slot) {
        if (slot != EquipmentSlot.HEAD || !(entity instanceof ServerPlayer player)
                || player.getItemBySlot(EquipmentSlot.HEAD) != root) {
            return;
        }
        Item receiver = receiver(root);
        if (receiver == null || !TICK_READY.get(receiver.getClass())) {
            return;
        }

        // In 4.3.0 the native tick uses only the wearer and slot, so the live root is safe to pass once.
        receiver.inventoryTick(root, level, entity, slot);
    }

    private static Item receiver(ItemStack root) {
        var data = MixedHelmetStructure.validData(root).orElse(null);
        if (data == null) {
            return null;
        }
        var left = data.left().source();
        if (nativeHelmet(left)) {
            return left.getItem();
        }
        var right = data.right().source();
        return nativeHelmet(right) ? right.getItem() : null;
    }

    private static boolean nativeHelmet(ItemStack source) {
        return source.is(ALLTHEMODIUM) || source.is(VIBRANIUM) || source.is(UNOBTAINIUM);
    }

    private static boolean declaresTick(Class<?> type) {
        try {
            var method = type.getDeclaredMethod("inventoryTick", ItemStack.class, ServerLevel.class, Entity.class, EquipmentSlot.class);
            int modifiers = method.getModifiers();
            return method.getReturnType() == void.class && Modifier.isPublic(modifiers)
                    && !Modifier.isStatic(modifiers) && !Modifier.isAbstract(modifiers);
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return false;
        }
    }

    private static ResourceKey<Item> key(String name) {
        return ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("allthemodium", name));
    }
}
