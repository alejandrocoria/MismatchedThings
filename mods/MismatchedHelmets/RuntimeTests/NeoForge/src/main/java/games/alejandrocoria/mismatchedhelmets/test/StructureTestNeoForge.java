package games.alejandrocoria.mismatchedhelmets.test;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod("helmets_structure_test")
public final class StructureTestNeoForge {
    public StructureTestNeoForge() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> StructureChecks.tick(event.getServer()));
    }
}
