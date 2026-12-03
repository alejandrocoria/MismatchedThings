package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords;
import com.mojang.blaze3d.platform.InputConstants;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class JustDireLifecycleChecks {
    static final int SLOT = 2;
    static final int CHARGE = 3_750;
    private static final BlockPos STORAGE = new BlockPos(0, 65, 0);
    private static final String RUN = System.getProperty("helmets.test.jdtLifecycle");
    private static Stage stage = Stage.START;
    private static ItemStack expected;

    private JustDireLifecycleChecks() {
    }

    static Path report(String name) {
        return Path.of("..", name);
    }

    static void tick(MinecraftServer server) {
        try {
            if (!RUN.equals("server")) {
                if (stage == Stage.START) {
                    verifyStored(server);
                    finish(server, "The world preserved the edited JDT helmet");
                }
                return;
            }

            var players = server.getPlayerList().getPlayers();
            switch (stage) {
                case START -> {
                    require(ModList.get().isLoaded("justdirethings"), "The connected fixture requires JDT");
                    Files.writeString(report("server.ready"), "Ready for the dedicated JDT client\n");
                    stage = Stage.WAIT_PLAYER;
                }
                case WAIT_PLAYER -> {
                    if (!players.isEmpty()) {
                        var player = players.getFirst();
                        var root = Native.helmet();
                        player.getInventory().setItem(SLOT, root);
                        JustDireSettingsChecks.charge(player, SLOT, CHARGE);
                        expected = Native.edited(player.getInventory().getItem(SLOT));
                        player.inventoryMenu.broadcastChanges();
                        stage = Stage.WAIT_EDIT;
                    }
                }
                case WAIT_EDIT -> {
                    require(!players.isEmpty(), "The client disconnected before the server received its edit");
                    var root = players.getFirst().getInventory().getItem(SLOT);
                    if (Native.hasEdit(root)) {
                        require(ItemStack.matches(root, expected), "The edit changed charge, source history or another setting");
                        var level = server.overworld();
                        level.setBlockAndUpdate(STORAGE, Blocks.BARREL.defaultBlockState());
                        storage(server).setItem(0, root.copy());
                        NbtIo.writeCompressed(encode(server, root), report("original.nbt"));
                        Files.writeString(report("edited.ready"), "The dedicated server applied both native screen edits\n");
                        stage = Stage.WAIT_LOGOUT;
                    }
                }
                case WAIT_LOGOUT -> {
                    if (players.isEmpty()) {
                        Files.writeString(report("reconnect.ready"), "The first connection logged out\n");
                        stage = Stage.WAIT_RECONNECT;
                    }
                }
                case WAIT_RECONNECT -> {
                    if (!players.isEmpty()) {
                        require(ItemStack.matches(players.getFirst().getInventory().getItem(SLOT), expected),
                                "The native settings and charge disappeared from player data on reconnect");
                        stage = Stage.WAIT_FINISH;
                    }
                }
                case WAIT_FINISH -> {
                    if (players.isEmpty()) {
                        finish(server, "The dedicated server accepted the edit and reloaded it on reconnect");
                    }
                }
                case DONE -> {
                }
            }
        } catch (IOException failure) {
            throw new IllegalStateException("Helmets JDT lifecycle fixture failed", failure);
        }
    }

    private static void verifyStored(MinecraftServer server) throws IOException {
        boolean absent = RUN.equals("absent");
        require(ModList.get().isLoaded("justdirethings") != absent, "The expected JDT installation did not match the run");
        var root = storage(server).getItem(0);
        var original = NbtIo.readCompressed(report("original.nbt"), NbtAccounter.unlimitedHeap());
        if (absent) {
            var archive = HelmetsContent.suspendedHelmetData(root).orElseThrow();
            require(MixedHelmetStructure.canEquip(root) && MixedHelmetStructure.validData(root).isEmpty()
                            && ItemAccess.forStack(root).getCapability(Capabilities.Energy.ITEM) == null
                            && !archive.conflicted() && !archive.quarantined(),
                    "Removing JDT did not leave an inert, equipable helmet");
            var patch = original.getCompoundOrEmpty("components");
            var parked = archive.original();
            for (String key : patch.keySet()) {
                if (key.startsWith("justdirethings:") || key.equals(HelmetsContent.MIXED_HELMET_DATA_ID.toString())) {
                    require(patch.get(key).equals(parked.get(key)), "Removing JDT changed archived " + key);
                }
            }
            // Force the suspended stack through the world's save before restoring JDT.
            storage(server).setChanged();
        } else {
            var energy = ItemAccess.forStack(root).getCapability(Capabilities.Energy.ITEM);
            require(MixedHelmetStructure.validData(root).isPresent() && Native.hasEdit(root)
                            && energy != null && energy.getAmountAsLong() == CHARGE && energy.getCapacityAsLong() == 500_000
                            && encode(server, root).equals(original),
                    "Reopening the world lost JDT charge, settings or source data");
        }
    }

    private static BarrelBlockEntity storage(MinecraftServer server) {
        var level = server.overworld();
        level.getChunkAt(STORAGE);
        return (BarrelBlockEntity) level.getBlockEntity(STORAGE);
    }

    private static CompoundTag encode(MinecraftServer server, ItemStack root) {
        var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        return (CompoundTag) ItemStack.CODEC.encodeStart(ops, root).getOrThrow();
    }

    private static void finish(MinecraftServer server, String result) throws IOException {
        Files.writeString(report(RUN + ".ok"), result + "\n");
        stage = Stage.DONE;
        server.halt(false);
    }

    // Only the phases with JDT installed load native component types.
    static final class Native {
        private static final ToolRecords.AbilityBinding BINDING =
                new ToolRecords.AbilityBinding("mindfog", InputConstants.KEY_G, false, true);

        private Native() {
        }

        static ItemStack helmet() {
            return MixedHelmetFactory.createPair(JustDireSettingsChecks.helmet(), new ItemStack(Items.DIAMOND_HELMET)).primary();
        }

        static ItemStack edited(ItemStack root) {
            var copy = root.copy();
            copy.set(JustDireDataComponents.ABILITY_TOGGLES.get(Ability.MINDFOG), false);
            copy.set(JustDireDataComponents.ABILITY_BINDINGS, List.of(BINDING));
            copy.set(JustDireDataComponents.ABILITY_BINDING_MODES.get(Ability.MINDFOG), 2);
            require(hasEdit(copy), "The charged in-game fixture could not be built");
            return copy;
        }

        static boolean hasEdit(ItemStack root) {
            return root.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0) == CHARGE
                    && !JustDireSettingsChecks.enabled(root, Ability.MINDFOG)
                    && root.getOrDefault(JustDireDataComponents.ABILITY_BINDING_MODES.get(Ability.MINDFOG), 0) == 2
                    && root.getOrDefault(JustDireDataComponents.ABILITY_BINDINGS, List.of()).contains(BINDING);
        }
    }

    private enum Stage {
        START, WAIT_PLAYER, WAIT_EDIT, WAIT_LOGOUT, WAIT_RECONNECT, WAIT_FINISH, DONE
    }
}
