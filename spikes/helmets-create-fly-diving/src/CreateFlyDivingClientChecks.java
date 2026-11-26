package games.alejandrocoria.mismatchedhelmets.test;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.AllSynchedDatas;
import com.zurrtum.create.client.content.equipment.armor.RemainingAirOverlay;
import games.alejandrocoria.divingspike.mixin.FluidProbe;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.DivingFixtures.AIR;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class CreateFlyDivingClientChecks {
    private CreateFlyDivingClientChecks() {
    }

    static void verify(Minecraft client) {
        var level = client.level;
        var player = client.player;
        var gameMode = client.gameMode;
        var startPosition = player.position();
        var startMode = player.gameMode();
        var startHead = player.getItemBySlot(EquipmentSlot.HEAD);
        var startChest = player.getItemBySlot(EquipmentSlot.CHEST);
        var startVisualAir = AllSynchedDatas.VISUAL_BACKTANK_AIR.get(player);
        var origin = player.blockPosition().above(10);
        var originalBlocks = new HashMap<BlockPos, BlockState>();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-1, -1, -1), origin.offset(1, 3, 1))) {
            originalBlocks.put(pos.immutable(), level.getBlockState(pos));
        }

        var rows = new ArrayList<String>();
        try (var fogRenderer = new FogRenderer()) {
            gameMode.setLocalMode(GameType.SURVIVAL);
            player.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
            player.setItemSlot(EquipmentSlot.CHEST, DivingFixtures.tank(AllItems.NETHERITE_BACKTANK, AIR));
            originalBlocks.keySet().forEach(pos -> level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2));
            ((FluidProbe) player).helmets$sampleFluids();
            require(player.isEyeInFluid(FluidTags.WATER) && !player.isInLava(), "HUD fixture is not in water");
            var heads = DivingFixtures.heads();
            for (var head : heads) {
                player.setItemSlot(EquipmentSlot.HEAD, head.stack());
                hud(client, head.water() ? AIR : 0, head.label() + " in water", rows);
            }
            var eye = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
            level.setBlock(eye, Blocks.BUBBLE_COLUMN.defaultBlockState(), 2);
            player.setItemSlot(EquipmentSlot.HEAD, heads.getFirst().stack());
            hud(client, 0, "bubble column", rows);

            originalBlocks.keySet().forEach(pos -> level.setBlock(pos, Blocks.LAVA.defaultBlockState(), 2));
            ((FluidProbe) player).helmets$sampleFluids();
            require(player.isInLava(), "HUD fixture is not in lava");
            var camera = new ImmersedCamera();
            camera.setLevel(level);
            camera.setEntity(player);
            camera.update(DeltaTracker.ZERO);
            camera.moveToEye(client);
            require(camera.getFluidInCamera() == FogType.LAVA, "Camera fixture is not in lava");
            for (var head : heads) {
                player.setItemSlot(EquipmentSlot.HEAD, head.stack());
                hud(client, head.lava() ? AIR : 0, head.label() + " in lava", rows);
                fog(fogRenderer, camera, client, head.lava(), head.label(), rows);
            }

            var resistant = heads.stream().filter(head -> head.lava() && head.label().endsWith("(left)")).findFirst().orElseThrow();
            player.setItemSlot(EquipmentSlot.HEAD, resistant.stack());
            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            hud(client, 0, "resistant mixed helmet with no tank", rows);
            fog(fogRenderer, camera, client, true, "resistant mixed helmet with no tank", rows);
            player.setItemSlot(EquipmentSlot.CHEST, DivingFixtures.tank(AllItems.NETHERITE_BACKTANK, 0));
            hud(client, 0, "empty netherite tank", rows);
            player.setItemSlot(EquipmentSlot.CHEST, DivingFixtures.tank(AllItems.COPPER_BACKTANK, AIR));
            hud(client, 0, "charged copper tank in lava", rows);
            Files.write(Path.of("diving-client.txt"), rows);
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        } finally {
            originalBlocks.forEach((pos, state) -> level.setBlock(pos, state, 2));
            player.setItemSlot(EquipmentSlot.HEAD, startHead);
            player.setItemSlot(EquipmentSlot.CHEST, startChest);
            player.setPos(startPosition);
            gameMode.setLocalMode(startMode);
            ((FluidProbe) player).helmets$sampleFluids();
            AllSynchedDatas.VISUAL_BACKTANK_AIR.set(player, startVisualAir);
        }
    }

    private static void hud(Minecraft client, int expectedAir, String label, List<String> rows) {
        RemainingAirOverlay.update(client.player, client.level);
        int air = AllSynchedDatas.VISUAL_BACKTANK_AIR.get(client.player);
        require(air == expectedAir, "Wrong backtank HUD air for " + label + ": " + air);
        var state = new GuiRenderState();
        RemainingAirOverlay.render(client, new GuiGraphicsExtractor(client, state, 0, 0));
        var submissions = new ArrayList<String>();
        state.forEachItem(item -> submissions.add("tank"));
        state.forEachText(text -> submissions.add("time"));
        require(submissions.equals(air == 0 ? List.of() : List.of("tank", "time")), "Wrong HUD draw for " + label);
        rows.add(label + ": HUD air=" + air + " draw=" + submissions);
    }

    private static void fog(FogRenderer renderer, Camera camera, Minecraft client, boolean extended, String label, List<String> rows) {
        var fog = renderer.setupFog(camera, 12, DeltaTracker.ZERO, 0, client.level);
        require((fog.environmentalStart == -4 && fog.environmentalEnd == 20) == extended, "Wrong lava fog for " + label);
        rows.add(label + ": lava fog=" + fog.environmentalStart + "/" + fog.environmentalEnd);
    }

    private static final class ImmersedCamera extends Camera {
        void moveToEye(Minecraft client) {
            var player = client.player;
            setPosition(player.getX(), player.getEyeY(), player.getZ());
        }
    }
}
