package games.alejandrocoria.mismatchedhelmets.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;

import static games.alejandrocoria.mismatchedhelmets.test.IceAndFireHelmetFixtures.familyInstalled;
import static games.alejandrocoria.mismatchedhelmets.test.IceAndFireHelmetFixtures.item;
import static games.alejandrocoria.mismatchedhelmets.test.IceAndFireHelmetFixtures.mixed;
import static games.alejandrocoria.mismatchedhelmets.test.IceAndFireHelmetFixtures.option;
import static games.alejandrocoria.mismatchedhelmets.test.IceAndFireHelmetFixtures.pair;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class IceAndFireHelmetTideChecks {
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static int scenarios;

    private IceAndFireHelmetTideChecks() {
    }

    static void verify(MinecraftServer server) {
        try {
            compareTide(server);
            Files.writeString(Path.of("ice-and-fire-helmet-tide.txt"), "Ice and Fire native Tide scenarios passed: " + scenarios + "\n");
        } catch (Exception failure) {
            throw new IllegalStateException("Ice and Fire helmet Tide checks failed", failure);
        }
    }

    private static void compareTide(MinecraftServer server) throws ReflectiveOperationException {
        var level = server.overworld();
        level.getChunk(0, 0);
        for (var pos : BlockPos.betweenClosed(0, 79, 0, 4, 84, 4)) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
        }

        var blue = item("tide_blue_helmet");
        var green = item("tide_green_helmet");
        var iron = new ItemStack(Items.IRON_HELMET);
        var nativeSolo = tide(server, 0, true, blue);
        for (var head : pair(server, green, iron)) {
            require(tide(server, 0, true, head).equals(nativeSolo), "Mixed Tide helmet differs from an original alone");
        }

        var dualSource = pair(server, green, blue);
        for (var head : dualSource) {
            require(tide(server, 0, true, head).equals(nativeSolo), "Two Tide sources changed the contribution of one helmet");
        }

        if (familyInstalled()) {
            var nativeThree = tide(server, 2, true, blue, ItemStack.EMPTY, item("tide_red_leggings"), item("tide_purple_boots"));
            var legs = mixed(server, "tide_red_leggings", new ItemStack(Items.IRON_LEGGINGS));
            var feet = mixed(server, "tide_purple_boots", new ItemStack(Items.IRON_BOOTS));
            require(tide(server, 2, true, blue, ItemStack.EMPTY, legs, feet).equals(nativeThree),
                    "Original Tide helmet differs with mixed siblings");
            for (var head : dualSource) {
                require(tide(server, 2, true, head, ItemStack.EMPTY, legs, feet).equals(nativeThree),
                        "Three mixed Tide pieces differ from three originals");
            }
        }

        var head = mixed(server, "tide_red_helmet", iron);
        var malformed = head.copy();
        malformed.remove(DataComponents.EQUIPPABLE);
        tide(server, -1, false, malformed);
        var held = RepairFixtures.player(server);
        held.setItemSlot(EquipmentSlot.MAINHAND, head);
        step(held, true, 4);
        require(!held.hasEffect(MobEffects.WATER_BREATHING) && !held.hasEffect(MobEffects.STRENGTH), "Held Tide helmet activated");
        scenarios++;

        var toggle = option("tideGuardianEffects");
        var write = toggle.getClass().getMethod("setValue", Object.class);
        var prior = toggle.getClass().getMethod("getValue").invoke(toggle);
        try {
            write.invoke(toggle, false);
            require(tide(server, -1, false, head).equals(tide(server, -1, false, blue)),
                    "Mixed Tide helmet ignored the native effects toggle");
        } finally {
            write.invoke(toggle, prior);
        }
    }

    private static Effects tide(MinecraftServer server, int strength, boolean waterBreathing, ItemStack... armor) {
        var player = RepairFixtures.player(server);
        for (int index = 0; index < armor.length; index++) {
            player.setItemSlot(ARMOR_SLOTS[index], armor[index].copy());
        }

        step(player, false, 4);
        var dryBreathing = player.getEffect(MobEffects.WATER_BREATHING);
        require((dryBreathing != null) == waterBreathing && !player.hasEffect(MobEffects.STRENGTH), "Dry Tide mismatch");
        var dry = copyEffect(dryBreathing);

        step(player, true, 4);
        var wetBreathing = player.getEffect(MobEffects.WATER_BREATHING);
        var wetStrength = player.getEffect(MobEffects.STRENGTH);
        require((wetBreathing != null) == waterBreathing && (wetStrength == null ? -1 : wetStrength.getAmplifier()) == strength,
                "Wet Tide mismatch, expected amplifier=" + strength + ", found=" + wetStrength);
        var effects = new Effects(dry, copyEffect(wetBreathing), copyEffect(wetStrength));

        step(player, false, 55);
        require(player.hasEffect(MobEffects.WATER_BREATHING) == waterBreathing && !player.hasEffect(MobEffects.STRENGTH),
                "Tide strength did not expire naturally on drying");
        for (int index = 0; index < armor.length; index++) {
            require(ItemStack.matches(armor[index], player.getItemBySlot(ARMOR_SLOTS[index])), "Tide changed equipped armor");
            player.setItemSlot(ARMOR_SLOTS[index], ItemStack.EMPTY);
        }

        step(player, false, 55);
        require(!player.hasEffect(MobEffects.WATER_BREATHING), "Water Breathing did not expire after unequip");
        scenarios++;
        return effects;
    }

    private static MobEffectInstance copyEffect(MobEffectInstance effect) {
        return effect == null ? null : new MobEffectInstance(effect);
    }

    private static void step(ServerPlayer player, boolean wet, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            player.setPos(wet ? 2.5 : 12.5, 80, wet ? 2.5 : 12.5);
            player.setDeltaMovement(Vec3.ZERO);
            player.setAirSupply(300);
            player.doTick();
        }
        require(player.isInWaterOrRain() == wet, "Invalid Tide wet/dry fixture");
    }

    private record Effects(MobEffectInstance dryBreathing, MobEffectInstance wetBreathing, MobEffectInstance wetStrength) {
    }
}
