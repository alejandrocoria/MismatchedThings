package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.attribute.AttributeRuleSet;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRules;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import games.alejandrocoria.mismatchedthings.api.composition.AttributePolicy;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class BetterEndChecks {
    private static final Identifier BLINDNESS_RESISTANCE = Identifier.parse("betterend:generic.blindness_resistance");
    private static final TagKey<Item> CRYSTALITE_SET =
            TagKey.create(Registries.ITEM, Identifier.parse("betterend:armor_set/crystalite"));

    private BetterEndChecks() {
    }

    static void verify(MinecraftServer server) throws ReflectiveOperationException {
        var player = RepairFixtures.player(server);
        var nativeHelmet = item("crystalite_helmet");
        var iron = new ItemStack(Items.IRON_HELMET);
        var roots = previews(player, nativeHelmet, iron);
        var doubleCrystalite = previews(player, nativeHelmet, nativeHelmet).getFirst();
        var ordinary = previews(player, iron, new ItemStack(Items.GOLDEN_HELMET)).getFirst();

        var equipmentUpdate = LivingEntity.class.getDeclaredMethod("detectEquipmentUpdates");
        equipmentUpdate.setAccessible(true);
        for (var helmet : List.of(nativeHelmet, roots.getFirst(), roots.getLast(), doubleCrystalite)) {
            blindness(player, equipmentUpdate, helmet, 1);
        }
        blindness(player, equipmentUpdate, ordinary, 0);

        var defaults = CompositionRules.defaults();
        var rules = new LinkedHashMap<>(defaults.attributes().rules());
        rules.put(BLINDNESS_RESISTANCE, AttributePolicy.SEPARATE);
        var custom = new CompositionRules(new AttributeRuleSet(defaults.attributes().fallback(), rules), defaults.components());
        var separate = MixedHelmetFactory.createPair(nativeHelmet, iron, custom);
        blindness(player, equipmentUpdate, separate.primary(), 1);
        blindness(player, equipmentUpdate, separate.inverse(), 0);

        verifySet(server, player, nativeHelmet, roots);
        verifyLiveTag(nativeHelmet, roots, doubleCrystalite, ordinary);
    }

    private static List<ItemStack> previews(ServerPlayer player, ItemStack first, ItemStack second) {
        var menu = new WorkbenchMenu(1, player.getInventory());
        menu.getSlot(0).set(first.copy());
        menu.getSlot(1).set(second.copy());
        var primary = menu.getSlot(2).getItem().copy();
        var inverse = menu.getSlot(3).getItem().copy();
        var primaryData = MixedHelmetStructure.validData(primary).orElseThrow();
        var inverseData = MixedHelmetStructure.validData(inverse).orElseThrow();
        require(primaryData.left().source().is(first.getItem()) && inverseData.right().source().is(first.getItem()),
                "The workbench did not retain the Better End source in both orientations");
        return List.of(primary, inverse);
    }

    private static void blindness(ServerPlayer player, Method update, ItemStack helmet, double expected)
            throws ReflectiveOperationException {
        var attribute = BuiltInRegistries.ATTRIBUTE.get(BLINDNESS_RESISTANCE).orElseThrow();
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        update.invoke(player);
        require(player.getAttributeValue(attribute) == expected
                        && player.canBeAffected(new MobEffectInstance(MobEffects.BLINDNESS, 100)) == (expected == 0),
                "Wrong equipped blindness resistance or native effect admission for " + helmet);
    }

    private static void verifySet(MinecraftServer server, ServerPlayer player, ItemStack nativeHelmet, List<ItemStack> roots)
            throws ReflectiveOperationException {
        var tickEffects = LivingEntity.class.getDeclaredMethod("tickEffects");
        tickEffects.setAccessible(true);
        player.setItemSlot(EquipmentSlot.CHEST, item("crystalite_chestplate"));
        player.setItemSlot(EquipmentSlot.LEGS, item("crystalite_leggings"));
        player.setItemSlot(EquipmentSlot.FEET, item("crystalite_boots"));
        for (var helmet : List.of(nativeHelmet, roots.getFirst(), roots.getLast())) {
            player.setItemSlot(EquipmentSlot.HEAD, helmet);
            regeneration(player, tickEffects, true);
        }

        var leggings = sibling(server, item("crystalite_leggings"), Items.IRON_LEGGINGS);
        var boots = sibling(server, item("crystalite_boots"), Items.IRON_BOOTS);
        player.setItemSlot(EquipmentSlot.LEGS, leggings);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        player.setItemSlot(EquipmentSlot.CHEST, item("elytra_crystalite"));
        for (var helmet : roots) {
            player.setItemSlot(EquipmentSlot.HEAD, helmet);
            regeneration(player, tickEffects, true);
        }
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        regeneration(player, tickEffects, false);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.MAINHAND, roots.getFirst());
        regeneration(player, tickEffects, false);
    }

    private static ItemStack sibling(MinecraftServer server, ItemStack crystalite, Item vanilla) {
        var level = server.overworld();
        var input = new WorkbenchInput(crystalite, new ItemStack(vanilla));
        var recipe = level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input, level).orElseThrow();
        var pair = recipe.value().assemblePair(input, level.registryAccess());
        require(pair.isComplete(), "The sibling workbench recipe did not produce a pair");
        return pair.inverse();
    }

    private static void regeneration(ServerPlayer player, Method tickEffects, boolean expected)
            throws ReflectiveOperationException {
        player.removeEffect(MobEffects.REGENERATION);
        player.tickCount = 64;
        tickEffects.invoke(player);
        require(player.hasEffect(MobEffects.REGENERATION) == expected, "Wrong Crystalite full-set effect");
    }

    private static void verifyLiveTag(ItemStack nativeHelmet, List<ItemStack> roots, ItemStack doubleCrystalite, ItemStack ordinary)
            throws ReflectiveOperationException {
        var malformed = roots.getFirst().copy();
        malformed.remove(DataComponents.EQUIPPABLE);
        require(!malformed.is(CRYSTALITE_SET) && !new ItemStack(malformed.getItem()).is(CRYSTALITE_SET)
                        && !ordinary.is(CRYSTALITE_SET),
                "A malformed, bare or unrelated helmet counted as Crystalite");

        var qualifying = List.of(roots.getFirst(), roots.getLast(), doubleCrystalite);
        var holder = nativeHelmet.getItem().builtInRegistryHolder();
        var original = holder.tags().toList();
        var bindTags = Holder.Reference.class.getDeclaredMethod("bindTags", Collection.class);
        bindTags.setAccessible(true);
        try {
            require(qualifying.stream().allMatch(root -> root.is(CRYSTALITE_SET)), "A valid mixed result lost the set tag");
            bindTags.invoke(holder, original.stream().filter(tag -> !tag.equals(CRYSTALITE_SET)).toList());
            require(qualifying.stream().noneMatch(root -> root.is(CRYSTALITE_SET)), "The projected tag was cached on the root");
        } finally {
            bindTags.invoke(holder, original);
        }
        require(qualifying.stream().allMatch(root -> root.is(CRYSTALITE_SET)), "The restored source tag did not take effect");
    }

    static ItemStack item(String path) {
        var id = Identifier.fromNamespaceAndPath("betterend", path);
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(id).orElseThrow());
    }
}
