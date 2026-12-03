package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class JustDireHelmetPassives {
    private static final String NATIVE = "com.direwolf20.justdirethings.common.items.interfaces.";
    private static volatile boolean targetReady;
    private static volatile boolean lightmapReady;
    private static volatile boolean waterReady;
    private static volatile Check vision;
    private static volatile Water water;

    private JustDireHelmetPassives() {
    }

    public static void initialize(IEventBus bus) {
        if (ModList.get().isLoaded("justdirethings")) {
            bus.addListener(JustDireHelmetPassives::bind);
        }
    }

    private static void bind(RegisterCapabilitiesEvent event) {
        try {
            vision = bindCheck("NIGHTVISION", "canUseAbilityAndDurability");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            HelmetsContent.LOG.warn("Could not bind Just Dire Things Night Vision", failure);
        }
        try {
            var check = bindCheck("WATERBREATHING", "canUseAbility");
            var methods = Class.forName(NATIVE + "AbilityMethods");
            var action = MethodHandles.publicLookup().findStatic(methods, "waterBreathing",
                    MethodType.methodType(boolean.class, Level.class, Player.class, ItemStack.class))
                    .asType(MethodType.methodType(void.class, Level.class, Player.class, ItemStack.class));
            water = new Water(check, action);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            HelmetsContent.LOG.warn("Could not bind Just Dire Things Water Breathing", failure);
        }
    }

    private static Check bindCheck(String ability, String method) throws ReflectiveOperationException {
        var abilityType = Class.forName(NATIVE + "Ability");
        var tool = Class.forName(NATIVE + "ToggleableTool");
        var check = MethodHandles.publicLookup().findVirtual(tool, method, MethodType.methodType(boolean.class, ItemStack.class, abilityType))
                .asType(MethodType.methodType(boolean.class, Item.class, ItemStack.class, Object.class));
        return new Check(abilityType.getField(ability).get(null), check);
    }

    static void targetReady(boolean ready) {
        targetReady = ready;
    }

    static void lightmapReady(boolean ready) {
        lightmapReady = ready;
    }

    static void waterReady(boolean ready) {
        waterReady = ready;
    }

    public static ItemStack mindFogView(ItemStack head) {
        if (!targetReady) {
            return head;
        }
        var view = JustDireHelmetState.passiveView(head, "mindfog");
        return view.isEmpty() ? head : view;
    }

    public static boolean nightVision(ItemStack head) {
        var binding = vision;
        if (!lightmapReady || binding == null) {
            return false;
        }
        var view = JustDireHelmetState.passiveView(head, "nightvision");
        try {
            return binding.allows(view);
        } catch (Throwable failure) {
            vision = null;
            report("Night Vision", failure);
            return false;
        }
    }

    public static void tick(ItemStack root, ServerLevel level, Entity entity, EquipmentSlot slot) {
        var binding = water;
        if (!waterReady || binding == null || slot != EquipmentSlot.HEAD || !(entity instanceof ServerPlayer player)
                || player.getItemBySlot(slot) != root || !player.isInWater()) {
            return;
        }
        var view = JustDireHelmetState.passiveView(root, "waterbreathing");
        try {
            if (binding.check.allows(view)) {
                binding.action.invokeExact((Level) level, (Player) player, root);
            }
        } catch (Throwable failure) {
            water = null;
            report("Water Breathing", failure);
        }
    }

    public static void payForWaterBreathing(ItemStack stack, LivingEntity wearer, Object ability, Operation<Void> original) {
        if (!MixedHelmetStructure.isMixedItem(stack)) {
            original.call(stack, wearer, ability);
            return;
        }
        var binding = water;
        if (!waterReady || binding == null || binding.check.ability != ability
                || wearer.getItemBySlot(EquipmentSlot.HEAD) != stack) {
            return;
        }
        var live = JustDireHelmetEnergy.access(stack);
        var view = JustDireHelmetState.passiveView(stack, "waterbreathing");
        var quote = view.isEmpty() ? null : JustDireHelmetEnergy.access(view);
        if (live == null || quote == null) {
            return;
        }

        // The native helper accounts for Unbreaking, player mode and partial extraction on a detached view.
        int before = quote.getAmountAsInt();
        original.call(view, wearer, ability);
        int debit = before - quote.getAmountAsInt();
        if (debit > 0 && wearer.getItemBySlot(EquipmentSlot.HEAD) == stack) {
            try (var transaction = Transaction.openRoot()) {
                live.extract(debit, transaction);
                transaction.commit();
            }
        }
    }

    private static void report(String ability, Throwable failure) {
        if (failure instanceof Error fatal && !(fatal instanceof LinkageError)) {
            throw fatal;
        }
        HelmetsContent.LOG.warn("Just Dire Things mixed helmet {} disabled after a native call failed", ability, failure);
    }

    private record Check(Object ability, MethodHandle query) {
        boolean allows(ItemStack view) throws Throwable {
            return !view.isEmpty() && (boolean) query.invokeExact(view.getItem(), view, ability);
        }
    }

    private record Water(Check check, MethodHandle action) {
    }
}
