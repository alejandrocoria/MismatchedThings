package games.alejandrocoria.mismatchedhelmets;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(HelmetsContent.MOD_ID)
public final class MismatchedHelmetsNeoForge {
    public MismatchedHelmetsNeoForge(IEventBus bus) {
        var components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, HelmetsContent.MOD_ID);
        components.register(HelmetsContent.MIXED_HELMET_DATA_ID.getPath(), HelmetsContent::createDataType);
        components.register(bus);

        var items = DeferredRegister.createItems(HelmetsContent.MOD_ID);
        items.register(HelmetsContent.MIXED_HELMET_ID.getPath(), HelmetsContent::createItem);
        items.register(bus);
    }
}
