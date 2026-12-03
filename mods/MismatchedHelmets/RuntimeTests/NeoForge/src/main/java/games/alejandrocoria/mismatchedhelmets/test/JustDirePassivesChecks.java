package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.setup.Config;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

import java.util.List;
import java.util.function.Consumer;

import static games.alejandrocoria.mismatchedhelmets.test.JustDireSettingsChecks.nativeStack;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class JustDirePassivesChecks {
    private JustDirePassivesChecks() {
    }

    static void verify(MinecraftServer server) {
        mindFog(server);
        waterBreathing(server);
    }

    private static void mindFog(MinecraftServer server) {
        var player = RepairFixtures.player(server);
        player.setPos(0.5, 80, 0.5);
        var level = player.level();
        Mob mob = EntityType.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        require(mob != null, "Missing native target fixture");
        mob.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(20);

        var tiers = List.of("ferricore", "blazegold", "celestigem", "eclipsealloy");
        for (int index = 0; index < tiers.size(); index++) {
            var nativeHelmet = installed(tiers.get(index), Ability.MINDFOG);
            double boundary = 20.0 / (index + 2);
            for (var stack : includingNative(nativeHelmet)) {
                setCharge(stack, 50);
                player.setItemSlot(EquipmentSlot.HEAD, stack);
                var unchanged = stack.copy();
                target(mob, player, boundary - 0.05, true);
                target(mob, player, boundary + 0.05, false);
                require(ItemStack.matches(unchanged, stack), "Mind Fog spent FE or changed helmet state");
            }
        }

        var pair = MixedHelmetFactory.createPair(installed("ferricore", Ability.MINDFOG), nativeStack("eclipsealloy_helmet"));
        for (var mixed : List.of(pair.primary(), pair.inverse())) {
            setCharge(mixed, 49);
            player.setItemSlot(EquipmentSlot.HEAD, mixed);
            target(mob, player, 6, true);
            setCharge(mixed, 50);
            target(mob, player, 6, false);
            ToggleableTool.setSetting(mixed, "mindfog", false);
            target(mob, player, 6, true);
            ToggleableTool.setSetting(mixed, "mindfog", true);
            mixed.set(JustDireDataComponents.TOOL_ENABLED, false);
            target(mob, player, 6, true);
            mixed.remove(JustDireDataComponents.TOOL_ENABLED);
            var config = Config.AVAILABLE_ABILITY_MAP.get(Ability.MINDFOG);
            boolean previous = config.get();
            try {
                config.set(false);
                target(mob, player, 6, true);
            } finally {
                config.set(previous);
            }
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            player.setItemSlot(EquipmentSlot.MAINHAND, mixed);
            target(mob, player, 6, true);
        }
    }

    private static void target(Mob mob, ServerPlayer player, double distance, boolean acquires) {
        mob.setTarget(null);
        mob.setPos(player.getX() + distance, player.getY(), player.getZ());
        mob.setTarget(player);
        require((mob.getTarget() == player) == acquires, "Mind Fog changed native target acquisition at distance " + distance);
    }

    private static void waterBreathing(MinecraftServer server) {
        var player = RepairFixtures.player(server);
        var level = player.level();
        level.getChunk(0, 0);
        for (var pos : BlockPos.betweenClosed(0, 79, 0, 4, 84, 4)) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
        }
        enterFluid(player, 2.5);
        require(player.isInWater(), "Water Breathing fixture is dry");

        var unbreaking = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING);
        var sounds = new BreathSounds();
        NeoForge.EVENT_BUS.addListener(sounds);
        try {
            for (String tier : List.of("celestigem", "eclipsealloy")) {
                for (var root : includingNative(installed(tier, Ability.WATERBREATHING))) {
                    var history = root.get(HelmetsContent.mixedHelmetDataType());
                    int half = player.getMaxAirSupply() / 2;
                    breath(player, root, EquipmentSlot.HEAD, sounds, half, 1_000, 0, false);
                    breath(player, root, EquipmentSlot.HEAD, sounds, half - 1, 1_000, 500, true);
                    breath(player, root, EquipmentSlot.HEAD, sounds, 0, 200, 200, true);
                    breath(player, root, EquipmentSlot.HEAD, sounds, 0, 0, 0, true);
                    root.enchant(unbreaking, 3);
                    breath(player, root, EquipmentSlot.HEAD, sounds, 0, 1_000, 350, true);
                    player.setGameMode(GameType.CREATIVE);
                    breath(player, root, EquipmentSlot.HEAD, sounds, 0, 1_000, 0, true);
                    player.setGameMode(GameType.SURVIVAL);
                    ToggleableTool.setSetting(root, "waterbreathing", false);
                    breath(player, root, EquipmentSlot.HEAD, sounds, 0, 1_000, 0, false);
                    ToggleableTool.setSetting(root, "waterbreathing", true);
                    breath(player, root, EquipmentSlot.MAINHAND, sounds, 0, 1_000, 0, false);
                    require(history == root.get(HelmetsContent.mixedHelmetDataType()), "Water Breathing changed a source");
                }
            }
            enterFluid(player, 12.5);
            require(!player.isInWater(), "Dry control remains in water");
            for (var root : includingNative(installed("eclipsealloy", Ability.WATERBREATHING))) {
                breath(player, root, EquipmentSlot.HEAD, sounds, 0, 1_000, 0, false);
            }
        } finally {
            NeoForge.EVENT_BUS.unregister(sounds);
        }
    }

    private static void breath(ServerPlayer player, ItemStack root, EquipmentSlot slot, BreathSounds sounds,
                               int air, int charge, int debit, boolean refill) {
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.setItemSlot(slot, root);
        player.setAirSupply(air);
        setCharge(root, charge);
        int damage = root.getDamageValue();
        int before = sounds.count;
        root.getItem().inventoryTick(root, player.level(), player, slot);
        require(player.getAirSupply() == (refill ? player.getMaxAirSupply() : air)
                && sounds.count - before == (refill ? 1 : 0), "Water Breathing air or native sound differs for " + root.getItem());
        require(root.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0) == charge - debit && root.getDamageValue() == damage,
                "Water Breathing did not settle the exact native FE debit for " + root.getItem());
        require(!player.hasEffect(MobEffects.WATER_BREATHING), "Native refill became a potion effect");
    }

    @SuppressWarnings("deprecation")
    private static void enterFluid(ServerPlayer player, double x) {
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        for (int tick = 0; tick < 3; tick++) {
            player.setPos(x, 80, 2.5);
            player.setDeltaMovement(Vec3.ZERO);
            player.doTick();
        }
    }

    static ItemStack installed(String tier, Ability ability) {
        var helmet = nativeStack(tier + "_helmet");
        helmet.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(ability), true);
        return helmet;
    }

    static void setCharge(ItemStack stack, int amount) {
        stack.set(JustDireDataComponents.FORGE_ENERGY, amount);
    }

    private static List<ItemStack> includingNative(ItemStack helmet) {
        var pair = MixedHelmetFactory.createPair(helmet, new ItemStack(Items.IRON_HELMET));
        return List.of(helmet, pair.primary(), pair.inverse());
    }

    private static final class BreathSounds implements Consumer<PlayLevelSoundEvent.AtPosition> {
        private int count;

        @Override
        public void accept(PlayLevelSoundEvent.AtPosition sound) {
            if (sound.getSound() != null && sound.getSound().value().equals(SoundEvents.PLAYER_BREATH)) {
                require(sound.getSource() == SoundSource.PLAYERS && sound.getOriginalVolume() == 0.5F && sound.getOriginalPitch() == 1.0F,
                        "Water Breathing changed native breath sound parameters");
                count++;
            }
        }
    }
}
