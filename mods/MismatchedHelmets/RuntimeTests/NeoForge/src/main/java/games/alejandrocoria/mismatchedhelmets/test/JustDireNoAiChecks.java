package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.AbilityMethods;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords.AbilityCooldown;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetAction;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireInputNetwork;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetRecomposer;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;

import static games.alejandrocoria.mismatchedhelmets.test.JustDirePassivesChecks.installed;
import static games.alejandrocoria.mismatchedhelmets.test.JustDirePassivesChecks.setCharge;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class JustDireNoAiChecks {
    private static final Ability NO_AI = Ability.NOAI;
    private static final int HEAD = JustDireInputNetwork.headSlot();
    private static final AbilityCooldown DEBUFF = new AbilityCooldown("debuffremover", 270, false);
    private static final AbilityCooldown STUPEFY = new AbilityCooldown("stupefy", 180, false);
    private static List<Particle> particles;
    private static IntUnaryOperator extract;

    private JustDireNoAiChecks() {
    }

    static void verify(MinecraftServer server) {
        var player = RepairFixtures.player(server);
        // StructureChecks already waits for this chunk's entities before running the fixtures.
        player.setPos(GrindstoneChecks.STATION_CHUNK.getMinBlockX() + 8.5, 160, GrindstoneChecks.STATION_CHUNK.getMinBlockZ() + 8.5);
        compare(player, List.of(), 100_000, 0, 0, false);

        var level = player.level();
        var mobs = List.of(spawn(player, EntityType.PIG, 4, 4), spawn(player, EntityType.COW, .5, 0),
                spawn(player, EntityType.PIG, -1.5, -.5), spawn(player, EntityType.WARDEN, 0, -1.5),
                spawn(player, EntityType.PIG, 7, 0));
        var wall = BlockPos.containing(player.position()).offset(2, 1, 2);
        var block = level.getBlockState(wall);
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        try {
            compare(player, mobs, 99_999, 0, 0, false);
            compare(player, mobs, 100_000, 1, 0, false);
            compare(player, mobs, 250_000, 2, 0, false);
            compare(player, mobs, 300_000, 3, 0, false);
            compare(player, mobs, 300_000, 3, 1, true);
            shortPayment(player, mobs);
            clocks(player);
        } finally {
            mobs.forEach(Mob::discard);
            level.setBlockAndUpdate(wall, block);
        }
    }

    private static void compare(ServerPlayer player, List<Mob> mobs, int charge, int affected, int setting, boolean alreadyDisabled) {
        var source = source();
        var pair = MixedHelmetFactory.createPair(source, new ItemStack(Items.IRON_HELMET));
        Feedback nativeFeedback = null;
        for (var root : List.of(source, pair.primary(), pair.inverse())) {
            var order = nativeOrder(player);
            require(order.size() == (mobs.isEmpty() ? 0 : 3), "No AI fixture did not match the native box and deny tag: " + order);
            mobs.forEach(mob -> mob.setNoAi(alreadyDisabled && order.contains(mob)));
            prepare(player, root, charge, setting);
            var history = MixedHelmetStructure.validData(root).orElse(null);

            boolean nativeRoot = root == source;
            var feedback = capture(() -> {
                if (nativeRoot) {
                    AbilityMethods.noAI(player.level(), player, root);
                } else {
                    require(JustDireHelmetAction.NO_AI.activate(player, HEAD, root) == (charge >= 100_000), "Unexpected mixed No AI admission");
                }
            });
            int wait = charge >= 100_000 ? 2400 : -1;
            require(mobs.stream().allMatch(mob -> mob.isNoAi() == (alreadyDisabled ? order : order.subList(0, affected)).contains(mob)),
                    "No AI affected the wrong set of mobs or restored their AI");
            require(charge(root) == charge - affected * 100_000 && root.getDamageValue() == 0
                            && ToggleableTool.getCooldown(root, NO_AI, false) == wait
                            && clocks(root).containsAll(List.of(DEBUFF, STUPEFY)), "Incorrect live No AI payment or cooldown");
            var expectedSounds = wait < 0 ? List.of() : List.of(
                    new Sound(SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1F, .5F),
                    new Sound(SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 1F, .25F));
            require(feedback.sounds.equals(expectedSounds)
                            && feedback.particles.stream().map(Particle::type).toList().equals(particleTypes(setting == 0 ? affected : 0)),
                    "No AI changed its cast sound or per-mob particle feedback");
            if (nativeRoot) {
                nativeFeedback = feedback;
            } else {
                require(feedback.equals(nativeFeedback) && history.equals(MixedHelmetStructure.validData(root).orElseThrow()),
                        "Mixed No AI differs from native feedback or changed its source history");
                if (wait > 0) {
                    setCharge(root, 300_000);
                    require(!JustDireHelmetAction.NO_AI.activate(player, HEAD, root) && charge(root) == 300_000,
                            "A cooling No AI cast could pay again");
                }
            }
        }
    }

    private static void shortPayment(ServerPlayer player, List<Mob> mobs) {
        var order = nativeOrder(player);
        mobs.forEach(mob -> mob.setNoAi(false));
        var root = MixedHelmetFactory.createPair(source(), new ItemStack(Items.IRON_HELMET)).primary();
        prepare(player, root, 300_000, 0);
        int[] calls = {0};
        extract = amount -> ++calls[0] == 2 ? amount - 1 : amount;
        try {
            var feedback = capture(() -> require(JustDireHelmetAction.NO_AI.activate(player, HEAD, root), "No AI did not admit the cast"));
            require(calls[0] == 2 && charge(root) == 200_000
                            && mobs.stream().allMatch(mob -> mob.isNoAi() == (mob == order.getFirst()))
                            && feedback.particles.stream().map(Particle::type).toList().equals(particleTypes(1)),
                    "A failed No AI debit changed AI, emitted target particles or continued billing");
        } finally {
            extract = null;
        }
    }

    private static void clocks(ServerPlayer player) {
        var first = source();
        var second = source();
        first.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new AbilityCooldown("noai", 1200, false), DEBUFF, STUPEFY));
        second.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new AbilityCooldown("noai", 400, false)));
        var pair = MixedHelmetFactory.createPair(first, second);
        for (var member : List.of(pair.primary(), pair.inverse())) {
            require(ToggleableTool.getCooldown(member, NO_AI, false) == 1200
                            && clocks(member).containsAll(List.of(DEBUFF, STUPEFY)), "No AI inheritance lost a longer wait or another ability's clock");
        }

        var root = pair.inverse();
        root.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new AbilityCooldown("noai", 1, false), DEBUFF, STUPEFY));
        var transformed = MixedHelmetRecomposer.recompose(root, second, first, player.registryAccess());
        require(clocks(transformed).equals(clocks(root)), "No AI recomposition changed the live cooldown records");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.getInventory().setItem(6, root);
        root.getItem().inventoryTick(root, player.level(), player, null);
        require(ToggleableTool.getCooldown(root, NO_AI, false) == 1, "A stored No AI wait advanced");

        var nativeHelmet = source();
        nativeHelmet.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new AbilityCooldown("noai", 1, false)));
        var nativeReady = capture(() -> {
            ToggleableTool.tickCooldowns(player.level(), nativeHelmet, player);
            ToggleableTool.tickCooldowns(player.level(), nativeHelmet, player);
        });
        player.getInventory().setItem(6, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, root);
        ToggleableTool.setSetting(root, "noai", false);
        setCharge(root, 0);
        var mixedReady = capture(() -> {
            root.getItem().inventoryTick(root, player.level(), player, EquipmentSlot.HEAD);
            root.getItem().inventoryTick(root, player.level(), player, EquipmentSlot.HEAD);
        });
        require(mixedReady.equals(nativeReady) && mixedReady.sounds.equals(List.of(new Sound(SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 1F, 1F)))
                        && ToggleableTool.getAnyCooldown(root, NO_AI) == -1
                        && ToggleableTool.getCooldown(root, Ability.DEBUFFREMOVER, false) == 268
                        && ToggleableTool.getCooldown(root, Ability.STUPEFY, false) == 178, "No AI readiness changed the native sound or other clocks");
    }

    private static List<Mob> nativeOrder(ServerPlayer player) {
        return player.level().getEntitiesOfClass(Mob.class, new AABB(player.position(), player.position()).inflate(5), AbilityMethods::isValidNOAIEntity);
    }

    private static Mob spawn(ServerPlayer player, EntityType<? extends Mob> type, double dx, double dz) {
        var mob = type.create(player.level(), EntitySpawnReason.COMMAND);
        require(mob != null, "Could not construct No AI fixture");
        mob.setPos(player.getX() + dx, player.getY(), player.getZ() + dz);
        mob.setNoGravity(true);
        mob.setPersistenceRequired();
        require(player.level().addFreshEntity(mob), "Could not add No AI fixture");
        return mob;
    }

    private static ItemStack source() {
        var helmet = installed("eclipsealloy", NO_AI);
        helmet.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.DEBUFFREMOVER), true);
        helmet.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.STUPEFY), true);
        return helmet;
    }

    private static void prepare(ServerPlayer player, ItemStack root, int charge, int setting) {
        setCharge(root, charge);
        root.set(JustDireDataComponents.ABILITY_COOLDOWNS, new ArrayList<>(List.of(DEBUFF, STUPEFY)));
        ToggleableTool.setCustomSetting(root, "noai", setting);
        player.setItemSlot(EquipmentSlot.HEAD, root);
    }

    private static List<AbilityCooldown> clocks(ItemStack root) {
        return root.getOrDefault(JustDireDataComponents.ABILITY_COOLDOWNS, List.of());
    }

    private static int charge(ItemStack stack) {
        return stack.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0);
    }

    public static int probeDebit(int amount) {
        return extract == null ? amount : extract.applyAsInt(amount);
    }

    public static void observeParticle(ParticleOptions type, double x, double y, double z, int count,
                                       double dx, double dy, double dz, double speed) {
        if (particles != null && (type == ParticleTypes.END_ROD || type == ParticleTypes.ENCHANT)) {
            particles.add(new Particle(type, x, y, z, count, dx, dy, dz, speed));
        }
    }

    private static List<ParticleOptions> particleTypes(int targets) {
        var result = new ArrayList<ParticleOptions>();
        for (int i = 0; i < targets; i++) {
            result.add(ParticleTypes.END_ROD);
            result.add(ParticleTypes.ENCHANT);
        }
        return result;
    }

    private static Feedback capture(Runnable run) {
        var sounds = new ArrayList<Sound>();
        Consumer<PlayLevelSoundEvent.AtPosition> listener = event -> {
            var sound = event.getSound();
            if (sound != null) {
                sounds.add(new Sound(sound.value(), event.getSource(), event.getOriginalVolume(), event.getOriginalPitch()));
            }
        };
        particles = new ArrayList<>();
        NeoForge.EVENT_BUS.addListener(listener);
        try {
            run.run();
            return new Feedback(sounds, particles);
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
            particles = null;
        }
    }

    private record Feedback(List<Sound> sounds, List<Particle> particles) {
    }

    private record Sound(SoundEvent event, SoundSource source, float volume, float pitch) {
    }

    private record Particle(ParticleOptions type, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
    }
}
