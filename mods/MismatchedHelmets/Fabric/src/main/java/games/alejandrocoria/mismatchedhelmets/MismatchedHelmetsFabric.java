package games.alejandrocoria.mismatchedhelmets;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class MismatchedHelmetsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, HelmetsContent.MIXED_HELMET_DATA_ID, HelmetsContent.createDataType());
        Registry.register(BuiltInRegistries.ITEM, HelmetsContent.MIXED_HELMET_ID, HelmetsContent.createItem());
    }
}
