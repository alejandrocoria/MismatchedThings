package games.alejandrocoria.mismatchedhelmets.test;

import elucent.rootsclassic.attachment.RootsAttachments;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.data.SuspendedHelmetData;
import games.alejandrocoria.mismatchedhelmets.test.rootsclassic.RootsTickTestControl;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.util.List;
import java.util.function.Consumer;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class RootsTickChecks {
    private static final int DAMAGE = 10;
    private static final int MANA = 12;
    private static final Result NO_TICK = new Result(DAMAGE, MANA, 0, 0, List.of());
    private static final Result SYLVAN = new Result(DAMAGE - 1, MANA + 1, 1, 1, List.of(80, 40));
    private static final Result WILDWOOD = new Result(DAMAGE - 1, MANA, 1, 1, List.of(80));

    private RootsTickChecks() {
    }

    static void verify(MinecraftServer server) {
        var player = FakePlayerFactory.getMinecraft(server.overworld());
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(0, 80, 0);
        player.setNoGravity(true);

        var hood = nativeHelmet("sylvan_hood");
        var mask = nativeHelmet("wildwood_mask");
        // Keep damage in the source snapshots distinct from the damage on the live root.
        hood.setDamageValue(3);
        mask.setDamageValue(6);
        var iron = new ItemStack(Items.IRON_HELMET);
        var sylvanPair = MixedHelmetFactory.createPair(hood, iron);
        var wildwoodPair = MixedHelmetFactory.createPair(mask, iron);
        var both = MixedHelmetFactory.createPair(hood, mask);
        boolean fault = Boolean.getBoolean("helmets.test.rootsTickFault");

        checkTick(player, hood, DAMAGE, 0, SYLVAN);
        checkTick(player, mask, DAMAGE, 0, WILDWOOD);
        for (var root : List.of(sylvanPair.primary(), sylvanPair.inverse(), both.primary(), both.inverse(),
                MixedHelmetFactory.createPair(hood, hood).primary())) {
            checkTick(player, root, DAMAGE, 0, fault ? NO_TICK : SYLVAN);
        }
        for (var root : List.of(wildwoodPair.primary(), wildwoodPair.inverse(),
                MixedHelmetFactory.createPair(mask, mask).primary())) {
            checkTick(player, root, DAMAGE, 0, WILDWOOD);
        }

        checkTick(player, sylvanPair.primary(), 0, 0,
                fault ? new Result(0, MANA, 0, 0, List.of()) : new Result(0, MANA + 1, 1, 1, List.of(40)));
        checkTick(player, sylvanPair.primary(), DAMAGE, 1,
                fault ? NO_TICK : new Result(DAMAGE, MANA, 1, 1, List.of(80, 40)));
        var unrelated = MixedHelmetFactory.createPair(iron, new ItemStack(Items.GOLDEN_HELMET)).primary();
        var malformed = sylvanPair.primary().copy();
        malformed.remove(DataComponents.EQUIPPABLE);
        var suspended = sylvanPair.primary().copy();
        suspended.set(HelmetsContent.createSuspendedDataType(),
                SuspendedHelmetData.of(new CompoundTag(), new CompoundTag(), new CompoundTag()));
        require(MixedHelmetStructure.classify(malformed) == MixedHelmetStructure.State.MALFORMED
                        && MixedHelmetStructure.classify(suspended) == MixedHelmetStructure.State.SUSPENDED,
                "Roots negative fixtures did not enter their intended states");
        for (var root : List.of(unrelated, malformed, suspended)) {
            checkTick(player, root, DAMAGE, 0, NO_TICK);
        }

        for (var slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND)) {
            checkInventory(player, hood, sylvanPair.inverse(), slot, fault);
        }
        checkInventory(player, hood, sylvanPair.inverse(), null, fault);
    }

    private static ItemStack nativeHelmet(String path) {
        var id = Identifier.fromNamespaceAndPath("rootsclassic", path);
        return new ItemStack(BuiltInRegistries.ITEM.get(id).orElseThrow());
    }

    private static void checkTick(ServerPlayer player, ItemStack input, int damage, int roll, Result expected) {
        var result = observe(player, input, damage, roll, stack -> stack.inventoryTick(player.level(), player, EquipmentSlot.HEAD));
        require(result.equals(expected), "Unexpected Roots HEAD tick for " + input + ": " + result + " vs " + expected);
    }

    private static void checkInventory(ServerPlayer player, ItemStack nativeHelmet, ItemStack mixed, EquipmentSlot slot,
                                       boolean fault) {
        Consumer<ItemStack> step = stack -> {
            if (slot == null) {
                player.getInventory().setItem(10, stack);
            } else {
                player.setItemSlot(slot, stack);
            }
            try {
                player.aiStep();
            } finally {
                if (slot == null) {
                    player.getInventory().setItem(10, ItemStack.EMPTY);
                } else {
                    player.setItemSlot(slot, ItemStack.EMPTY);
                }
            }
        };
        var nativeResult = observe(player, nativeHelmet, DAMAGE, 0, step);
        require(nativeResult.ticks() > 0, "Inventory did not tick its native Roots control at " + slot);
        int expectedRepair = slot == null ? 0 : nativeResult.ticks();
        require(nativeResult.damage() == DAMAGE - expectedRepair && nativeResult.mana() == MANA + expectedRepair,
                "Wrong native repair/Terra at " + slot + ": " + nativeResult);
        var mixedResult = observe(player, mixed, DAMAGE, 0, step);
        require(mixedResult.equals(fault ? NO_TICK : nativeResult), "Mixed inventory dispatch differs at " + slot + ": " + mixedResult);
    }

    private static Result observe(ServerPlayer player, ItemStack input, int damage, int roll, Consumer<ItemStack> dispatch) {
        var root = input.copy();
        root.setDamageValue(damage);
        var data = root.get(HelmetsContent.mixedHelmetDataType());
        var left = data == null ? ItemStack.EMPTY : data.left().source();
        var right = data == null ? ItemStack.EMPTY : data.right().source();
        var mana = player.getData(RootsAttachments.MANA);
        mana.setMaxMana(40);
        mana.setMana(MANA);
        try (var scope = RootsTickTestControl.begin(roll)) {
            dispatch.accept(root);
            if (data != null) {
                var after = root.get(HelmetsContent.mixedHelmetDataType());
                require(after != null && ItemStack.matches(left, after.left().source())
                                && ItemStack.matches(right, after.right().source()),
                        "Roots tick changed stored source stacks");
            }
            return new Result(root.getDamageValue(), mana.getMana(), scope.ticks(), scope.repairs(), scope.bounds());
        }
    }

    private record Result(int damage, float mana, int ticks, int repairs, List<Integer> bounds) {
    }
}
