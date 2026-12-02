package games.alejandrocoria.helmetsjdtspike;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;

@Mod("helmets_jdt_spike")
public final class HelmetsJdtSpike {
    private boolean complete;

    public HelmetsJdtSpike(IEventBus bus) {
        bus.addListener(HelmetsJdtSpike::registerEnergy);
        NeoForge.EVENT_BUS.addListener(this::serverTick);
        if (FMLEnvironment.getDist().isClient()) {
            bus.addListener(ClientChecks::setup);
        }
    }

    private static void registerEnergy(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.Energy.ITEM, (stack, access) -> {
            int capacity = Candidate.capacity(stack);
            return capacity > 0 && access.getAmount() == 1
                    ? new ItemAccessEnergyHandler(access, JustDireDataComponents.FORGE_ENERGY.get(), capacity) : null;
        }, BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID));
    }

    private void serverTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (complete || !server.isDedicatedServer() || server.getTickCount() < 20) {
            return;
        }
        complete = true;
        try {
            verifyGraph();
            ServerChecks.verify(server);
            server.saveEverything(true, true, true);
            result("Root state, FE transactions, paid upgrades and native tier transforms passed\n", null);
        } catch (Throwable failure) {
            result(null, failure);
        } finally {
            server.halt(false);
        }
    }

    static boolean withSiblings() {
        return Boolean.getBoolean("helmets.jdt.spike.siblings");
    }

    static void verifyGraph() {
        var mods = ModList.get();
        require(mods.isLoaded("justdirethings") && mods.isLoaded("mismatchedhelmets")
                && mods.isLoaded("mismatchedboots") == withSiblings()
                && mods.isLoaded("mismatchedleggings") == withSiblings()
                && mods.getMods().stream().filter(mod -> mod.getModId().equals("mismatchedthings")).count() == 1,
                "Unexpected graph or more than one Things mod");
    }

    static ItemStack nativeStack(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(Identifier.fromNamespaceAndPath("justdirethings", path)).orElseThrow().value());
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    static void result(String summary, Throwable failure) {
        try {
            if (failure == null) {
                Files.writeString(Path.of("spike.ok"), summary);
            } else {
                var trace = new StringWriter();
                failure.printStackTrace(new PrintWriter(trace));
                Files.writeString(Path.of("spike.failure.txt"), trace.toString());
                failure.printStackTrace();
            }
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
