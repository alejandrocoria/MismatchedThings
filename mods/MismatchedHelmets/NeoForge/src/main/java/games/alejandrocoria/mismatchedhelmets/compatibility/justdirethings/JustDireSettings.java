package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import com.google.gson.JsonPrimitive;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jspecify.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Native widget metadata and validated edits on the live mixed helmet. */
public final class JustDireSettings {
    private static final String INTERFACES = "com.direwolf20.justdirethings.common.items.interfaces.";
    private static volatile Api api;
    private static volatile boolean lavaSettingsFailed;

    private JustDireSettings() {
    }

    public static void initialize(IEventBus bus) {
        if (ModList.get().isLoaded("justdirethings")) {
            bus.addListener(JustDireSettings::bind);
        }
    }

    private static void bind(RegisterCapabilitiesEvent event) {
        try {
            var ability = Class.forName(INTERFACES + "Ability");
            var tool = Class.forName(INTERFACES + "ToggleableTool");
            var parameters = Class.forName(INTERFACES + "AbilityParams");
            var binding = Class.forName(INTERFACES + "ToolRecords$AbilityBinding");
            var lookup = MethodHandles.publicLookup();
            var settings = new ArrayList<Setting>();
            for (String name : JustDireHelmetState.SUPPORTED_UPGRADES) {
                String particles = JustDireHelmetState.PARTICLE_COMPONENTS.get(name);
                settings.add(new Setting(name, (Enum<?>) ability.getField(name.toUpperCase(Locale.ROOT)).get(null),
                        JustDireHelmetState.component(name + "_upgrade_installed", new JsonPrimitive(false), Boolean.class),
                        JustDireHelmetState.component(name + "_toggle", new JsonPrimitive(true), Boolean.class),
                        JustDireHelmetState.component(name + "_value", new JsonPrimitive(0), Integer.class),
                        JustDireHelmetState.component(name + "_bindingmode", new JsonPrimitive(0), Integer.class),
                        particles == null ? null : JustDireHelmetState.component(particles, new JsonPrimitive(0), Integer.class)));
            }
            var lava = bindLava(ability);
            if (lava != null) {
                settings.add(lava);
            }

            api = new Api(Class.forName("com.direwolf20.justdirethings.common.containers.ToolSettingContainer"), List.copyOf(settings),
                    lookup.findVirtual(tool, "getAbilities", MethodType.methodType(EnumSet.class)).asType(MethodType.methodType(Set.class, Item.class)),
                    lookup.findVirtual(tool, "getAbilityParams", MethodType.methodType(parameters, ability))
                            .asType(MethodType.methodType(Object.class, Item.class, Object.class)),
                    getter(lookup, parameters, "minSlider"), getter(lookup, parameters, "maxSlider"),
                    getter(lookup, parameters, "increment"), getter(lookup, parameters, "defaultValue"),
                    lookup.findVirtual(binding, "abilityName", MethodType.methodType(String.class)).asType(MethodType.methodType(String.class, Object.class)),
                    lookup.findVirtual(binding, "requireEquipped", MethodType.methodType(boolean.class)).asType(MethodType.methodType(boolean.class, Object.class)),
                    lookup.findVirtual(binding, "key", MethodType.methodType(int.class)).asType(MethodType.methodType(int.class, Object.class)),
                    lookup.findVirtual(binding, "isMouse", MethodType.methodType(boolean.class)).asType(MethodType.methodType(boolean.class, Object.class)),
                    lookup.findConstructor(binding, MethodType.methodType(void.class, String.class, int.class, boolean.class, boolean.class))
                            .asType(MethodType.methodType(Object.class, String.class, int.class, boolean.class, boolean.class)),
                    bindings());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            HelmetsContent.LOG.warn("Could not bind Just Dire Things helmet settings", failure);
        }
    }

    private static @Nullable Setting bindLava(Class<?> ability) {
        String name = JustDireLavaRepair.ABILITY;
        try {
            var nativeAbility = (Enum<?>) ability.getField("LAVAREPAIR").get(null);
            var kind = (Enum<?>) ability.getMethod("getSettingType").invoke(nativeAbility);
            if (!kind.name().equals("TOGGLE") || !Boolean.FALSE.equals(ability.getMethod("requiresUpgrade").invoke(nativeAbility))) {
                throw new IllegalStateException("Unsupported native Lava Repair setting type");
            }
            return new Setting(name, nativeAbility, null,
                    JustDireHelmetState.component(name + "_toggle", new JsonPrimitive(true), Boolean.class), null,
                    JustDireHelmetState.component(name + "_bindingmode", new JsonPrimitive(0), Integer.class), null);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            disableLava(failure);
            return null;
        }
    }

    private static MethodHandle getter(MethodHandles.Lookup lookup, Class<?> owner, String field) throws ReflectiveOperationException {
        return lookup.findGetter(owner, field, int.class).asType(MethodType.methodType(int.class, Object.class));
    }

    @SuppressWarnings("unchecked")
    private static DataComponentType<List<Object>> bindings() {
        return (DataComponentType<List<Object>>) BuiltInRegistries.DATA_COMPONENT_TYPE.get(Identifier.parse("justdirethings:ability_bindings"))
                .orElseThrow().value();
    }

    public static boolean available() {
        return api != null;
    }

    static boolean nativeMenu(AbstractContainerMenu menu) {
        var binding = api;
        return binding != null && menu.getClass() == binding.menu;
    }

    public static boolean mixed(ItemStack root) {
        return MixedHelmetStructure.validData(root).isPresent();
    }

    public static boolean validBindingInput(int key, boolean mouse) {
        return mouse ? key >= 2 && key <= 7 : key >= 32 && key <= 348;
    }

    public static Item metadataItem(ItemStack root) {
        return api == null ? null : JustDireHelmetState.nativeHelmet(root);
    }

    public static List<String> supportedAbilities(ItemStack root) {
        var binding = api;
        if (binding == null) {
            return List.of();
        }
        var supported = binding.settings.stream().filter(setting -> profile(binding, root, setting) != null).map(Setting::name).toList();
        return api == binding ? supported : List.of();
    }

    public static List<String> boundAbilities(ItemStack root, int key, boolean mouse, boolean equipped) {
        var binding = api;
        if (binding == null || !validBindingInput(key, mouse) || !mixed(root)) {
            return List.of();
        }
        var records = root.getOrDefault(binding.bindings, List.of());
        if (records.isEmpty()) {
            return List.of();
        }
        var bound = new ArrayList<String>();
        try {
            for (var setting : binding.settings) {
                if (!setting.installedOn(root) || root.getOrDefault(setting.mode, 0) != 2
                        || profile(binding, root, setting) == null) {
                    continue;
                }
                for (Object record : records) {
                    if (setting.name.equals((String) binding.bindingName.invokeExact(record))
                            && key == (int) binding.bindingKey.invokeExact(record)
                            && mouse == (boolean) binding.bindingMouse.invokeExact(record)
                            && (equipped || !(boolean) binding.bindingEquipped.invokeExact(record))) {
                        bound.add(setting.name);
                        break;
                    }
                }
            }
        } catch (Throwable failure) {
            disable(binding, failure);
            return List.of();
        }
        return api == binding ? List.copyOf(bound) : List.of();
    }

    static void togglePassive(ServerPlayer player, ItemStack root, String name) {
        var binding = api;
        var setting = setting(binding, name);
        if (setting == null || JustDireInputNetwork.activeAbility(name)) {
            return;
        }
        boolean enabled = !root.getOrDefault(setting.toggle, true);
        root.set(setting.toggle, enabled);
        player.sendOverlayMessage(Component.translatable("justdirethings.ability", Component.translatable("justdirethings.ability." + name),
                Component.translatable(enabled ? "justdirethings.enabled" : "justdirethings.disabled")));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static EnumSet<?> screenAbilities(ItemStack root) {
        var binding = api;
        if (binding == null) {
            return null;
        }
        EnumSet result = EnumSet.noneOf(binding.settings.getFirst().ability.getDeclaringClass());
        for (var setting : binding.settings) {
            if (profile(binding, root, setting) != null) {
                result.add(setting.ability);
            }
        }
        return api == binding ? result : null;
    }

    public static Object screenParameters(ItemStack root, Object ability) {
        var binding = api;
        if (binding == null) {
            return null;
        }
        var setting = binding.settings.stream().filter(candidate -> candidate.ability == ability).findFirst().orElse(null);
        var profile = setting == null ? null : profile(binding, root, setting);
        return profile == null ? null : profile.parameters;
    }

    public static int screenValue(ItemStack root, String name) {
        var binding = api;
        var setting = setting(binding, name);
        var profile = setting == null ? null : profile(binding, root, setting);
        return profile == null || setting.value == null ? 0
                : Math.clamp(root.getOrDefault(setting.value, profile.defaultValue), profile.minimum, profile.maximum);
    }

    public static Object screenBinding(String name, int key, boolean mouse, boolean equipped) {
        var binding = api;
        var setting = setting(binding, name);
        if (setting == null) {
            return null;
        }
        try {
            return binding.createBinding.invokeExact(name, key, mouse, equipped);
        } catch (Throwable failure) {
            disableSetting(binding, setting, failure);
            return null;
        }
    }

    public static boolean screenEquipped(Object record) {
        var binding = api;
        if (binding == null || record == null) {
            return true;
        }
        try {
            return (boolean) binding.bindingEquipped.invokeExact(record);
        } catch (Throwable failure) {
            disable(binding, failure);
            return true;
        }
    }

    static boolean edit(ItemStack root, JustDireSettingsNetwork.SettingsRequest request) {
        var binding = api;
        var setting = setting(binding, request.ability());
        var profile = setting == null ? null : profile(binding, root, setting);
        if (profile == null || !setting.installedOn(root)) {
            return false;
        }
        switch (request.operation()) {
            case JustDireSettingsNetwork.TOGGLE -> root.set(setting.toggle, !root.getOrDefault(setting.toggle, true));
            case JustDireSettingsNetwork.VALUE -> {
                int value = request.value();
                if (setting.value == null || profile.maximum == profile.minimum || value < profile.minimum || value > profile.maximum
                        || (value - profile.minimum) % profile.increment != 0) {
                    return false;
                }
                root.set(setting.value, value);
            }
            case JustDireSettingsNetwork.BINDING -> {
                return editBinding(binding, root, setting, request);
            }
            case JustDireSettingsNetwork.PARTICLES -> {
                int value = request.value();
                if (setting.particles == null || (value != 0 && value != 1)) {
                    return false;
                }
                root.set(setting.particles, value);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static boolean editBinding(Api binding, ItemStack root, Setting setting, JustDireSettingsNetwork.SettingsRequest request) {
        int mode = request.value();
        if (mode != 0 && mode != 2 || request.key() != -1 && !validBindingInput(request.key(), request.mouse())) {
            return false;
        }
        var updated = new ArrayList<Object>();
        try {
            for (Object record : root.getOrDefault(binding.bindings, List.of())) {
                if (!setting.name.equals((String) binding.bindingName.invokeExact(record))) {
                    updated.add(record);
                }
            }
            if (mode == 2) {
                updated.add(binding.createBinding.invokeExact(setting.name, request.key(), request.mouse(), request.equipped()));
            }
        } catch (Throwable failure) {
            disableSetting(binding, setting, failure);
            return false;
        }
        root.set(binding.bindings, List.copyOf(updated));
        root.set(setting.mode, mode);
        return true;
    }

    private static Setting setting(Api binding, String name) {
        if (binding == null || lavaSettingsFailed && name.equals(JustDireLavaRepair.ABILITY)) {
            return null;
        }
        return binding.settings.stream().filter(candidate -> candidate.name.equals(name)).findFirst().orElse(null);
    }

    private static Profile profile(Api binding, ItemStack root, Setting setting) {
        if (setting.intrinsic()) {
            return lavaProfile(binding, root, setting);
        }

        var data = MixedHelmetStructure.validData(root).orElse(null);
        if (data == null) {
            return null;
        }
        try {
            Item selected = null;
            int tier = -1;
            for (var source : List.of(data.left().source(), data.right().source())) {
                var item = source.getItem();
                int rank = JustDireHelmetState.tier(item);
                if (rank > tier && ((Set<?>) binding.abilities.invokeExact(item)).contains(setting.ability)) {
                    selected = item;
                    tier = rank;
                }
            }
            if (selected == null) {
                return null;
            }

            var profile = parameters(binding, selected, setting);
            // Native toggles and fixed-range abilities do not expose an editable numeric value.
            if (profile.minimum > profile.maximum || profile.defaultValue < profile.minimum || profile.defaultValue > profile.maximum
                    || profile.maximum > profile.minimum && (profile.minimum < 0 || profile.increment <= 0)) {
                throw new IllegalStateException("Unsupported Just Dire Things helmet settings range: " + setting.name);
            }
            return profile;
        } catch (Throwable failure) {
            disable(binding, failure);
            return null;
        }
    }

    private static @Nullable Profile lavaProfile(Api binding, ItemStack root, Setting setting) {
        if (lavaSettingsFailed) {
            return null;
        }
        Item provider = JustDireLavaRepair.provider(root);
        if (provider == null) {
            return null;
        }
        try {
            var profile = parameters(binding, provider, setting);
            if (profile.minimum != -1 || profile.maximum != -1 || profile.increment != -1 || profile.defaultValue != -1) {
                throw new IllegalStateException("Unsupported native Lava Repair parameters");
            }
            return api == binding && !lavaSettingsFailed ? profile : null;
        } catch (Throwable failure) {
            disableLava(failure);
            return null;
        }
    }

    private static Profile parameters(Api binding, Item donor, Setting setting) throws Throwable {
        Object parameters = binding.parameters.invokeExact(donor, (Object) setting.ability);
        return new Profile(parameters, (int) binding.minimum.invokeExact(parameters), (int) binding.maximum.invokeExact(parameters),
                (int) binding.increment.invokeExact(parameters), (int) binding.defaultValue.invokeExact(parameters));
    }

    private static void disableSetting(Api binding, Setting setting, Throwable failure) {
        if (setting.intrinsic()) {
            disableLava(failure);
        } else {
            disable(binding, failure);
        }
    }

    private static synchronized void disableLava(Throwable failure) {
        if (failure instanceof Error fatal && !(fatal instanceof LinkageError)) {
            throw fatal;
        }
        if (!lavaSettingsFailed) {
            lavaSettingsFailed = true;
            HelmetsContent.LOG.warn("Just Dire Things Lava Repair settings became unavailable", failure);
        }
    }

    private static synchronized void disable(Api binding, Throwable failure) {
        if (failure instanceof Error fatal && !(fatal instanceof LinkageError)) {
            throw fatal;
        }
        if (api == binding) {
            api = null;
            HelmetsContent.LOG.warn("Just Dire Things helmet settings became unavailable", failure);
        }
    }

    private record Setting(String name, Enum<?> ability, @Nullable DataComponentType<Boolean> installed, DataComponentType<Boolean> toggle,
                           @Nullable DataComponentType<Integer> value, DataComponentType<Integer> mode, @Nullable DataComponentType<Integer> particles) {
        boolean intrinsic() {
            return installed == null;
        }

        boolean installedOn(ItemStack root) {
            return installed == null || root.getOrDefault(installed, false);
        }
    }

    private record Profile(Object parameters, int minimum, int maximum, int increment, int defaultValue) {
    }

    private record Api(Class<?> menu, List<Setting> settings, MethodHandle abilities, MethodHandle parameters, MethodHandle minimum,
                       MethodHandle maximum, MethodHandle increment, MethodHandle defaultValue, MethodHandle bindingName,
                       MethodHandle bindingEquipped, MethodHandle bindingKey, MethodHandle bindingMouse,
                       MethodHandle createBinding, DataComponentType<List<Object>> bindings) {
    }
}
