package games.alejandrocoria.mismatchedhelmets.content;

import games.alejandrocoria.mismatchedhelmets.data.MixedHelmetData;
import games.alejandrocoria.mismatchedhelmets.data.SuspendedHelmetData;
import games.alejandrocoria.mismatchedthings.api.compatibility.forbiddenarcanus.ForbiddenModifiers;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.function.Function;

public final class HelmetsContent {
    public static final String MOD_ID = "mismatchedhelmets";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);
    public static final Identifier MIXED_HELMET_ID = Identifier.fromNamespaceAndPath(MOD_ID, "mixed_helmet");
    public static final Identifier MIXED_HELMET_DATA_ID = Identifier.fromNamespaceAndPath(MOD_ID, "mixed_helmet_data");
    public static final Identifier SUSPENDED_HELMET_ID = Identifier.fromNamespaceAndPath(MOD_ID, "suspended_helmet");
    public static final Identifier FORBIDDEN_MODIFIERS_ID = Identifier.fromNamespaceAndPath(MOD_ID, "forbidden_modifiers");

    private HelmetsContent() {
    }

    public static DataComponentType<MixedHelmetData> createDataType() {
        return DataComponentType.<MixedHelmetData>builder()
                .persistent(MixedHelmetData.CODEC)
                .networkSynchronized(MixedHelmetData.STREAM_CODEC)
                .cacheEncoding()
                .build();
    }

    public static DataComponentType<SuspendedHelmetData> createSuspendedDataType() {
        return DataComponentType.<SuspendedHelmetData>builder()
                .persistent(SuspendedHelmetData.CODEC)
                .networkSynchronized(SuspendedHelmetData.STREAM_CODEC)
                .cacheEncoding()
                .build();
    }

    public static DataComponentType<ForbiddenModifiers> createForbiddenModifiersType() {
        return DataComponentType.<ForbiddenModifiers>builder()
                .persistent(ForbiddenModifiers.CODEC)
                .networkSynchronized(ForbiddenModifiers.STREAM_CODEC)
                .cacheEncoding()
                .build();
    }

    @SuppressWarnings("unchecked")
    public static DataComponentType<ForbiddenModifiers> forbiddenModifiersType() {
        return (DataComponentType<ForbiddenModifiers>) BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(FORBIDDEN_MODIFIERS_ID);
    }

    public static Optional<SuspendedHelmetData> suspendedHelmetData(ItemStack stack) {
        if (!MixedHelmetStructure.isMixedItem(stack)) {
            return Optional.empty();
        }
        return stack.getComponents().stream().map(component -> component.value())
                .filter(SuspendedHelmetData.class::isInstance).map(SuspendedHelmetData.class::cast).findFirst();
    }

    @SuppressWarnings("unchecked")
    public static DataComponentType<MixedHelmetData> mixedHelmetDataType() {
        return (DataComponentType<MixedHelmetData>) BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(MIXED_HELMET_DATA_ID);
    }

    public static Item createItem() {
        return createItem(MixedHelmetItem::new);
    }

    public static Item createItem(Function<Item.Properties, ? extends MixedHelmetItem> factory) {
        // Only a root with valid source data gets an equipment component.
        return factory.apply(new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, MIXED_HELMET_ID))
                .stacksTo(1));
    }
}
