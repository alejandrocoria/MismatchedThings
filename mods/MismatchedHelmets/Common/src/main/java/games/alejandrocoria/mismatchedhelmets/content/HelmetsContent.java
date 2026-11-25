package games.alejandrocoria.mismatchedhelmets.content;

import games.alejandrocoria.mismatchedhelmets.data.MixedHelmetData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Function;

public final class HelmetsContent {
    public static final String MOD_ID = "mismatchedhelmets";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);
    public static final Identifier MIXED_HELMET_ID = Identifier.fromNamespaceAndPath(MOD_ID, "mixed_helmet");
    public static final Identifier MIXED_HELMET_DATA_ID = Identifier.fromNamespaceAndPath(MOD_ID, "mixed_helmet_data");

    private HelmetsContent() {
    }

    public static DataComponentType<MixedHelmetData> createDataType() {
        return DataComponentType.<MixedHelmetData>builder()
                .persistent(MixedHelmetData.CODEC)
                .networkSynchronized(MixedHelmetData.STREAM_CODEC)
                .cacheEncoding()
                .build();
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
