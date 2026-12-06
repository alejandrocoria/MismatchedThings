package games.alejandrocoria.mismatchedhelmets.composition;

import games.alejandrocoria.mismatchedhelmets.compatibility.forbiddenarcanus.ForbiddenModifierAdapter;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetComposition;
import games.alejandrocoria.mismatchedhelmets.component.ComponentProjection;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRules;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.data.HelmetHalf;
import games.alejandrocoria.mismatchedhelmets.data.MixedHelmetData;
import games.alejandrocoria.mismatchedthings.api.compatibility.forbiddenarcanus.ForbiddenModifierService;
import games.alejandrocoria.mismatchedthings.api.compatibility.forbiddenarcanus.ForbiddenModifiers;
import games.alejandrocoria.mismatchedthings.api.compatibility.neovitae.NeoVitaeInfusionService;
import games.alejandrocoria.mismatchedthings.api.compatibility.undergarden.RogdoriumInfusionService;
import games.alejandrocoria.mismatchedthings.api.composition.AttributeMerger;
import games.alejandrocoria.mismatchedthings.api.composition.DurabilityMerger;
import games.alejandrocoria.mismatchedthings.api.composition.EnchantmentMerger;
import games.alejandrocoria.mismatchedthings.api.composition.RepairCostMerger;
import games.alejandrocoria.mismatchedthings.api.composition.RepairableComposer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.Repairable;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.Set;

public final class MixedHelmetFactory {
    private static final CompositionAttributes ATTRIBUTES =
            ServiceLoader.load(CompositionAttributes.class, CompositionAttributes.class.getClassLoader()).findFirst()
                    .orElseThrow(() -> new IllegalStateException("No Helmets composition attribute adapter"));

    private MixedHelmetFactory() {
    }

    public static MixedHelmetPair createPair(ItemStack first, ItemStack second) {
        return createPair(first, second, CompositionRuleState.server());
    }

    public static MixedHelmetPair createPair(ItemStack first, ItemStack second, CompositionRules rules) {
        return createPair(first, second, rules, null);
    }

    public static MixedHelmetPair createPair(ItemStack first, ItemStack second, CompositionRules rules,
                                             HolderLookup.@Nullable Provider registries) {
        if (!HelmetHalf.isEligibleSource(first) || !HelmetHalf.isEligibleSource(second)) {
            throw new IllegalArgumentException("New mixed helmets require two eligible helmet sources");
        }

        var firstHalf = new HelmetHalf(first);
        var secondHalf = new HelmetHalf(second);
        var firstSource = firstHalf.source();
        var secondSource = secondHalf.source();
        var components = ComponentProjection.project(firstSource, secondSource, rules.components().components());
        var durability = DurabilityMerger.merge(firstSource, secondSource, rules.components().durability());
        var repairCost = RepairCostMerger.merge(firstSource, secondSource, rules.components().repairCost());
        var attributes = AttributeMerger.merge(
                queryAttributes(firstSource), queryAttributes(secondSource), rules.attributes()::policyFor);
        var enchantments = EnchantmentMerger.merge(firstSource, secondSource);
        var repairable = RepairableComposer.compose(firstSource, secondSource);
        var modifiers = ForbiddenModifierService.INSTANCE.inherit(firstSource, secondSource);

        var primary = createOrientation(new MixedHelmetData(firstHalf, secondHalf), firstSource, components.primary(),
                components.managedTypes(), durability.primary(), repairCost.primary(), attributes.primary(), enchantments, repairable,
                modifiers, registries);
        var inverse = createOrientation(new MixedHelmetData(secondHalf, firstHalf), secondSource, components.inverse(),
                components.managedTypes(), durability.inverse(), repairCost.inverse(), attributes.inverse(), enchantments, repairable,
                modifiers, registries);
        return new MixedHelmetPair(primary, inverse);
    }

    static ItemAttributeModifiers queryAttributes(ItemStack source) {
        return ATTRIBUTES.query(source);
    }

    private static ItemStack createOrientation(
            MixedHelmetData data, ItemStack owner, DataComponentMap projection, Set<DataComponentType<?>> managed,
            DurabilityMerger.Result durability, int repairCost, ItemAttributeModifiers attributes,
            ItemEnchantments enchantments, Optional<Repairable> repairable, ForbiddenModifiers modifiers,
            HolderLookup.@Nullable Provider registries) {
        var output = new ItemStack(BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID));
        List.copyOf(output.getComponents().keySet()).forEach(output::remove);
        output.applyComponents(owner.getComponents());

        // An absent managed value removes the copied owner component.
        managed.forEach(output::remove);
        output.applyComponents(projection);

        output.remove(DataComponents.MAX_DAMAGE);
        output.remove(DataComponents.DAMAGE);
        if (durability.damageable()) {
            output.set(DataComponents.MAX_DAMAGE, durability.maximum());
            output.set(DataComponents.DAMAGE, durability.damage());
        }

        output.remove(DataComponents.REPAIR_COST);
        if (repairCost != 0) {
            output.set(DataComponents.REPAIR_COST, repairCost);
        }

        output.remove(DataComponents.REPAIRABLE);
        repairable.ifPresent(value -> output.set(DataComponents.REPAIRABLE, value));
        output.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes);
        output.set(DataComponents.ENCHANTMENTS, enchantments);
        output.remove(HelmetsContent.forbiddenModifiersType());
        if (!modifiers.isEmpty()) {
            output.set(HelmetsContent.forbiddenModifiersType(), modifiers);
        }

        var finalized = ForbiddenModifierAdapter.finish(output, registries);
        MixedHelmetStructure.apply(finalized, data);
        NeoVitaeInfusionService.INSTANCE.initializeCreation(finalized, data.left().source(), data.right().source());
        RogdoriumInfusionService.INSTANCE.initializeCreation(finalized, data.left().source(), data.right().source());
        JustDireHelmetComposition.INSTANCE.prepare(null, finalized, data);
        return finalized;
    }
}
