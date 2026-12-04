package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords;
import com.direwolf20.justdirethings.setup.Config;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetRecomposer;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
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
import net.neoforged.fml.ModList;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

/** Native and mixed checks through the packaged item and real ItemEntity callbacks. */
public final class JustDireHelmetLavaChecks {
    // Keep flowing water from the turtle and Water Breathing fixtures out of this setup.
    static final BlockPos SOURCE = new BlockPos(38, 80, 10);
    private static final StringBuilder evidence = new StringBuilder();
    private static ServerLevel observedLevel;
    private static ServerLevel refusedLevel;
    private static int refusedWrites;
    private static int completionSounds;

    private JustDireHelmetLavaChecks() {
    }

    static void verify(MinecraftServer server) {
        try {
            boolean siblings = Boolean.getBoolean("helmets.test.jdtWearSiblings");
            if (siblings) {
                require(ModList.get().isLoaded("mismatchedboots") && ModList.get().isLoaded("mismatchedleggings"),
                        "Missing packaged armor siblings");
            }
            var level = server.overworld();
            observedLevel = level;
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
            preferencesAndProgress(server);
            interruptedRituals(server);
            compete(level, "two mixed helmets", hybrid(false, false), hybrid(true, true));
            if (siblings) {
                for (String product : List.of("Boots", "Leggings")) {
                    var armor = sibling(product);
                    compete(level, "helmet with " + product, hybrid(false, false), armor.copy());
                    complete(level, product + " independent ritual", armor, false);
                    var disabled = hybrid(true, true);
                    disabled.set(lavaToggle(), false);
                    require(!compete(level, "disabled helmet with " + product, disabled, armor.copy()),
                            "The helmet's switch affected the sibling's repair or was ignored");
                }
            }
            Files.writeString(Path.of("lava-server.txt"), evidence);
        } catch (IOException | ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not run the helmet Lava Repair checks", failure);
        } finally {
            observedLevel = null;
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
            require(root.canBeHurtBy(level.damageSources().lava()), "Config-off hybrid kept intrinsic protection");
        } finally {
            configuration.set(previous);
        }
        var ordinary = MixedHelmetFactory.createPair(nativeItem("ferricore_helmet"), new ItemStack(Items.DIAMOND_HELMET)).primary();
        require(ordinary.canBeHurtBy(level.damageSources().lava()), "Ordinary fire resistance changed");
        var bare = new ItemStack(BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID));
        var malformed = hybrid(false, false);
        malformed.setCount(2);
        require(bare.canBeHurtBy(level.damageSources().lava()) && malformed.canBeHurtBy(level.damageSources().lava()),
                "Bare or malformed root was granted innate fire protection");
        require(hybrid(false, false).canBeHurtBy(level.damageSources().generic()), "Lava capability blocks non-fire damage");

        var flowing = spawn(level, hybrid(false, false));
        level.setBlock(SOURCE, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 1), 3);
        require(!flowing.getItem().onEntityItemUpdate(flowing) && flowing.getY() == SOURCE.getY() + .2
                && flowing.getDeltaMovement().y == 0, "Flowing-only lava started ritual");
        flowing.discard();

        var blocked = hybrid(true, true);
        blocked.setDamageValue(30);
        var entity = spawn(level, blocked);
        var expected = blocked.copy();
        refusedLevel = level;
        refusedWrites = 0;
        completionSounds = 0;
        try {
            steps(entity, 170);
            require(refusedWrites == 1 && completionSounds == 0 && level.getBlockState(SOURCE).is(Blocks.LAVA)
                    && ItemStack.matches(expected, entity.getItem()), "Refused obsidian write repaired, retried or changed the root");
        } finally {
            refusedLevel = null;
            entity.discard();
        }
        evidence.append("config off, unrelated damage, flowing lava and refused write passed\n");
    }

    private static void preferencesAndProgress(MinecraftServer server) {
        var provider = nativeItem("blazegold_helmet");
        var binding = List.of(new ToolRecords.AbilityBinding("lavarepair", 86, false, true));
        provider.set(JustDireDataComponents.ABILITY_BINDINGS, binding);
        provider.set(lavaToggle(), false);
        provider.set(lavaBindingMode(), 2);
        provider.set(JustDireDataComponents.FLOATINGTICKS, 13);
        provider.set(JustDireDataComponents.LAVAREPAIR_LAVAPOS, SOURCE);
        var pair = MixedHelmetFactory.createPair(provider, new ItemStack(Items.DIAMOND_HELMET));
        var root = pair.primary();
        var inverse = pair.inverse();
        require(Boolean.FALSE.equals(root.get(lavaToggle())) && Integer.valueOf(2).equals(root.get(lavaBindingMode()))
                && binding.equals(root.get(JustDireDataComponents.ABILITY_BINDINGS)), "Blazegold owner's Lava preferences were lost");
        require(!inverse.has(lavaToggle()) && !inverse.has(lavaBindingMode()), "Vanilla owner imported the other source's Lava preferences");
        var source = MixedHelmetStructure.validData(root).orElseThrow();
        require(noProgress(root) && noProgress(inverse) && ItemStack.matches(provider, source.left().source()),
                "Creation kept root ritual progress or changed source history");

        root.set(JustDireDataComponents.FLOATINGTICKS, 77);
        root.set(JustDireDataComponents.LAVAREPAIR_LAVAPOS, SOURCE);
        var recomposed = MixedHelmetRecomposer.recompose(root, source.left().source(), source.right().source(), server.registryAccess());
        require(noProgress(recomposed) && Boolean.FALSE.equals(recomposed.get(lavaToggle()))
                && Integer.valueOf(2).equals(recomposed.get(lavaBindingMode()))
                && binding.equals(recomposed.get(JustDireDataComponents.ABILITY_BINDINGS)), "Recomposition lost Lava preferences or kept progress");

        var dropped = spawn(server.overworld(), root);
        dropped.tick();
        require(noProgress(dropped.getItem()) && ItemStack.matches(provider, MixedHelmetStructure.validData(dropped.getItem()).orElseThrow().left().source()),
                "Dropped root kept stale Lava progress or lost source history");
        dropped.discard();
        evidence.append("owner and root preferences preserved; stale progress removed on all three paths\n");
    }

    private static boolean noProgress(ItemStack stack) {
        return !stack.has(JustDireDataComponents.FLOATINGTICKS) && !stack.has(JustDireDataComponents.LAVAREPAIR_LAVAPOS);
    }

    private static void interruptedRituals(MinecraftServer server) {
        var level = server.overworld();
        var root = hybrid(true, true);
        root.setDamageValue(30);
        var interrupted = spawn(level, root.copy());
        steps(interrupted, 40);
        require(interrupted.getY() > SOURCE.getY() + 1 && interrupted.getItem().isDamaged(),
                "The replacement fixture did not start a real ritual");
        var replacement = interrupted.getItem().copy();
        interrupted.setItem(replacement);
        interrupted.setNoGravity(true);
        interrupted.setDeltaMovement(0, 0, 0);
        completionSounds = 0;
        steps(interrupted, 100);
        require(ItemStack.matches(root, interrupted.getItem()) && level.getBlockState(SOURCE).is(Blocks.LAVA)
                && completionSounds == 0, "Replacing the stack inherited the old episode");
        interrupted.discard();

        var collecting = spawn(level, root.copy());
        steps(collecting, 40);
        require(collecting.getY() > SOURCE.getY() + 1 && collecting.getItem().isDamaged(), "The pickup fixture did not start a ritual");
        var player = RepairFixtures.player(server);
        player.setPos(collecting.getX(), collecting.getY(), collecting.getZ());
        collecting.setPickUpDelay(0);
        collecting.playerTouch(player);
        var pickedUp = player.getInventory().removeItem(0, 1);
        require(!collecting.isAlive() && ItemStack.matches(root, pickedUp) && noProgress(pickedUp), "Pickup left an active episode on the stack");
        var droppedAgain = dropped(level, pickedUp);
        completionSounds = 0;
        steps(droppedAgain, 60);
        require(ItemStack.matches(root, droppedAgain.getItem()) && level.getBlockState(SOURCE).is(Blocks.LAVA)
                && completionSounds == 0, "Redropping inherited progress from before pickup");
        var repaired = root.copy();
        repaired.setDamageValue(0);
        steps(droppedAgain, 100);
        require(ItemStack.matches(repaired, droppedAgain.getItem()) && level.getBlockState(SOURCE).is(Blocks.OBSIDIAN)
                && completionSounds == 1, "A fresh redrop did not finish its own ritual");
        droppedAgain.discard();
        evidence.append("stack replacement and pickup interrupted progress; fresh redrop repaired\n");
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

    public static void observeCompletion(Level level, BlockPos pos) {
        if (level == observedLevel && pos.equals(SOURCE)) {
            completionSounds++;
        }
    }

    private static void complete(ServerLevel level, String label, ItemStack root, boolean healthy) {
        root.setDamageValue(healthy ? 0 : 30);
        var expected = root.copy();
        expected.setDamageValue(0);
        var entity = spawn(level, root);
        completionSounds = 0;
        steps(entity, 170);
        require(level.getBlockState(SOURCE).is(Blocks.OBSIDIAN) && completionSounds == 1, label + ": expected obsidian and one sound");
        require(entity.isAlive() && !entity.getItem().isDamaged(), label + ": item lost or unrepaired");
        if (root.has(HelmetsContent.mixedHelmetDataType())) {
            require(ItemStack.matches(expected, entity.getItem()), label + ": changed root state outside durability");
            require(!root.canBeHurtBy(level.damageSources().lava()), label + ": lost permanent protection");
        }
        entity.discard();
        evidence.append(label).append(": obsidian, full repair\n");
    }

    private static boolean compete(ServerLevel level, String label, ItemStack firstRoot, ItemStack secondRoot) {
        firstRoot.setDamageValue(30);
        secondRoot.setDamageValue(30);
        var first = spawn(level, firstRoot);
        var second = dropped(level, secondRoot);
        completionSounds = 0;
        for (int tick = 0; tick < 170; tick++) {
            first.tick();
            second.tick();
        }
        require(level.getBlockState(SOURCE).is(Blocks.OBSIDIAN) && completionSounds == 1 && first.isAlive() && second.isAlive()
                && (!first.getItem().isDamaged() ^ !second.getItem().isDamaged()), label + ": expected exactly one repair");
        boolean firstRepaired = !first.getItem().isDamaged();
        first.discard();
        second.discard();
        evidence.append(label).append(": one source earned one repair\n");
        return firstRepaired;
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

    @SuppressWarnings("unchecked")
    private static DataComponentType<Integer> lavaBindingMode() {
        return (DataComponentType<Integer>) BuiltInRegistries.DATA_COMPONENT_TYPE
                .get(Identifier.parse("justdirethings:lavarepair_bindingmode")).orElseThrow().value();
    }

    static ItemEntity spawn(ServerLevel level, ItemStack root) {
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
}
