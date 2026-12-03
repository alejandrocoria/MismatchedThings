package games.alejandrocoria.helmetstupefyspike;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Mod("helmets_stupefy_spike")
public final class StupefySpike {
    private boolean ran;

    public StupefySpike() {
        NeoForge.EVENT_BUS.addListener(this::serverTick);
        if (FMLEnvironment.getDist().isClient()) {
            HudChecks.register();
        }
    }

    private void serverTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (ran || !server.isDedicatedServer() || server.getTickCount() < 10) {
            return;
        }
        ran = true;
        try {
            verifyGraph();
            write(ServerChecks.verify(server));
        } finally {
            server.halt(false);
        }
    }

    static boolean siblings() {
        return Boolean.getBoolean("helmets.stupefy.spike.siblings");
    }

    static void verifyGraph() {
        var mods = ModList.get();
        require(mods.isLoaded("mismatchedhelmets") && mods.isLoaded("justdirethings")
                        && mods.isLoaded("mismatchedboots") == siblings() && mods.isLoaded("mismatchedleggings") == siblings(),
                "Unexpected packaged mod graph");
    }

    static ItemStack nativeStack(String path, Ability ability) {
        var item = BuiltInRegistries.ITEM.get(Identifier.fromNamespaceAndPath("justdirethings", path)).orElseThrow();
        var stack = new ItemStack(item);
        stack.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(ability), true);
        return stack;
    }

    static void write(String report) {
        try {
            Files.writeString(Path.of("spike.ok"), report);
        } catch (IOException failure) {
            throw new IllegalStateException("Could not write the Stupefy spike report", failure);
        }
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
