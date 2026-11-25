package games.alejandrocoria.mismatchedhelmets.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

/** A source snapshot whose item and component patch are kept separate from live equipment. */
public record HelmetHalf(ItemStack source) {
    public static final Codec<HelmetHalf> CODEC = ItemStack.CODEC.flatXmap(HelmetHalf::decode, HelmetHalf::encode);
    public static final StreamCodec<RegistryFriendlyByteBuf, HelmetHalf> STREAM_CODEC =
            ItemStack.STREAM_CODEC.map(HelmetHalf::new, HelmetHalf::source);

    public HelmetHalf {
        Objects.requireNonNull(source, "source");
        String error = validationError(source);
        if (error != null) {
            throw new IllegalArgumentException(error);
        }
        source = source.copy();
    }

    @Override
    public ItemStack source() {
        return source.copy();
    }

    public static boolean isValidSource(ItemStack source) {
        return source != null && validationError(source) == null;
    }

    /** Admission for new pairs. Saved snapshots stay readable while tags are unavailable or change. */
    public static boolean isEligibleSource(ItemStack source) {
        return isValidSource(source) && source.is(ItemTags.HEAD_ARMOR);
    }

    @Override
    public boolean equals(Object object) {
        return this == object || object instanceof HelmetHalf other && ItemStack.matches(source, other.source);
    }

    @Override
    public int hashCode() {
        return ItemStack.hashItemAndComponents(source);
    }

    private static DataResult<HelmetHalf> decode(ItemStack source) {
        String error = validationError(source);
        return error == null ? DataResult.success(new HelmetHalf(source)) : DataResult.error(() -> error);
    }

    private static DataResult<ItemStack> encode(HelmetHalf half) {
        String error = validationError(half.source);
        return error == null ? DataResult.success(half.source()) : DataResult.error(() -> error);
    }

    private static String validationError(ItemStack source) {
        if (source.isEmpty() || source.getCount() != 1) {
            return "A helmet half must contain exactly one nonempty item";
        }
        if (ItemStack.validateStrict(source).isError()) {
            return "A helmet half contains invalid item components";
        }
        var equipment = source.get(DataComponents.EQUIPPABLE);
        if (equipment == null || equipment.slot() != EquipmentSlot.HEAD) {
            return "A helmet half must be equippable in the head slot";
        }
        if (source.getItem() instanceof MixedHelmetItem) {
            return "Mixed helmets cannot contain another mixed helmet";
        }
        for (var component : source.getComponents()) {
            var id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(component.type());
            if (component.value() instanceof MixedHelmetData || component.value() instanceof SuspendedHelmetData
                    || HelmetsContent.MIXED_HELMET_DATA_ID.equals(id) || HelmetsContent.SUSPENDED_HELMET_ID.equals(id)) {
                return "Mixed helmet source or recovery data cannot be nested";
            }
        }
        return null;
    }
}
