package games.alejandrocoria.helmetsrecovery;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(FixtureItems.MOD_ID)
public final class RecoverySourceNeoForge {
    public RecoverySourceNeoForge(IEventBus bus) {
        var components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, FixtureItems.MOD_ID);
        components.register("wallet", () -> FixtureItems.WALLET);
        components.register(bus);

        var items = DeferredRegister.createItems(FixtureItems.MOD_ID);
        items.register("helmet", () -> FixtureItems.create("helmet", ArmorType.HELMET));
        items.register("leggings", () -> FixtureItems.create("leggings", ArmorType.LEGGINGS));
        items.register("boots", () -> FixtureItems.create("boots", ArmorType.BOOTS));
        items.register(bus);
    }
}
