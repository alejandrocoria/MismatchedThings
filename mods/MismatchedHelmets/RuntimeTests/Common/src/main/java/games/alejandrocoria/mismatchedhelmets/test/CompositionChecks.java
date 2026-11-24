package games.alejandrocoria.mismatchedhelmets.test;

import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRules;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantments;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class CompositionChecks {
    static final Identifier CHARGE_ID = Identifier.parse("helmets_structure_test:charge");
    static final Identifier EFFECTIVE_ID = Identifier.parse("helmets_structure_test:effective_luck");
    static final DataComponentType<Long> CHARGE = DataComponentType.<Long>builder()
            .persistent(Codec.LONG)
            .networkSynchronized(ByteBufCodecs.VAR_LONG)
            .build();
    private static final Identifier ARMOR_ID = Identifier.withDefaultNamespace("armor.helmet");

    private CompositionChecks() {
    }

    static void verify(MinecraftServer server, double expectedEffectiveLuck) throws IOException {
        var first = new ItemStack(Items.IRON_HELMET);
        first.setDamageValue(7);
        first.set(DataComponents.REPAIR_COST, 3);
        first.set(CHARGE, 7L);
        first.set(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        first.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Source lore"))));

        var second = new ItemStack(Items.DIAMOND_HELMET);
        second.setDamageValue(12);
        second.set(DataComponents.REPAIR_COST, 8);
        second.set(CHARGE, 4L);

        var enchantments = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var protection = enchantments.getOrThrow(Enchantments.PROTECTION);
        var respiration = enchantments.getOrThrow(Enchantments.RESPIRATION);
        first.enchant(protection, 2);
        second.enchant(protection, 2);
        second.enchant(respiration, 1);
        var originalFirst = first.copy();
        var originalSecond = second.copy();

        var pair = MixedHelmetFactory.createPair(first, second);
        var primary = MixedHelmetStructure.validData(pair.primary()).orElseThrow();
        var inverse = MixedHelmetStructure.validData(pair.inverse()).orElseThrow();
        require(ItemStack.matches(primary.left().source(), originalFirst)
                        && ItemStack.matches(primary.right().source(), originalSecond)
                        && inverse.left().equals(primary.right()) && inverse.right().equals(primary.left()),
                "Composition did not preserve source patches and opposite orientations");
        require(Objects.equals(pair.primary().get(CHARGE), 7L) && Objects.equals(pair.inverse().get(CHARGE), 4L)
                        && pair.primary().has(DataComponents.CUSTOM_DATA) && !pair.inverse().has(DataComponents.CUSTOM_DATA),
                "Unknown components did not stay with their owners");

        var ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
        for (var root : List.of(pair.primary(), pair.inverse())) {
            int maximum = (first.getMaxDamage() + second.getMaxDamage()) / 2;
            int remaining = (first.getMaxDamage() - 7 + second.getMaxDamage() - 12) / 2;
            require(root.getMaxDamage() == maximum && root.getMaxDamage() - root.getDamageValue() == remaining,
                    "Default durability did not conserve the remaining resource");
            require(root.getOrDefault(DataComponents.REPAIR_COST, 0) == 8 && !root.has(DataComponents.LORE),
                    "Prior-work cost or an explicit projection removal was lost");
            var materials = root.get(DataComponents.REPAIRABLE).items();
            require(materials.contains(Items.IRON_INGOT.builtInRegistryHolder())
                            && materials.contains(Items.DIAMOND.builtInRegistryHolder()),
                    "The root did not accept both sets of repair materials");
            require(root.getEnchantments().getLevel(protection) == 3 && root.getEnchantments().getLevel(respiration) == 1,
                    "The root did not merge source enchantments");
            require(amount(root, Attributes.ARMOR, ARMOR_ID) == 2.5
                            && amount(root, Attributes.LUCK, EFFECTIVE_ID) == expectedEffectiveLuck
                            && !root.has(DataComponents.CUSTOM_NAME),
                    "Native attribute IDs or effective attributes changed");
            var saved = ItemStack.CODEC.encodeStart(ops, root).getOrThrow();
            require(ItemStack.matches(root, ItemStack.CODEC.parse(ops, saved).getOrThrow()),
                    "The composed root did not survive a persistent round trip");
        }

        pair.primary().setDamageValue(1);
        pair.primary().remove(CHARGE);
        require(pair.inverse().getDamageValue() != 1 && Objects.equals(pair.inverse().get(CHARGE), 4L)
                        && primary.left().source().getDamageValue() == 7
                        && ItemStack.matches(first, originalFirst) && ItemStack.matches(second, originalSecond),
                "Live output state or an effective attribute query changed the other output or the sources");

        changedRules(first, second);
        sameItem();
        rejectInvalidSources(first);
    }

    private static void changedRules(ItemStack first, ItemStack second) throws IOException {
        var directory = Files.createTempDirectory(Path.of("."), "composition-config-");
        require(CompositionRules.load(directory).equals(CompositionRules.defaults()),
                "Generated TOML defaults differ from factory defaults");
        Files.writeString(directory.resolve(CompositionRules.ATTRIBUTES_FILE), """
                [attributes]
                fallback = "separate"
                [attributes."minecraft:armor"]
                policy = "maximum"
                """);
        Files.writeString(directory.resolve(CompositionRules.COMPONENTS_FILE), """
                [durability]
                policy = "separate"
                [repair_cost]
                policy = "owner"
                [components."helmets_structure_test:charge"]
                policy = "average"
                number = "long"
                [components."minecraft:custom_data"]
                policy = "omit"
                [components."mismatchedhelmets:mixed_helmet_data"]
                policy = "omit"
                [components."absent:example"]
                policy = "share"
                """);

        var rules = CompositionRules.load(directory);
        require(!rules.components().declarations().containsKey(HelmetsContent.MIXED_HELMET_DATA_ID)
                        && rules.components().declarations().containsKey(Identifier.parse("absent:example"))
                        && !rules.components().components().rules().containsKey(Identifier.parse("absent:example")),
                "TOML treated protected and unavailable component rules the same");

        var priorRules = CompositionRuleState.server();
        try {
            CompositionRuleState.installServer(rules);
            var pair = MixedHelmetFactory.createPair(first, second);
            require(pair.primary().getMaxDamage() == first.getMaxDamage() && pair.inverse().getMaxDamage() == second.getMaxDamage()
                            && pair.primary().getDamageValue() == 7 && pair.inverse().getDamageValue() == 12
                            && pair.primary().getOrDefault(DataComponents.REPAIR_COST, 0) == 3
                            && pair.inverse().getOrDefault(DataComponents.REPAIR_COST, 0) == 8,
                    "Explicit durability and prior-work rules did not override defaults");
            for (var root : List.of(pair.primary(), pair.inverse())) {
                require(amount(root, Attributes.ARMOR, ARMOR_ID) == 3 && Objects.equals(root.get(CHARGE), 5L)
                                && !root.has(DataComponents.CUSTOM_DATA) && MixedHelmetStructure.canEquip(root),
                        "Explicit attribute and component rules did not reach the composed root");
            }
            var preview = MixedHelmetFactory.createPair(first, second, priorRules);
            require(amount(preview.primary(), Attributes.ARMOR, ARMOR_ID) == 2.5 && Objects.equals(preview.primary().get(CHARGE), 7L),
                    "An explicit snapshot did not override the default server lookup");
        } finally {
            CompositionRuleState.installServer(priorRules);
        }
    }

    private static void sameItem() {
        var first = new ItemStack(Items.IRON_HELMET);
        var second = new ItemStack(Items.IRON_HELMET);
        first.set(DataComponents.CUSTOM_NAME, Component.literal("First"));
        first.remove(DataComponents.REPAIRABLE);
        second.set(DataComponents.CUSTOM_NAME, Component.literal("Second"));

        var modifierId = Identifier.parse("helmets_structure_test:shared_modifier");
        first.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(modifierId, 8, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.HEAD).build());
        second.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(modifierId, 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        EquipmentSlotGroup.HEAD).build());

        var pair = MixedHelmetFactory.createPair(first, second);
        var data = MixedHelmetStructure.validData(pair.primary()).orElseThrow();
        require(!data.left().source().has(DataComponents.REPAIRABLE) && data.right().source().has(DataComponents.REPAIRABLE),
                "Same-item sources lost an explicit component removal");
        require(Objects.equals(pair.primary().get(DataComponents.CUSTOM_NAME), first.get(DataComponents.CUSTOM_NAME))
                        && Objects.equals(pair.inverse().get(DataComponents.CUSTOM_NAME), second.get(DataComponents.CUSTOM_NAME)),
                "Same-item sources lost the owner-specific custom name");
        require(pair.primary().get(DataComponents.ATTRIBUTE_MODIFIERS).equals(first.get(DataComponents.ATTRIBUTE_MODIFIERS))
                        && pair.inverse().get(DataComponents.ATTRIBUTE_MODIFIERS).equals(second.get(DataComponents.ATTRIBUTE_MODIFIERS)),
                "Modifiers with the same ID and different operations were combined");
    }

    private static void rejectInvalidSources(ItemStack first) {
        for (var invalid : List.of(ItemStack.EMPTY, new ItemStack(Items.CARVED_PUMPKIN), first.copyWithCount(2))) {
            try {
                MixedHelmetFactory.createPair(first, invalid);
                throw new AssertionError("Factory accepted an ineligible source: " + invalid);
            } catch (IllegalArgumentException expected) {
                // Factory admission runs independently of the future workbench recipe.
            }
        }
    }

    private static double amount(ItemStack stack, Holder<Attribute> attribute, Identifier id) {
        return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
                .modifiers().stream().filter(entry -> entry.attribute().equals(attribute))
                .map(ItemAttributeModifiers.Entry::modifier)
                .filter(modifier -> modifier.id().equals(id)).mapToDouble(AttributeModifier::amount).sum();
    }
}
