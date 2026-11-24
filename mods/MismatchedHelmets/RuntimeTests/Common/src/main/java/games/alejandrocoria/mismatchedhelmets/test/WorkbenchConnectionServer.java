package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRules;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchResult;
import games.alejandrocoria.mismatchedthings.api.composition.AttributePolicy;
import games.alejandrocoria.mismatchedthings.api.composition.DurabilityPolicy;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class WorkbenchConnectionServer {
    private enum Stage { STARTING, WAIT_PLAYER, WAIT_CLOSE, WAIT_LOGOUT, DONE }

    private static final Identifier ARMOR = Identifier.withDefaultNamespace("armor");
    private static Stage stage = Stage.STARTING;
    private static WorkbenchResult expected;
    private static int round;

    private WorkbenchConnectionServer() {
    }

    static void tick(MinecraftServer server) {
        var players = server.getPlayerList().getPlayers();
        try {
            switch (stage) {
                case STARTING -> {
                    var rules = CompositionRuleState.server();
                    require(rules.attributes().policyFor(ARMOR) == AttributePolicy.MAXIMUM
                                    && rules.components().durability() == DurabilityPolicy.SEPARATE,
                            "Server startup did not load the configured workbench rules");
                    Files.writeString(Path.of("..", "server.ready"), "Ready for the first connection\n");
                    stage = Stage.WAIT_PLAYER;
                }
                case WAIT_PLAYER -> {
                    if (!players.isEmpty() && Files.isRegularFile(Path.of("..", "menu-" + round + ".ready"))) {
                        openWorkbench(server, players.getFirst());
                        stage = Stage.WAIT_CLOSE;
                    }
                }
                case WAIT_CLOSE -> {
                    require(!players.isEmpty(), "Client disconnected before closing the paid workbench");
                    var player = players.getFirst();
                    if (!(player.containerMenu instanceof WorkbenchMenu)) {
                        require(WorkbenchChecks.inventory(player).size() == 2 && WorkbenchChecks.has(player, expected.primary())
                                        && WorkbenchChecks.has(player, expected.inverse()),
                                "Server inventory did not receive exactly the two paid outputs");
                        stage = Stage.WAIT_LOGOUT;
                    }
                }
                case WAIT_LOGOUT -> {
                    if (players.isEmpty()) {
                        if (round == 0) {
                            var config = Path.of("config");
                            WorkbenchChecks.writeRules(config, "minimum", "average");
                            // Change the fixture's authority between live connections.
                            CompositionRuleState.installServer(CompositionRules.load(config));
                            round++;
                            Files.writeString(Path.of("..", "reconnect.ready"), "Ready for the second rules snapshot\n");
                            stage = Stage.WAIT_PLAYER;
                        } else {
                            Files.writeString(Path.of("connection.ok"), "Both connections received exactly one workbench payment\n");
                            stage = Stage.DONE;
                            server.halt(false);
                        }
                    }
                }
                case DONE -> {
                }
            }
        } catch (IOException failure) {
            throw new IllegalStateException("Helmets connection fixture failed", failure);
        }
    }

    private static void openWorkbench(MinecraftServer server, ServerPlayer player) {
        var level = server.overworld();
        var input = WorkbenchChecks.input();
        expected = level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input, level)
                .orElseThrow().value().assemblePair(input);
        require(expected.isComplete(), "Dedicated server produced no helmet pair");
        player.getInventory().clearContent();
        var pos = player.blockPosition().east();
        var block = MismatchedWorkbench.block().defaultBlockState();
        level.setBlockAndUpdate(pos, block);
        player.openMenu(block.getMenuProvider(level, pos));
        var menu = (WorkbenchMenu) player.containerMenu;
        menu.getSlot(0).set(input.left());
        menu.getSlot(1).set(input.right());
        menu.broadcastChanges();
    }
}
