package games.alejandrocoria.helmetsrecovery;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.equipment.ArmorType;

public final class RecoverySourceFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, FixtureItems.id("wallet"), FixtureItems.WALLET);
        register("helmet", ArmorType.HELMET);
        register("leggings", ArmorType.LEGGINGS);
        register("boots", ArmorType.BOOTS);
    }

    private static void register(String name, ArmorType type) {
        Registry.register(BuiltInRegistries.ITEM, FixtureItems.id(name), FixtureItems.create(name, type));
    }
}
