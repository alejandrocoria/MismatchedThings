package games.alejandrocoria.mismatchedhelmets.test;

import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.AllSynchedDatas;
import com.zurrtum.create.content.equipment.armor.DivingHelmetItem;
import com.zurrtum.create.content.equipment.armor.NetheriteDivingHandler;
import games.alejandrocoria.divingspike.mixin.FluidProbe;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.DivingFixtures.AIR;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class CreateFlyDivingServerChecks {
    private CreateFlyDivingServerChecks() {
    }

    static void verify(MinecraftServer server) {
        var level = server.overworld();
        level.getChunk(0, 0);
        for (BlockPos pos : BlockPos.betweenClosed(0, 79, 0, 4, 84, 4)) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
            level.setBlock(pos.offset(6, 0, 0), Blocks.LAVA.defaultBlockState(), 2);
        }

        var rows = new ArrayList<String>();
        for (var head : DivingFixtures.heads()) {
            var player = actor(server, head.stack());
            var worn = DivingHelmetItem.getWornItem(player);
            require(head.water() ? worn == head.stack() : worn.isEmpty(), "Wrong equipped lookup: " + head.label());
            checkFire(player, head.lava(), head.label());

            sampleAndTick(player, false, head.water(), head.label());
            var airSupply = player.getAirSupply();
            require(head.water() ? airSupply > 100 : airSupply < 100, "Wrong underwater breathing: " + head.label());
            sampleAndTick(player, true, head.lava(), head.label());
            rows.add(head.label() + " waterSpent=" + (head.water() ? 1 : 0) + " lungAir=" + airSupply
                    + " lavaSpent=" + (head.lava() ? 1 : 0) + " fireImmune=" + head.lava());
        }

        for (var head : DivingFixtures.heads().stream().filter(head -> head.lava() && head.label().contains(" + ")).toList()) {
            var player = actor(server, head.stack());
            for (ItemStack tank : List.of(ItemStack.EMPTY, DivingFixtures.tank(AllItems.NETHERITE_BACKTANK, 0),
                    DivingFixtures.tank(AllItems.COPPER_BACKTANK, AIR))) {
                player.setItemSlot(EquipmentSlot.CHEST, tank);
                checkFire(player, false, "missing, depleted or vulnerable tank");
                sampleAndTick(player, false, tank.is(AllItems.COPPER_BACKTANK), head.label());
                sampleAndTick(player, true, false, head.label());
            }
            player.setItemSlot(EquipmentSlot.CHEST, DivingFixtures.tank(AllItems.NETHERITE_BACKTANK, AIR));
            for (EquipmentSlot slot : List.of(EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
                checkFire(player, true, "complete set before removing " + slot);
                var piece = player.getItemBySlot(slot);
                player.setItemSlot(slot, ItemStack.EMPTY);
                checkFire(player, false, "missing " + slot);
                sampleAndTick(player, true, true, "lava air is independent of " + slot);
                player.setItemSlot(slot, piece);
            }
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.MAINHAND, head.stack());
            checkFire(player, false, "helmet in hand");
            sampleAndTick(player, false, false, "helmet in hand");
        }
        rows.add("missing, depleted, and copper tanks; incomplete fire set; held-only control passed");
        try {
            Files.write(Path.of("diving-server.txt"), rows);
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    private static ServerPlayer actor(MinecraftServer server, ItemStack head) {
        var player = RepairFixtures.player(server);
        player.setNoGravity(true);
        player.setItemSlot(EquipmentSlot.HEAD, head);
        player.setItemSlot(EquipmentSlot.CHEST, DivingFixtures.tank(AllItems.NETHERITE_BACKTANK, AIR));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
        return player;
    }

    @SuppressWarnings("deprecation")
    private static void sampleAndTick(ServerPlayer player, boolean lava, boolean consumes, String label) {
        player.setDeltaMovement(Vec3.ZERO);
        player.setPos(lava ? 8.5 : 2.5, 80, 2.5);
        ((FluidProbe) player).helmets$sampleFluids();
        require(lava ? player.isInLava() : player.isEyeInFluid(FluidTags.WATER), "Fixture not in expected fluid: " + label);
        var tank = player.getItemBySlot(EquipmentSlot.CHEST);
        int before = tank.getOrDefault(AllDataComponents.BACKTANK_AIR, 0);
        player.setAirSupply(100);
        player.doTick();
        int after = tank.getOrDefault(AllDataComponents.BACKTANK_AIR, 0);
        require(before - after == (consumes ? 1 : 0), "Wrong air spend in " + (lava ? "lava: " : "water: ") + label
                + " (" + before + " -> " + after + ")");
    }

    private static void checkFire(ServerPlayer player, boolean expected, String label) {
        NetheriteDivingHandler.onEquipmentChange(player);
        require(AllSynchedDatas.FIRE_IMMUNE.get(player) == expected && player.fireImmune() == expected,
                "Wrong native fire immunity: " + label);
    }
}
