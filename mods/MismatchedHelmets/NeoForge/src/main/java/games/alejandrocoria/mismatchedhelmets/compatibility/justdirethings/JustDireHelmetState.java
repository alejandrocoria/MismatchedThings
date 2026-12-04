package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.data.MixedHelmetData;
import games.alejandrocoria.mismatchedhelmets.interaction.HelmetSmithing;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

public final class JustDireHelmetState implements JustDireHelmetComposition {
    private static final String NAMESPACE = "justdirethings";
    private static final String NATIVE_PACKAGE = "com.direwolf20.justdirethings.";
    private static final List<String> HELMETS = List.of("ferricore_helmet", "blazegold_helmet", "celestigem_helmet", "eclipsealloy_helmet");
    static final List<String> SUPPORTED_UPGRADES = List.of("mindfog", JustDireStupefy.ABILITY, "nightvision", "waterbreathing",
            JustDireHelmetAction.DEBUFF_REMOVER_ID, JustDireHelmetAction.NO_AI_ID);
    static final Map<String, String> PARTICLE_COMPONENTS = Map.of(JustDireStupefy.ABILITY, JustDireStupefy.PARTICLES_COMPONENT,
            JustDireHelmetAction.NO_AI_ID, JustDireHelmetAction.NO_AI_PARTICLES_COMPONENT);
    private static final AtomicBoolean RECIPE_WARNED = new AtomicBoolean();
    private static volatile @Nullable Binding binding;

    public static void initialize(IEventBus bus) {
        if (ModList.get().isLoaded(NAMESPACE)) {
            bus.addListener(JustDireHelmetState::bind);
        }
    }

    private static void bind(RegisterCapabilitiesEvent event) {
        try {
            var abilityClass = Class.forName(NATIVE_PACKAGE + "common.items.interfaces.Ability");
            var toolClass = Class.forName(NATIVE_PACKAGE + "common.items.interfaces.ToggleableTool");
            var poweredClass = Class.forName(NATIVE_PACKAGE + "common.items.interfaces.PoweredItem");
            var recipeClass = Class.forName(NATIVE_PACKAGE + "datagen.recipes.AbilityRecipe");
            var allAbilities = toolClass.getMethod("getAllAbilities");
            var maximumEnergy = poweredClass.getMethod("getMaxEnergy");
            var nativeAbilities = new HashMap<String, Object>();
            var flags = new HashMap<String, DataComponentType<Boolean>>();
            var controls = new ArrayList<DataComponentType<?>>();
            for (String name : SUPPORTED_UPGRADES) {
                nativeAbilities.put(name, abilityClass.getField(name.toUpperCase(Locale.ROOT)).get(null));
                flags.put(name, component(name + "_upgrade_installed", new JsonPrimitive(false), Boolean.class));
                controls.add(registeredComponent(name + "_toggle"));
                controls.add(registeredComponent(name + "_value"));
                controls.add(registeredComponent(name + "_bindingmode"));
            }
            controls.add(registeredComponent("tool_enabled"));
            controls.add(registeredComponent("ability_bindings"));
            for (String name : List.of("lavarepair_toggle", "lavarepair_bindingmode")) {
                BuiltInRegistries.DATA_COMPONENT_TYPE.get(id(name)).ifPresent(holder -> controls.add(holder.value()));
            }
            PARTICLE_COMPONENTS.values().forEach(name -> controls.add(registeredComponent(name)));
            var runningState = List.of(registeredComponent("ability_cooldowns"), registeredComponent("stupefy_targets"));

            var tiers = new HashMap<Item, Set<String>>();
            var capacities = new HashMap<Item, Integer>();
            for (String path : HELMETS) {
                var item = BuiltInRegistries.ITEM.get(id(path)).orElseThrow().value();
                var supported = (Set<?>) allAbilities.invoke(item);
                var names = new HashSet<String>();
                nativeAbilities.forEach((name, ability) -> {
                    if (supported.contains(ability)) {
                        names.add(name);
                    }
                });
                if (!names.contains("mindfog")) {
                    throw new IllegalStateException("Unsupported native Just Dire Things helmet: " + path);
                }
                tiers.put(item, Set.copyOf(names));
                if (poweredClass.isInstance(item)) {
                    int capacity = (int) maximumEnergy.invoke(item);
                    if (capacity <= 0) {
                        throw new IllegalStateException("Invalid native helmet capacity: " + path);
                    }
                    capacities.put(item, capacity);
                }
            }

            var energy = new JustDireHelmetEnergy(component("forge_energy", new JsonPrimitive(0), Integer.class), Map.copyOf(capacities));
            energy.register(event);
            var bound = new Binding(Map.copyOf(tiers), Map.copyOf(flags), List.copyOf(controls), runningState, recipeClass, energy);
            binding = bound;
            JustDireRefundCompatibility.bindItems(bound.upgrades);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            HelmetsContent.LOG.warn("Could not bind Just Dire Things helmet components and recipes", failure);
        }
    }

    @Override
    public void prepare(@Nullable ItemStack previous, ItemStack output, MixedHelmetData data) {
        JustDireLavaRepair.sanitizeProgress(output);
        JustDireRefundCompatibility.prepare(previous, output);
        var left = data.left().source();
        var right = data.right().source();
        boolean nativePair = isNativeHelmet(left) || isNativeHelmet(right);
        var api = binding;
        if (api == null) {
            if (previous == null && nativePair) {
                throw new IllegalArgumentException("Cannot initialize Just Dire Things helmet state without its native API");
            }
            return;
        }
        var oldData = MixedHelmetStructure.validData(previous).orElse(null);
        if (!nativePair && (oldData == null || (!isNativeHelmet(oldData.left().source()) && !isNativeHelmet(oldData.right().source())))) {
            return;
        }

        if (previous == null) {
            var ownerPurchases = new ArrayList<String>();
            for (var upgrade : api.upgrades.entrySet()) {
                String name = upgrade.getKey();
                var flag = upgrade.getValue();
                boolean owned = installed(api, left, name, flag);
                output.remove(flag);
                if (owned || installed(api, right, name, flag)) {
                    output.set(flag, true);
                }
                if (owned) {
                    ownerPurchases.add(name);
                }
            }
            JustDireRefundCompatibility.initializeCredits(output, ownerPurchases);
            // Initial preferences follow the native appearance owner. An ordinary owner supplies defaults.
            var owner = api.tiers.containsKey(left.getItem()) ? left : ItemStack.EMPTY;
            api.controls.forEach(type -> preserve(owner, output, type));
            api.runningState.forEach(output::remove);
            JustDireStupefy.inherit(output, left, right);
            JustDireHelmetAction.inherit(output, left, right);
        } else {
            api.upgrades.values().forEach(type -> preserve(previous, output, type));
            api.controls.forEach(type -> preserve(previous, output, type));
            api.runningState.forEach(type -> preserve(previous, output, type));
        }
        api.energy.prepare(previous, output, left, right);
    }

    @Override
    public SmithingDecision smithing(ServerLevel level, ItemStack template, ItemStack root, ItemStack addition, MixedHelmetData data) {
        var itemId = BuiltInRegistries.ITEM.getKey(addition.getItem());
        if (!itemId.getNamespace().equals(NAMESPACE) || !itemId.getPath().startsWith("upgrade_")) {
            return SmithingDecision.PASS;
        }
        String name = itemId.getPath().substring("upgrade_".length());
        if (!SUPPORTED_UPGRADES.contains(name)) {
            return SmithingDecision.PASS;
        }
        // A declined purchase must never become a source-side installation.
        var api = binding;
        if (api == null) {
            return SmithingDecision.DENIED;
        }
        var flag = api.upgrades.get(name);
        if (root.getOrDefault(flag, false)) {
            return SmithingDecision.DENIED;
        }
        try {
            for (var source : List.of(data.left().source(), data.right().source())) {
                if (!supports(api, source, name)) {
                    continue;
                }
                api.upgrades.values().forEach(type -> preserve(root, source, type));
                var input = new SmithingRecipeInput(template.copy(), source, addition.copy());
                var recipe = level.recipeAccess().getRecipeFor(RecipeType.SMITHING, input, level).orElse(null);
                if (recipe == null || recipe.value().getClass() != api.abilityRecipe) {
                    continue;
                }
                var expected = source.copy();
                expected.set(flag, true);
                var assembled = recipe.value().assemble(input);
                if (assembled.isEmpty()) {
                    continue;
                }
                if (!ItemStack.matches(expected, assembled)) {
                    throw new IllegalStateException("Unexpected result of Just Dire Things recipe " + recipe.id().identifier());
                }
                var output = root.copy();
                output.set(flag, true);
                JustDireRefundCompatibility.addInstallation(output, name);
                return new SmithingDecision(true, Optional.of(new HelmetSmithing.Result(output, recipe, null)));
            }
        } catch (RuntimeException | LinkageError failure) {
            if (RECIPE_WARNED.compareAndSet(false, true)) {
                HelmetsContent.LOG.warn("Just Dire Things helmet upgrade refused", failure);
            }
        }
        return SmithingDecision.DENIED;
    }

    private static boolean installed(Binding api, ItemStack source, String name, DataComponentType<Boolean> flag) {
        return supports(api, source, name) && source.getOrDefault(flag, false);
    }

    private static boolean supports(Binding api, ItemStack source, String name) {
        return api.tiers.getOrDefault(source.getItem(), Set.of()).contains(name);
    }

    static int tier(Item item) {
        var api = binding;
        return api != null && api.tiers.containsKey(item) ? HELMETS.indexOf(BuiltInRegistries.ITEM.getKey(item).getPath()) : -1;
    }

    static @Nullable JustDireHelmetEnergy energyBinding() {
        var api = binding;
        return api == null ? null : api.energy;
    }

    /** Only the requested ability is projected. The view never owns live stack state. */
    static ItemStack passiveView(ItemStack root, String name) {
        var api = binding;
        var data = api == null ? null : MixedHelmetStructure.validData(root).orElse(null);
        if (data == null || !root.getOrDefault(api.upgrades.get(name), false)) {
            return ItemStack.EMPTY;
        }

        Item donor = null;
        int bestTier = -1;
        for (var source : List.of(data.left().source(), data.right().source())) {
            int rank = tier(source.getItem());
            if (rank > bestTier && supports(api, source, name)) {
                donor = source.getItem();
                bestTier = rank;
            }
        }
        if (donor == null) {
            return ItemStack.EMPTY;
        }

        var view = new ItemStack(donor);
        if (api.energy.capacities().containsKey(donor)) {
            var energy = JustDireHelmetEnergy.access(root);
            if (energy == null) {
                return ItemStack.EMPTY;
            }
            view.set(api.energy.charge(), energy.getAmountAsInt());
        }
        preserve(root, view, registeredComponent("tool_enabled"));
        copyAbilityControls(root, view, name);
        preserve(root, view, DataComponents.MAX_DAMAGE);
        preserve(root, view, DataComponents.DAMAGE);
        preserve(root, view, DataComponents.ENCHANTMENTS);
        return view;
    }

    static void copyAbilityControls(ItemStack root, ItemStack view, String name) {
        view.set(binding.upgrades.get(name), true);
        preserve(root, view, registeredComponent(name + "_toggle"));
    }

    public static boolean isNativeHelmet(ItemStack source) {
        var key = BuiltInRegistries.ITEM.getKey(source.getItem());
        return key.getNamespace().equals(NAMESPACE) && HELMETS.contains(key.getPath());
    }

    public static @Nullable Item nativeHelmet(ItemStack root) {
        var data = binding == null ? null : MixedHelmetStructure.validData(root).orElse(null);
        if (data == null) {
            return null;
        }
        var left = data.left().source().getItem();
        var right = data.right().source().getItem();
        int leftTier = tier(left);
        int rightTier = tier(right);
        if (leftTier < 0 && rightTier < 0) {
            return null;
        }
        return leftTier >= rightTier ? left : right;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NAMESPACE, path);
    }

    private static DataComponentType<?> registeredComponent(String name) {
        return BuiltInRegistries.DATA_COMPONENT_TYPE.get(id(name)).orElseThrow().value();
    }

    @SuppressWarnings("unchecked")
    static <T> DataComponentType<T> component(String name, JsonPrimitive sample, Class<T> expected) {
        var type = registeredComponent(name);
        if (type.codec() == null || !expected.isInstance(type.codec().parse(JsonOps.INSTANCE, sample).getOrThrow())) {
            throw new IllegalStateException("Unexpected Just Dire Things component type: " + name);
        }
        return (DataComponentType<T>) type;
    }

    private static <T> void preserve(ItemStack previous, ItemStack output, DataComponentType<T> type) {
        T value = previous.get(type);
        if (value == null) {
            output.remove(type);
        } else {
            output.set(type, value);
        }
    }

    private record Binding(Map<Item, Set<String>> tiers, Map<String, DataComponentType<Boolean>> upgrades,
                           List<DataComponentType<?>> controls, List<DataComponentType<?>> runningState,
                           Class<?> abilityRecipe, JustDireHelmetEnergy energy) {
    }
}
