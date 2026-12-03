package games.alejandrocoria.helmetlavaprobe;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.setup.Config;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

@Mod("helmets_jdt_lava_spike")
public final class LavaSpike {
    static final BlockPos SOURCE = new BlockPos(5, 80, 5);
    private static final StringBuilder evidence = new StringBuilder();
    private static boolean finished;
    private static ServerLevel refusedLevel;
    private static int refusedWrites;

    public LavaSpike(IEventBus bus) {
        LavaCandidate.initialize(bus);
        if (FMLEnvironment.getDist().isClient()) {
            LavaClient.register(bus);
        } else {
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> serverChecks(event.getServer()));
        }
    }

    private static void serverChecks(MinecraftServer server) {
        if (finished || server.getTickCount() < 20) {
            return;
        }
        finished = true;
        try {
            boolean siblings = Boolean.getBoolean("helmets.lava.siblings");
            require(ModList.get().isLoaded("mismatchedboots") == siblings
                    && ModList.get().isLoaded("mismatchedleggings") == siblings, "Wrong installed sibling graph");
            var level = server.overworld();
            for (boolean healthy : List.of(false, true)) {
                complete(level, "native healthy=" + healthy, nativeItem("blazegold_helmet"), healthy);
                for (boolean inverse : List.of(false, true)) {
                    complete(level, "diamond hybrid inverse=" + inverse + " healthy=" + healthy, hybrid(inverse, false), healthy);
                }
            }
            complete(level, "powered hybrid", hybrid(true, true), false);
            complete(level, "two providers", MixedHelmetFactory.createPair(nativeItem("blazegold_helmet"),
                    nativeItem("blazegold_helmet")).primary(), false);
            rejectedRituals(level);
            compete(level, "two mixed helmets", hybrid(false, false), hybrid(true, true));
            if (siblings) {
                for (String product : List.of("Boots", "Leggings")) {
                    var armor = sibling(product);
                    compete(level, "helmet with " + product, hybrid(false, false), armor.copy());
                    complete(level, product + " independent ritual", armor, false);
                }
            }
            pass("server", evidence);
        } catch (Throwable failure) {
            fail("server", failure);
        } finally {
            server.halt(false);
        }
    }

    private static void rejectedRituals(ServerLevel level) {
        var disabled = hybrid(false, false);
        disabled.set(JustDireDataComponents.TOOL_ENABLED, false);
        protectedWhileDisabled(level, "global switch off", disabled);
        disabled = hybrid(true, false);
        disabled.set(lavaToggle(), false);
        protectedWhileDisabled(level, "Lava Repair switch off", disabled);

        var configuration = Config.AVAILABLE_ABILITY_MAP.get(Ability.LAVAREPAIR);
        boolean previous = configuration.get();
        try {
            configuration.set(false);
            var root = hybrid(false, false);
            require(!LavaCandidate.eligible(root) && root.canBeHurtBy(level.damageSources().lava()), "Config-off hybrid kept intrinsic protection");
        } finally {
            configuration.set(previous);
        }
        var ordinary = MixedHelmetFactory.createPair(nativeItem("ferricore_helmet"), new ItemStack(Items.DIAMOND_HELMET)).primary();
        require(!LavaCandidate.eligible(ordinary) && ordinary.canBeHurtBy(level.damageSources().lava()), "Ordinary fire resistance changed");
        require(hybrid(false, false).canBeHurtBy(level.damageSources().generic()), "Lava capability blocks non-fire damage");

        var flowing = spawn(level, hybrid(false, false));
        level.setBlock(SOURCE, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 1), 3);
        LavaCandidate.tick(flowing.getItem(), flowing);
        require(flowing.getY() == SOURCE.getY() + .2 && flowing.getDeltaMovement().y == 0, "Flowing-only lava started ritual");
        flowing.discard();

        var blocked = hybrid(true, true);
        blocked.setDamageValue(30);
        var entity = spawn(level, blocked);
        var expected = blocked.copy();
        refusedLevel = level;
        refusedWrites = 0;
        try {
            steps(entity, 170);
            require(refusedWrites == 1 && level.getBlockState(SOURCE).is(Blocks.LAVA)
                    && ItemStack.matches(expected, entity.getItem()), "Refused obsidian write repaired, retried or changed the root");
        } finally {
            refusedLevel = null;
            entity.discard();
        }
        evidence.append("config off, unrelated damage, flowing lava and refused write passed\n");
    }

    private static void protectedWhileDisabled(ServerLevel level, String label, ItemStack root) {
        root.setDamageValue(30);
        var before = root.copy();
        var entity = spawn(level, root);
        require(!root.canBeHurtBy(level.damageSources().lava()), label + ": lost permanent protection");
        steps(entity, 170);
        require(entity.isAlive() && level.getBlockState(SOURCE).is(Blocks.LAVA)
                && ItemStack.matches(before, entity.getItem()), label + ": ritual ran");
        entity.discard();
        evidence.append(label).append(": protected, ritual off\n");
    }

    public static boolean refuseWrite(Level level, BlockPos pos, BlockState state) {
        if (level == refusedLevel && pos.equals(SOURCE) && state.is(Blocks.OBSIDIAN)) {
            refusedWrites++;
            return true;
        }
        return false;
    }

    private static void complete(ServerLevel level, String label, ItemStack root, boolean healthy) {
        root.setDamageValue(healthy ? 0 : 30);
        var expected = root.copy();
        expected.setDamageValue(0);
        var entity = spawn(level, root);
        steps(entity, 170);
        require(level.getBlockState(SOURCE).is(Blocks.OBSIDIAN), label + ": no obsidian");
        require(entity.isAlive() && !entity.getItem().isDamaged(), label + ": item lost or unrepaired");
        if (root.has(HelmetsContent.mixedHelmetDataType())) {
            require(ItemStack.matches(expected, entity.getItem()), label + ": changed root state outside durability");
            require(!root.canBeHurtBy(level.damageSources().lava()), label + ": lost permanent protection");
        }
        entity.discard();
        evidence.append(label).append(": obsidian, full repair\n");
    }

    private static void compete(ServerLevel level, String label, ItemStack firstRoot, ItemStack secondRoot) {
        firstRoot.setDamageValue(30);
        secondRoot.setDamageValue(30);
        var first = spawn(level, firstRoot);
        var second = dropped(level, secondRoot);
        for (int tick = 0; tick < 170; tick++) {
            first.tick();
            second.tick();
        }
        require(level.getBlockState(SOURCE).is(Blocks.OBSIDIAN) && first.isAlive() && second.isAlive()
                && (!first.getItem().isDamaged() ^ !second.getItem().isDamaged()), label + ": expected exactly one repair");
        first.discard();
        second.discard();
        evidence.append(label).append(": one source earned one repair\n");
    }

    static ItemStack hybrid(boolean inverse, boolean powered) {
        var provider = nativeItem("blazegold_helmet");
        provider.set(lavaToggle(), false);
        var other = powered ? nativeItem("eclipsealloy_helmet") : new ItemStack(Items.DIAMOND_HELMET);
        var pair = MixedHelmetFactory.createPair(provider, other);
        var root = inverse ? pair.inverse() : pair.primary();
        root.set(JustDireDataComponents.TOOL_ENABLED, true);
        root.set(lavaToggle(), true);
        if (powered) {
            root.set(JustDireDataComponents.FORGE_ENERGY, 421);
        }
        return root;
    }

    private static ItemStack sibling(String product) throws ReflectiveOperationException {
        String name = product.toLowerCase(Locale.ROOT);
        var factory = Class.forName("games.alejandrocoria.mismatched" + name + ".composition.Mixed" + product + "Factory");
        var vanilla = product.equals("Boots") ? Items.DIAMOND_BOOTS : Items.DIAMOND_LEGGINGS;
        var pair = factory.getMethod("createPair", ItemStack.class, ItemStack.class)
                .invoke(null, nativeItem("blazegold_" + name), new ItemStack(vanilla));
        return (ItemStack) pair.getClass().getMethod("primary").invoke(pair);
    }

    static ItemStack nativeItem(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.get(Identifier.fromNamespaceAndPath("justdirethings", name)).orElseThrow().value());
    }

    @SuppressWarnings("unchecked")
    private static DataComponentType<Boolean> lavaToggle() {
        return (DataComponentType<Boolean>) BuiltInRegistries.DATA_COMPONENT_TYPE
                .get(Identifier.parse("justdirethings:lavarepair_toggle")).orElseThrow().value();
    }

    static ItemEntity spawn(ServerLevel level, ItemStack root) {
        LavaCandidate.clearEpisodes();
        level.setBlock(SOURCE.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(SOURCE, Blocks.LAVA.defaultBlockState(), 3);
        for (int height = 1; height <= 7; height++) {
            level.setBlock(SOURCE.above(height), Blocks.AIR.defaultBlockState(), 3);
        }
        return dropped(level, root);
    }

    private static ItemEntity dropped(ServerLevel level, ItemStack root) {
        var entity = new ItemEntity(level, SOURCE.getX() + .5, SOURCE.getY() + .2, SOURCE.getZ() + .5, root);
        entity.setDeltaMovement(0, 0, 0);
        return entity;
    }

    private static void steps(ItemEntity entity, int count) {
        for (int tick = 0; tick < count; tick++) {
            entity.tick();
        }
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    static void pass(String endpoint, CharSequence result) throws IOException {
        Files.writeString(report(endpoint + ".txt"), result);
        Files.writeString(report(endpoint + ".ok"), "passed\n");
    }

    static void fail(String endpoint, Throwable failure) {
        failure.printStackTrace();
        StringWriter report = new StringWriter();
        failure.printStackTrace(new PrintWriter(report));
        try {
            Files.writeString(report(endpoint + ".failure.txt"), report.toString());
        } catch (IOException writeFailure) {
            failure.addSuppressed(writeFailure);
        }
    }

    private static Path report(String name) {
        return Path.of(System.getProperty("helmets.lava.report"), name);
    }
}
