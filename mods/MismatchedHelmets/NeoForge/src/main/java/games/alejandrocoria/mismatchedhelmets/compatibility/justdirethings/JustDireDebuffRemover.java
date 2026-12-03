package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import com.google.gson.JsonPrimitive;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetCooldowns.Clock;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

public final class JustDireDebuffRemover {
    private static final String INTERFACES = "com.direwolf20.justdirethings.common.items.interfaces.";
    static final String ABILITY = "debuffremover";
    private static final ThreadLocal<Cast> CAST = new ThreadLocal<>();
    private static final AtomicBoolean CLOCK_WARNED = new AtomicBoolean();
    private static final AtomicBoolean API_WARNED = new AtomicBoolean();
    private static final AtomicBoolean HUD_WARNED = new AtomicBoolean();
    private static volatile @Nullable Api api;
    private static volatile boolean actionReady;

    private JustDireDebuffRemover() {
    }

    public static void initialize(IEventBus bus) {
        if (ModList.get().isLoaded("justdirethings")) {
            bus.addListener((RegisterCapabilitiesEvent event) -> bind());
        }
    }

    private static void bind() {
        try {
            var lookup = MethodHandles.publicLookup();
            var abilities = Class.forName(INTERFACES + "Ability");
            var tool = Class.forName(INTERFACES + "ToggleableTool");
            var provider = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("justdirethings", "eclipsealloy_helmet"));
            var ability = abilities.getField("DEBUFFREMOVER").get(null);
            if (!tool.isInstance(provider) || !Class.forName(INTERFACES + "PoweredItem").isInstance(provider)
                    || !(tool.getMethod("getAllAbilities").invoke(provider) instanceof Set<?> supported) || !supported.contains(ability)) {
                throw new IllegalStateException("Unsupported native Debuff Remover provider");
            }
            int cost = (int) abilities.getMethod("getFeCost").invoke(ability);
            var params = tool.getMethod("getAbilityParams", abilities).invoke(provider, ability);
            int wait = params.getClass().getField("cooldown").getInt(params);
            if (cost <= 0 || wait <= 0) {
                throw new IllegalStateException("Invalid native Debuff Remover cost or duration");
            }

            api = new Api(ability, provider, cost, wait, JustDireHelmetCooldowns.bind(),
                    JustDireHelmetState.component(ABILITY + "_upgrade_installed", new JsonPrimitive(false), Boolean.class),
                    JustDireHelmetState.component("forge_energy", new JsonPrimitive(0), Integer.class),
                    lookup.findStatic(Class.forName(INTERFACES + "AbilityMethods"), "debuffRemover",
                            MethodType.methodType(boolean.class, Level.class, Player.class, ItemStack.class))
                            .asType(MethodType.methodType(void.class, Level.class, Player.class, ItemStack.class)),
                    lookup.findStatic(Class.forName(INTERFACES + "Helpers"), "playSoundToAll",
                            MethodType.methodType(void.class, Player.class, SoundEvent.class, float.class, float.class)));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            report(failure);
        }
    }

    static void actionReady(boolean ready) {
        actionReady = ready;
    }

    static void inherit(ItemStack output, ItemStack first, ItemStack second) {
        var binding = api;
        if (binding == null || !output.getOrDefault(binding.installed, false)) {
            return;
        }
        int longest = 0;
        for (var source : List.of(first, second)) {
            if (source.is(binding.provider) && source.getOrDefault(binding.installed, false)) {
                var clock = read(binding, source);
                if (clock != null) {
                    longest = Math.max(longest, clock.ticks());
                }
            }
        }
        if (longest > 0) {
            append(binding, output, binding.clocks.entry(ABILITY, longest, false));
        }
    }

    /** The input route must authorize the selected slot and binding before calling this action. */
    public static boolean activate(ServerPlayer player, int slot, ItemStack root) {
        var binding = api;
        if (binding == null || !actionReady || CAST.get() != null || !current(player, slot, root)) {
            return false;
        }
        try {
            if (read(binding, root) != null) {
                return false;
            }
        } catch (IllegalArgumentException invalid) {
            warnClock();
            return false;
        }

        var view = JustDireHelmetState.passiveView(root, ABILITY);
        if (!view.is(binding.provider)) {
            return false;
        }
        var cast = new Cast(binding, player, slot, root, view);
        CAST.set(cast);
        try {
            binding.action.invokeExact((Level) player.level(), (Player) player, view);
            // Both native outcomes return false. The installed wait witnesses an admitted cast.
            return cast.admitted;
        } catch (Throwable failure) {
            report(failure);
            return false;
        } finally {
            CAST.remove();
        }
    }

    public static void publishWait(ItemStack view, Object ability) {
        var cast = CAST.get();
        if (cast == null || cast.view != view || cast.binding.ability != ability || cast.admitted || !cast.current()) {
            return;
        }

        var clock = read(cast.binding, view);
        var energy = JustDireHelmetEnergy.access(cast.root);
        if (clock == null || clock.ticks() != cast.binding.waitTicks || energy == null
                || energy.getAmountAsInt() < cast.binding.cost) {
            cast.stopped = true;
            return;
        }

        var clocks = view.getOrDefault(cast.binding.clocks.type(), List.of());
        append(cast.binding, cast.root, clocks.get(clock.index()));
        cast.expected = cast.root.copy();
        cast.admitted = true;
    }

    public static boolean suppressNativeDebit(ItemStack view, LivingEntity wearer, Object ability) {
        var cast = CAST.get();
        return cast != null && cast.view == view && cast.player == wearer && cast.binding.ability == ability;
    }

    public static boolean permitsRemoval(ItemStack view, Player player) {
        var cast = CAST.get();
        if (cast == null || cast.view != view || cast.player != player) {
            return true;
        }
        if (!cast.admitted || cast.stopped || !cast.current() || !pay(cast)) {
            cast.stopped = true;
            return false;
        }
        return true;
    }

    private static boolean pay(Cast cast) {
        var access = ItemAccess.forStack(cast.root);
        var energy = access.getCapability(Capabilities.Energy.ITEM);
        if (energy == null) {
            return false;
        }
        int balance = energy.getAmountAsInt();
        if (balance < cast.binding.cost) {
            return false;
        }

        // Native removal can call listeners that move the helmet, so settle before the attempt.
        int debit = cast.player.isCreative() ? 0 : JustDireHelmetEnergy.discountedAbilityDebit(cast.binding.cost, cast.player, cast.root);
        var after = cast.expected.copy();
        if (debit > 0) {
            after.set(cast.binding.energy, balance - debit);
        }
        try (var transaction = Transaction.openRoot()) {
            if ((debit > 0 && energy.extract(debit, transaction) != debit) || !cast.current()
                    || !ItemStack.matches(after, access.getResource().toStack())) {
                return false;
            }
            transaction.commit();
        }
        cast.expected = after;
        cast.view.set(cast.binding.energy, balance - debit);
        return true;
    }

    public static void tick(ItemStack root, Entity wearer, @Nullable EquipmentSlot slot) {
        var binding = api;
        if (binding == null || slot != EquipmentSlot.HEAD || !(wearer instanceof ServerPlayer player)
                || player.getItemBySlot(slot) != root || !root.has(binding.clocks.type())
                || !root.getOrDefault(binding.installed, false) || JustDireHelmetState.nativeHelmet(root) != binding.provider) {
            return;
        }

        try {
            var clock = read(binding, root);
            if (clock == null) {
                return;
            }
            var updated = new ArrayList<>(root.getOrDefault(binding.clocks.type(), List.of()));
            if (clock.ticks() > 1) {
                updated.set(clock.index(), binding.clocks.entry(ABILITY, clock.ticks() - 1, false));
            } else {
                updated.remove(clock.index());
            }
            if (updated.isEmpty()) {
                root.remove(binding.clocks.type());
            } else {
                root.set(binding.clocks.type(), List.copyOf(updated));
            }
            if (clock.ticks() == 1) {
                binding.sound.invokeExact((Player) player, SoundEvents.ENDER_EYE_DEATH, 1F, 1F);
            }
        } catch (IllegalArgumentException invalid) {
            warnClock();
        } catch (Throwable failure) {
            report(failure);
        }
    }

    static JustDireHelmetCooldownHud.@Nullable Entry hudClock(ItemStack root, Item item) {
        var binding = api;
        if (binding == null || item != binding.provider || !root.has(binding.clocks.type()) || !root.getOrDefault(binding.installed, false)) {
            return null;
        }
        try {
            var clock = read(binding, root);
            return clock == null ? null : binding.clocks.display(clock, ABILITY, binding.waitTicks);
        } catch (RuntimeException | LinkageError failure) {
            if (!(failure instanceof IllegalArgumentException invalid && invalid.getCause() == null)
                    && HUD_WARNED.compareAndSet(false, true)) {
                HelmetsContent.LOG.warn("Could not project a mixed helmet Debuff Remover cooldown", failure);
            }
            return null;
        }
    }

    private static boolean current(ServerPlayer player, int slot, ItemStack root) {
        return player.isAlive() && !player.isSpectator() && player.containerMenu == player.inventoryMenu && root.getCount() == 1
                && JustDireSettingsNetwork.supportedSlot(slot) && slot < player.getInventory().getContainerSize()
                && player.getInventory().getItem(slot) == root;
    }

    private static @Nullable Clock read(Api binding, ItemStack root) {
        var clock = binding.clocks.read(root.getOrDefault(binding.clocks.type(), List.of()), ABILITY);
        if (clock != null && clock.active()) {
            throw new IllegalArgumentException("Debuff Remover only accepts an inactive cooldown");
        }
        return clock;
    }

    private static void append(Api binding, ItemStack root, Object clock) {
        var clocks = new ArrayList<>(root.<List<Object>>getOrDefault(binding.clocks.type(), List.of()));
        clocks.add(clock);
        root.set(binding.clocks.type(), List.copyOf(clocks));
    }

    private static void warnClock() {
        if (CLOCK_WARNED.compareAndSet(false, true)) {
            HelmetsContent.LOG.warn("Mixed helmet Debuff Remover refused an invalid cooldown record");
        }
    }

    private static void report(Throwable failure) {
        if (failure instanceof Error fatal && !(fatal instanceof LinkageError)) {
            throw fatal;
        }
        if (API_WARNED.compareAndSet(false, true)) {
            HelmetsContent.LOG.warn("Could not use the native Just Dire Things Debuff Remover API", failure);
        }
    }

    private static final class Cast {
        private final Api binding;
        private final ServerPlayer player;
        private final int slot;
        private final ItemStack root;
        private final ItemStack view;
        private ItemStack expected;
        private boolean admitted;
        private boolean stopped;

        private Cast(Api binding, ServerPlayer player, int slot, ItemStack root, ItemStack view) {
            this.binding = binding;
            this.player = player;
            this.slot = slot;
            this.root = root;
            this.view = view;
            this.expected = root.copy();
        }

        private boolean current() {
            return JustDireDebuffRemover.current(player, slot, root) && ItemStack.matches(expected, root);
        }
    }

    private record Api(Object ability, Item provider, int cost, int waitTicks, JustDireHelmetCooldowns clocks,
                       DataComponentType<Boolean> installed, DataComponentType<Integer> energy, MethodHandle action, MethodHandle sound) {
    }
}
