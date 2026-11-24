package games.alejandrocoria.helmetprobe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;

/** A fixture component, not the future product's schema. Its reader deliberately never queries tags. */
public record ProbeData(ItemStack left, ItemStack right) {
    public static final Identifier ROOT_ID = Identifier.parse("helmet_probe:mixed_helmet");
    public static final Identifier UNTAGGED_ID = Identifier.parse("helmet_probe:untagged");
    public static final Identifier DATA_ID = Identifier.parse("helmet_probe:sources");
    private static final Codec<ItemStack> SOURCE = ItemStack.CODEC.validate(stack -> structural(stack)
            ? DataResult.success(stack) : DataResult.error(() -> "Invalid structural helmet source"));
    public static final Codec<ProbeData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SOURCE.fieldOf("left").forGetter(ProbeData::left),
            SOURCE.fieldOf("right").forGetter(ProbeData::right)).apply(instance, ProbeData::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ProbeData> STREAM = StreamCodec.composite(
            ItemStack.STREAM_CODEC, ProbeData::left, ItemStack.STREAM_CODEC, ProbeData::right, ProbeData::new);
    public static final DataComponentType<ProbeData> TYPE = DataComponentType.<ProbeData>builder()
            .persistent(CODEC).networkSynchronized(STREAM).build();

    public ProbeData {
        if (!structural(left) || !structural(right)) {
            throw new IllegalArgumentException("Invalid structural helmet source");
        }
        left = left.copy();
        right = right.copy();
    }

    @Override public ItemStack left() { return left.copy(); }
    @Override public ItemStack right() { return right.copy(); }

    @Override
    public boolean equals(Object object) {
        return this == object || object instanceof ProbeData other
                && ItemStack.matches(left, other.left) && ItemStack.matches(right, other.right);
    }

    @Override
    public int hashCode() {
        return 31 * ItemStack.hashItemAndComponents(left) + ItemStack.hashItemAndComponents(right);
    }

    public static boolean structural(ItemStack stack) {
        var equipment = stack.get(DataComponents.EQUIPPABLE);
        return !stack.isEmpty() && stack.getCount() == 1 && ItemStack.validateStrict(stack).isSuccess()
                && equipment != null && equipment.slot() == EquipmentSlot.HEAD
                && !ROOT_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem())) && !stack.has(TYPE);
    }

    public static boolean accepts(ItemStack stack) {
        return structural(stack) && stack.is(ItemTags.HEAD_ARMOR);
    }

    public static Item fixtureItem(Identifier id) {
        return new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))
                .humanoidArmor(ArmorMaterials.IRON, ArmorType.HELMET));
    }

    public static ItemStack root(ItemStack left, ItemStack right) {
        var result = new ItemStack(BuiltInRegistries.ITEM.getValue(ROOT_ID));
        result.set(TYPE, new ProbeData(left, right));
        return result;
    }

    public static boolean turtle(ItemStack root) {
        var data = root.get(TYPE);
        return data != null && (data.left().is(Items.TURTLE_HELMET) || data.right().is(Items.TURTLE_HELMET));
    }
}
