package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class AquacultureHelmetChecks {
    private AquacultureHelmetChecks() {
    }

    static void verify(MinecraftServer server) {
        var level = server.overworld();
        level.getChunk(0, 0);
        for (var pos : BlockPos.betweenClosed(0, 79, 0, 4, 84, 4)) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
        }
        for (var pos : BlockPos.betweenClosed(6, 79, 0, 10, 80, 4)) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
        }
        var helmet = nativeItem("neptunium_helmet");
        var iron = new ItemStack(Items.IRON_HELMET);
        require(helmet.is(ItemTags.HEAD_ARMOR) && helmet.is(ItemTags.TRIMMABLE_ARMOR), "Native helmet tags missing");
        expect(server, helmet, true, false);
        var helmets = pair(server, helmet, iron);
        for (var root : helmets) {
            expect(server, root, true, false);
            expect(server, root, true, true);
        }
        expect(server, iron, false, true);
        var invalid = helmets.getFirst().copy();
        invalid.remove(DataComponents.EQUIPPABLE);
        require(MixedHelmetStructure.validData(invalid).isEmpty(), "Malformed control is valid");
        expect(server, invalid, false, false);
        var held = RepairFixtures.player(server);
        held.setItemSlot(EquipmentSlot.MAINHAND, helmets.getFirst());
        tickAt(held, 2.5, 3);
        require(!held.hasEffect(MobEffects.NIGHT_VISION), "Held mixed helmet refreshed Night Vision");

        var foreign = RepairFixtures.player(server);
        foreign.setNoGravity(true);
        foreign.setItemSlot(EquipmentSlot.HEAD, helmets.getFirst());
        foreign.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 200, 1));
        tickAt(foreign, 2.5, 3);
        var potion = foreign.getEffect(MobEffects.NIGHT_VISION);
        require(foreign.isNoGravity() && potion != null && potion.getAmplifier() == 1 && potion.getDuration() > 20,
                "Local helmet tick changed NoGravity or replaced a stronger potion");
        verifyMixedSiblings(server, helmets.getLast());
    }

    private static void expect(MinecraftServer server, ItemStack head, boolean nightVision, boolean otherNativePieces) {
        var player = RepairFixtures.player(server);
        var original = head.copy();
        player.setItemSlot(EquipmentSlot.HEAD, head);
        if (otherNativePieces) {
            player.setItemSlot(EquipmentSlot.CHEST, nativeItem("neptunium_chestplate"));
            player.setItemSlot(EquipmentSlot.LEGS, nativeItem("neptunium_leggings"));
            player.getInventory().setItem(10, nativeItem("neptunium_boots"));
        }
        tickAt(player, 8.5, 3);
        require(player.isInWater() && !player.isEyeInFluid(FluidTags.WATER) && !player.hasEffect(MobEffects.NIGHT_VISION),
                "Shallow water fixture or eye gate differs from native");
        tickAt(player, 2.5, 4);
        require(player.isEyeInFluid(FluidTags.WATER), "Fixture eyes are dry");
        var effect = player.getEffect(MobEffects.NIGHT_VISION);
        require((effect != null) == nightVision, "Wrong Night Vision result for " + head);
        if (nightVision) {
            require(effect.getAmplifier() == 0 && effect.getDuration() == 20 && !effect.isAmbient()
                            && !effect.isVisible() && !effect.showIcon(), "Native effect presentation or duration changed");
        }
        require(player.hasEffect(MobEffects.WATER_BREATHING) == otherNativePieces
                        && player.isNoGravity() == otherNativePieces, "Another native piece's effects changed");
        tickAt(player, 13.5, 21);
        require(!player.hasEffect(MobEffects.NIGHT_VISION), "Night Vision did not expire after surfacing");
        if (nightVision) {
            tickAt(player, 2.5, 2);
            require(player.hasEffect(MobEffects.NIGHT_VISION), "Returning underwater failed to refresh Night Vision");
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            tickAt(player, 2.5, 21);
            require(!player.hasEffect(MobEffects.NIGHT_VISION), "Night Vision did not expire after unequipping");
        }
        require(ItemStack.matches(original, head), "Helmet tick changed the input stack");
    }

    private static void verifyMixedSiblings(MinecraftServer server, ItemStack head) {
        var player = RepairFixtures.player(server);
        var legs = pair(server, nativeItem("neptunium_leggings"), new ItemStack(Items.IRON_LEGGINGS)).getFirst();
        var feet = pair(server, nativeItem("neptunium_boots"), new ItemStack(Items.IRON_BOOTS)).getLast();
        player.setItemSlot(EquipmentSlot.HEAD, head);
        player.setItemSlot(EquipmentSlot.LEGS, legs);
        player.setItemSlot(EquipmentSlot.FEET, feet);
        tickAt(player, 2.5, 4);
        require(player.hasEffect(MobEffects.NIGHT_VISION) && !player.hasEffect(MobEffects.WATER_BREATHING)
                        && player.getGravity() == 0 && !player.isNoGravity(),
                "Mixed helmet and mixed leggings did not activate independently of native armor");
    }

    private static List<ItemStack> pair(MinecraftServer server, ItemStack first, ItemStack second) {
        var level = server.overworld();
        var input = new WorkbenchInput(first, second);
        var recipe = level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input, level).orElseThrow();
        var pair = recipe.value().assemblePair(input, level.registryAccess());
        require(pair.isComplete(), "The workbench declined a Neptunium mix for " + first);
        return List.of(pair.primary(), pair.inverse());
    }

    @SuppressWarnings("deprecation")
    private static void tickAt(ServerPlayer player, double x, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            player.setPos(x, 80, 2.5);
            player.setDeltaMovement(Vec3.ZERO);
            player.doTick();
        }
    }

    static ItemStack nativeItem(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("aquaculture", path)).orElseThrow());
    }
}
