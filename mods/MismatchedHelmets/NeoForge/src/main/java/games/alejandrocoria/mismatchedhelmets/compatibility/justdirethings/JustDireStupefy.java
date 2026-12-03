package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public final class JustDireStupefy {
    private static final String JDT = "com.direwolf20.justdirethings.";
    static final String ABILITY = "stupefy";
    static final String PARTICLES_COMPONENT = "stupefy_custom_setting";
    private static final AtomicBoolean BAD_CLOCK_WARNED = new AtomicBoolean();
    private static final AtomicBoolean API_WARNED = new AtomicBoolean();
    private static final AtomicBoolean SOUND_WARNED = new AtomicBoolean();
    private static final AtomicBoolean HUD_WARNED = new AtomicBoolean();
    private static final Set<ServerPlayer> casting = ConcurrentHashMap.newKeySet();
    private static volatile @Nullable Api api;
    private static volatile boolean targetReady;

    private JustDireStupefy() {
    }

    public static void initialize(IEventBus bus) {
        if (ModList.get().isLoaded("justdirethings")) {
            bus.addListener((RegisterCapabilitiesEvent event) -> bind());
        }
    }

    private static void bind() {
        try {
            var lookup = MethodHandles.publicLookup();
            var abilityType = Class.forName(JDT + "common.items.interfaces.Ability");
            var tool = Class.forName(JDT + "common.items.interfaces.ToggleableTool");
            var powered = Class.forName(JDT + "common.items.interfaces.PoweredItem");
            var params = Class.forName(JDT + "common.items.interfaces.AbilityParams");
            var record = Class.forName(JDT + "common.items.interfaces.ToolRecords$AbilityCooldown");
            var helpers = Class.forName(JDT + "common.items.interfaces.Helpers");
            var miscTools = Class.forName(JDT + "util.MiscTools");
            var ability = abilityType.getField("STUPEFY").get(null);
            int fe = (int) abilityType.getMethod("getFeCost").invoke(ability);
            int durability = (int) abilityType.getMethod("getDurabilityCost").invoke(ability);
            var profiles = new HashMap<Item, Profile>();
            for (String tier : List.of("blazegold", "celestigem", "eclipsealloy")) {
                var item = BuiltInRegistries.ITEM.getValue(id(tier + "_helmet"));
                if (!tool.isInstance(item) || !(tool.getMethod("getAllAbilities").invoke(item) instanceof Set<?> supported)
                        || !supported.contains(ability)) {
                    throw new IllegalStateException("Unsupported native Stupefy provider " + tier);
                }
                var settings = tool.getMethod("getAbilityParams", abilityType).invoke(item, ability);
                var profile = new Profile(powered.isInstance(item), params.getField("activeCooldown").getInt(settings),
                        params.getField("cooldown").getInt(settings));
                if (fe <= 0 || durability <= 0 || profile.active <= 0 || profile.inactive <= 0) {
                    throw new IllegalStateException("Invalid native Stupefy cost or duration");
                }
                profiles.put(item, profile);
            }

            var clock = new ClockApi(
                    lookup.findVirtual(record, "abilityName", MethodType.methodType(String.class))
                            .asType(MethodType.methodType(String.class, Object.class)),
                    lookup.findVirtual(record, "cooldownTicks", MethodType.methodType(int.class))
                            .asType(MethodType.methodType(int.class, Object.class)),
                    lookup.findVirtual(record, "isactive", MethodType.methodType(boolean.class))
                            .asType(MethodType.methodType(boolean.class, Object.class)),
                    lookup.findConstructor(record, MethodType.methodType(void.class, String.class, int.class, boolean.class))
                            .asType(MethodType.methodType(Object.class, String.class, int.class, boolean.class)));
            DataComponentType<List<Object>> clocks = listComponent("ability_cooldowns",
                    "[{\"ability_name\":\"stupefy\",\"cooldown_ticks\":100,\"is_active\":true}]", record);
            DataComponentType<List<String>> targets = listComponent("stupefy_targets",
                    "[\"00000000-0000-0000-0000-000000000000\"]", String.class);
            api = new Api(Map.copyOf(profiles), fe, durability, clocks, targets, clock,
                    JustDireHelmetState.component("forge_energy", new JsonPrimitive(0), Integer.class),
                    lookup.findVirtual(tool, "canUseAbilityAndDurability", MethodType.methodType(boolean.class, ItemStack.class, abilityType))
                            .asType(MethodType.methodType(boolean.class, Item.class, ItemStack.class, Object.class)), ability,
                    lookup.findStatic(tool, "getCustomSetting", MethodType.methodType(int.class, ItemStack.class, String.class)),
                    lookup.findStatic(miscTools, "getEntityLookedAt", MethodType.methodType(Entity.class, Player.class, double.class)),
                    lookup.findStatic(helpers, "playSoundToAll", MethodType.methodType(void.class, Player.class, SoundEvent.class, float.class, float.class)));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            bindingFailure(failure);
        }
    }

    static void targetReady(boolean ready) {
        targetReady = ready;
    }

    static void inherit(ItemStack output, ItemStack first, ItemStack second) {
        var binding = api;
        var item = binding == null ? null : JustDireHelmetState.nativeHelmet(output);
        var profile = item == null ? null : binding.profiles.get(item);
        if (profile == null) {
            return;
        }

        long wait = 0;
        for (var source : List.of(first, second)) {
            if (!binding.profiles.containsKey(source.getItem())) {
                continue;
            }
            var clock = readClock(binding, source.getOrDefault(binding.clocks, List.of()));
            if (clock != null) {
                wait = Math.max(wait, (long) clock.ticks + (clock.active ? profile.inactive : 0));
            }
        }
        if (wait > 0) {
            output.set(binding.clocks, List.of(newClock(binding, (int) Math.min(wait, Integer.MAX_VALUE), false)));
        }
    }

    public static ItemStack targetView(ItemStack root, ItemStack mindFog) {
        var binding = api;
        if (!targetReady || binding == null || !MixedHelmetStructure.isMixedItem(root)) {
            return mindFog;
        }
        List<String> targets = root.getOrDefault(binding.targets, List.of());
        if (targets.isEmpty()) {
            return mindFog;
        }

        try {
            var records = root.getOrDefault(binding.clocks, List.of());
            var clock = readClock(binding, records);
            if (clock == null || !clock.active) {
                return mindFog;
            }
            var view = JustDireHelmetState.passiveView(root, ABILITY);
            if (view.isEmpty()) {
                return mindFog;
            }
            if (mindFog != root) {
                if (view.getItem() != mindFog.getItem()) {
                    return mindFog;
                }
                JustDireHelmetState.copyAbilityControls(root, mindFog, ABILITY);
                view = mindFog;
            }
            view.set(binding.clocks, List.of(records.get(clock.index)));
            view.set(binding.targets, targets);
            return view;
        } catch (IllegalArgumentException invalid) {
            warnClock();
            return mindFog;
        }
    }

    /** The input route authorizes the binding before invoking this server action. */
    public static boolean activate(ServerPlayer player, int slot, ItemStack root) {
        var binding = api;
        if (!targetReady || binding == null || !current(player, slot, root) || !casting.add(player)) {
            return false;
        }
        try {
            var before = root.copy();
            var cast = prepareCast(binding, player, root);
            if (cast == null || api != binding || !current(player, slot, root) || !ItemStack.matches(before, root)
                    || !cast.mob.isAlive() || cast.mob.level() != player.level()) {
                return false;
            }

            // The full native cast changes the mob before payment and returns false even on a hit.
            if (cast.profile.powered) {
                if (!payEnergy(binding, player, slot, root, before, cast.bill)) {
                    return false;
                }
            } else if (cast.bill > 0) {
                root.hurtAndBreak(cast.bill, player.level(), player, item -> broken(player, slot, root, item));
            }
            if (!root.isEmpty() && present(player, slot, root)) {
                root.set(binding.clocks, cast.clocks);
                root.set(binding.targets, cast.targets);
            }
            cast.mob.setTarget(null);
            play(binding, player, SoundEvents.ILLUSIONER_CAST_SPELL, .5F, .75F);
            if (cast.particles) {
                player.level().sendParticles(ParticleTypes.WHITE_SMOKE, cast.mob.getX(), cast.mob.getEyeY(), cast.mob.getZ(),
                        20, .25, .2, .25, 0);
            }
            return true;
        } finally {
            casting.remove(player);
        }
    }

    private static @Nullable Cast prepareCast(Api binding, ServerPlayer player, ItemStack root) {
        var view = JustDireHelmetState.passiveView(root, ABILITY);
        var profile = view.isEmpty() ? null : binding.profiles.get(view.getItem());
        if (profile == null) {
            return null;
        }
        try {
            var records = root.getOrDefault(binding.clocks, List.of());
            if (readClock(binding, records) != null
                    || !(boolean) binding.canUse.invokeExact(view.getItem(), view, binding.ability)) {
                return null;
            }
            if (!((Entity) binding.raycast.invokeExact((Player) player, 32.0) instanceof Mob mob)) {
                return null;
            }
            int bill = profile.powered ? discountedBill(binding.fe, player, root) : binding.durability;
            var clocks = new ArrayList<>(records);
            clocks.add(newClock(binding, profile.active, true));
            boolean particles = (int) binding.particles.invokeExact(root, ABILITY) == 0;
            return new Cast(profile, mob, player.isCreative() ? 0 : bill, particles, List.copyOf(clocks), List.of(mob.getStringUUID()));
        } catch (IllegalArgumentException invalid) {
            warnClock();
            return null;
        } catch (Throwable failure) {
            bindingFailure(failure);
            return null;
        }
    }

    private static int discountedBill(int base, ServerPlayer player, ItemStack root) {
        int unbreaking = root.getEnchantmentLevel(player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.UNBREAKING));
        return (int) Math.max(0, base - base * Math.min(1, unbreaking * .1));
    }

    private static boolean payEnergy(Api binding, ServerPlayer player, int slot, ItemStack root, ItemStack before, int bill) {
        var access = ItemAccess.forStack(root);
        var energy = access.getCapability(Capabilities.Energy.ITEM);
        if (energy == null || energy.getAmountAsInt() < binding.fe) {
            return false;
        }
        var after = before.copy();
        after.set(binding.energy, energy.getAmountAsInt() - bill);
        try (var transaction = Transaction.openRoot()) {
            if (bill > 0 && energy.extract(bill, transaction) != bill) {
                return false;
            }
            if (!current(player, slot, root) || !ItemStack.matches(before, root)
                    || !ItemStack.matches(bill == 0 ? before : after, access.getResource().toStack())) {
                return false;
            }
            transaction.commit();
            return true;
        }
    }

    private static boolean current(ServerPlayer player, int slot, ItemStack root) {
        return player.isAlive() && !player.isSpectator() && player.containerMenu == player.inventoryMenu
                && !root.isEmpty() && present(player, slot, root);
    }

    private static boolean present(ServerPlayer player, int slot, ItemStack root) {
        return JustDireSettingsNetwork.supportedSlot(slot) && slot < player.getInventory().getContainerSize()
                && player.getInventory().getItem(slot) == root;
    }

    private static void broken(ServerPlayer player, int slot, ItemStack root, Item item) {
        // A break can invoke callbacks before the inventory location is reported.
        if (present(player, slot, root)) {
            if (slot == JustDireInputNetwork.headSlot()) {
                player.onEquippedItemBroken(item, EquipmentSlot.HEAD);
                return;
            }
            if (slot == Inventory.SLOT_OFFHAND) {
                player.onEquippedItemBroken(item, EquipmentSlot.OFFHAND);
                return;
            }
            if (slot == player.getInventory().getSelectedSlot()) {
                player.onEquippedItemBroken(item, EquipmentSlot.MAINHAND);
                return;
            }
        }
        player.awardStat(Stats.ITEM_BROKEN.get(item));
    }

    public static void tick(ItemStack root, Entity wearer, @Nullable EquipmentSlot slot) {
        var binding = api;
        if (binding == null || slot != EquipmentSlot.HEAD || !(wearer instanceof ServerPlayer player)
                || player.getItemBySlot(slot) != root || !root.has(binding.clocks)) {
            return;
        }
        var item = JustDireHelmetState.nativeHelmet(root);
        var profile = item == null ? null : binding.profiles.get(item);
        if (profile == null) {
            return;
        }

        var records = root.getOrDefault(binding.clocks, List.of());
        Clock clock;
        try {
            clock = readClock(binding, records);
        } catch (IllegalArgumentException invalid) {
            warnClock();
            return;
        }
        if (clock == null) {
            return;
        }
        var updated = new ArrayList<>(records);
        if (clock.ticks > 1) {
            updated.set(clock.index, newClock(binding, clock.ticks - 1, clock.active));
        } else if (clock.active) {
            updated.set(clock.index, newClock(binding, profile.inactive, false));
            root.remove(binding.targets);
        } else {
            updated.remove(clock.index);
        }
        if (updated.isEmpty()) {
            root.remove(binding.clocks);
        } else {
            root.set(binding.clocks, List.copyOf(updated));
        }
        if (clock.ticks == 1) {
            play(binding, player, clock.active ? SoundEvents.CONDUIT_DEACTIVATE : SoundEvents.ENDER_EYE_DEATH, 1, 1);
        }
    }

    public static ItemStack hudView(ItemStack root, EquipmentSlot slot) {
        var binding = api;
        if (slot != EquipmentSlot.HEAD || binding == null || !root.has(binding.clocks)) {
            return root;
        }
        var item = JustDireHelmetState.nativeHelmet(root);
        var profile = item == null ? null : binding.profiles.get(item);
        if (profile == null) {
            return root;
        }
        try {
            var clock = readClock(binding, root.getOrDefault(binding.clocks, List.of()));
            if (clock == null) {
                return root;
            }
            int duration = clock.active ? profile.active : profile.inactive;
            var view = new ItemStack(item);
            view.set(binding.clocks, List.of(newClock(binding, Math.min(clock.ticks, duration), clock.active)));
            return view;
        } catch (RuntimeException | LinkageError failure) {
            if (!(failure instanceof IllegalArgumentException invalid && invalid.getCause() == null)
                    && HUD_WARNED.compareAndSet(false, true)) {
                HelmetsContent.LOG.warn("Could not project a mixed helmet Stupefy cooldown", failure);
            }
            return root;
        }
    }

    private static @Nullable Clock readClock(Api binding, List<Object> records) {
        Clock result = null;
        try {
            for (int i = 0; i < records.size(); i++) {
                var entry = records.get(i);
                if (!ABILITY.equals((String) binding.clock.name.invokeExact(entry))) {
                    continue;
                }
                int ticks = (int) binding.clock.ticks.invokeExact(entry);
                if (result != null || ticks <= 0) {
                    throw new IllegalArgumentException("Invalid or duplicate Stupefy cooldown");
                }
                result = new Clock(i, ticks, (boolean) binding.clock.active.invokeExact(entry));
            }
            return result;
        } catch (IllegalArgumentException invalid) {
            throw invalid;
        } catch (Throwable failure) {
            if (failure instanceof Error fatal && !(fatal instanceof LinkageError)) {
                throw fatal;
            }
            throw new IllegalArgumentException("Could not read native Stupefy cooldown", failure);
        }
    }

    private static Object newClock(Api binding, int ticks, boolean active) {
        try {
            return binding.clock.create.invokeExact(ABILITY, ticks, active);
        } catch (Throwable failure) {
            if (failure instanceof Error fatal && !(fatal instanceof LinkageError)) {
                throw fatal;
            }
            throw new IllegalArgumentException("Could not create native Stupefy cooldown", failure);
        }
    }

    private static void play(Api binding, Player player, SoundEvent sound, float volume, float pitch) {
        try {
            binding.sound.invokeExact(player, sound, volume, pitch);
        } catch (Throwable failure) {
            if (failure instanceof Error fatal && !(fatal instanceof LinkageError)) {
                throw fatal;
            }
            if (SOUND_WARNED.compareAndSet(false, true)) {
                HelmetsContent.LOG.warn("Could not play native Just Dire Things Stupefy feedback", failure);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> DataComponentType<List<T>> listComponent(String name, String json, Class<?> element) {
        var type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(id(name)).orElseThrow().value();
        if (type.codec() == null || !(type.codec().parse(JsonOps.INSTANCE, JsonParser.parseString(json))
                .getOrThrow() instanceof List<?> list) || list.size() != 1 || !element.isInstance(list.getFirst())) {
            throw new IllegalStateException("Unsupported native Stupefy component " + name);
        }
        return (DataComponentType<List<T>>) type;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("justdirethings", path);
    }

    private static void warnClock() {
        if (BAD_CLOCK_WARNED.compareAndSet(false, true)) {
            HelmetsContent.LOG.warn("Mixed helmet Stupefy refused an invalid cooldown record");
        }
    }

    private static void bindingFailure(Throwable failure) {
        if (failure instanceof Error fatal && !(fatal instanceof LinkageError)) {
            throw fatal;
        }
        api = null;
        if (API_WARNED.compareAndSet(false, true)) {
            HelmetsContent.LOG.warn("Could not use the native Just Dire Things Stupefy API", failure);
        }
    }

    private record Profile(boolean powered, int active, int inactive) {
    }

    private record Clock(int index, int ticks, boolean active) {
    }

    private record ClockApi(MethodHandle name, MethodHandle ticks, MethodHandle active, MethodHandle create) {
    }

    private record Cast(Profile profile, Mob mob, int bill, boolean particles, List<Object> clocks, List<String> targets) {
    }

    private record Api(Map<Item, Profile> profiles, int fe, int durability, DataComponentType<List<Object>> clocks,
                       DataComponentType<List<String>> targets, ClockApi clock, DataComponentType<Integer> energy,
                       MethodHandle canUse, Object ability, MethodHandle particles, MethodHandle raycast, MethodHandle sound) {
    }
}
