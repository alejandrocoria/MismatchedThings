package games.alejandrocoria.helmetsrecovery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;

public final class FixtureItems {
    public static final String MOD_ID = "helmets_recovery_fixture";
    public static final DataComponentType<Long> WALLET = DataComponentType.<Long>builder()
            .persistent(Codec.LONG.flatXmap(value -> "partial".equals(System.getProperty("helmets.test.recoveryStage"))
                    ? DataResult.error(() -> "Controlled partial fixture read", value) : DataResult.success(value),
                    DataResult::success))
            .networkSynchronized(ByteBufCodecs.VAR_LONG)
            .build();

    private FixtureItems() {
    }

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    static Item create(String path, ArmorType armor) {
        return new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(path)))
                .humanoidArmor(ArmorMaterials.IRON, armor));
    }
}
