package games.alejandrocoria.mismatchedhelmets.test;

import com.breakinblocks.neovitae.NeoVitae;
import com.breakinblocks.neovitae.api.soul.AnimaTicket;
import com.breakinblocks.neovitae.common.block.BlockRitualStone;
import com.breakinblocks.neovitae.common.block.NVBlocks;
import com.breakinblocks.neovitae.common.blockentity.MasterRitualStoneBlockEntity;
import com.breakinblocks.neovitae.common.datacomponent.NVDataComponents;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.common.item.NVItems;
import com.breakinblocks.neovitae.common.item.soul.HellforgedHelper;
import com.breakinblocks.neovitae.common.tag.NVTags;
import com.breakinblocks.neovitae.ritual.NVRituals;
import com.breakinblocks.neovitae.ritual.Ritual;
import com.breakinblocks.neovitae.ritual.RitualLayouts;
import com.breakinblocks.neovitae.spiritus.SpiritusHelper;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import games.alejandrocoria.mismatchedhelmets.component.ComponentRuleSet;
import games.alejandrocoria.mismatchedhelmets.component.ComponentRules;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetRecomposer;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRules;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.composition.ComponentPolicy;
import games.alejandrocoria.mismatchedthings.api.composition.ComponentRule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

import static games.alejandrocoria.mismatchedhelmets.test.NeoVitaeHelmetInfusionChecks.pair;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class NeoVitaeHelmetHellforgedChecks {
    private static final BlockPos MASTER = new BlockPos(48, 80, 0);
    private static final Identifier MARKER = Identifier.fromNamespaceAndPath("neovitae", "hellforged");
    private static final List<Holder<Attribute>> ATTRIBUTES = List.of(Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS,
            Attributes.KNOCKBACK_RESISTANCE);
    private static ItemEntity witness;
    private static int started;

    private NeoVitaeHelmetHellforgedChecks() {
    }

    static boolean ready(MinecraftServer server) {
        var level = server.overworld();
        if (witness == null) {
            // Native rituals look up ticking item entities in the level, which can lag chunk creation.
            var player = FakePlayerFactory.getMinecraft(level);
            player.setPos(MASTER.getX() + .5, 81, .5);
            level.addNewPlayer(player);
            witness = new ItemEntity(level, MASTER.getX() + .5, 81.25, .5, new ItemStack(Items.STONE));
            require(level.addFreshEntity(witness), "Could not add the ritual chunk readiness witness");
            started = server.getTickCount();
        }

        require(server.getTickCount() < started + 200, "The Hellforging chunk never exposed its item entities");
        if (!level.getEntitiesOfClass(ItemEntity.class, new AABB(MASTER).inflate(3)).contains(witness)) {
            return false;
        }
        witness.discard();
        return true;
    }

    static void verify(MinecraftServer server) {
        var player = FakePlayerFactory.getMinecraft(server.overworld());
        player.setGameMode(GameType.SURVIVAL);
        var sentient = NeoVitaeHelmetChecks.item("sentient_helmet");
        var diamond = new ItemStack(Items.DIAMOND_HELMET);
        var forged = ritual(player, sentient, true);
        close(total(forged, Attributes.ARMOR) - total(sentient, Attributes.ARMOR),
                NeoVitae.SERVER_CONFIG.HELLFORGED_ARMOR_HELMET.get(), "Native HEAD bonus");
        require(forged.has(DataComponents.DAMAGE_RESISTANT), "Native fire protection control failed");

        for (var partner : List.of(diamond, forged)) {
            for (var output : pair(player, forged, partner)) {
                require(Boolean.TRUE.equals(output.get(NVDataComponents.HELLFORGED))
                                && HellforgedHelper.readiness(output) == HellforgedHelper.Readiness.ALREADY_HELLFORGED,
                        "Inherited Hellforging was not shared across the pair");
                require(output.has(DataComponents.DAMAGE_RESISTANT) == partner.has(DataComponents.DAMAGE_RESISTANT),
                        "Mixing changed the damage resistance intersection");
                for (var attribute : ATTRIBUTES) {
                    close(total(output, attribute), (total(forged, attribute) + total(partner, attribute)) / 2,
                            "Inherited HEAD bonus was lost or applied twice");
                }
            }
        }
        for (var root : pair(player, sentient, diamond)) {
            root.set(NVDataComponents.SPIRITUS_MAX, 128D);
            SpiritusHelper.setSpiritus(root, SpiritusType.RAW, 37.25);
            root.set(NVDataComponents.BLOOD_MENDING, true);
            root.setDamageValue(19);
            var result = ritual(player, root, true);
            var expected = root.copy();
            expected.set(NVDataComponents.HELLFORGED, true);
            expected.set(DataComponents.DAMAGE_RESISTANT, forged.get(DataComponents.DAMAGE_RESISTANT));
            require(ItemStack.matches(expected, result), "Direct Hellforging modified unrelated live state");
            var recomposed = recompose(server, result);
            // The reverse orientation can rebuild the same repair ingredient union in a different order.
            var repairable = recomposed.get(DataComponents.REPAIRABLE);
            require(repairable.items().stream().collect(Collectors.toSet())
                            .equals(result.get(DataComponents.REPAIRABLE).items().stream().collect(Collectors.toSet())),
                    "Recomposition changed accepted repair items");
            expected.set(DataComponents.REPAIRABLE, repairable);
            require(ItemStack.matches(expected, recomposed), "Recomposition changed a directly Hellforged helmet");
            var saved = encode(server, recomposed);
            var restored = encodedCopy(server, recomposed);
            require(saved.equals(encode(server, restored)), "Serialization changed a directly Hellforged helmet");
            for (var attribute : ATTRIBUTES) {
                double nativeBonus = total(forged, attribute) - total(sentient, attribute);
                close(total(restored, attribute) - total(root, attribute), nativeBonus, "Direct ritual did not grant the full HEAD bonus");
            }
        }
        verifyLegacy(server, player, forged, diamond);

        var ordinary = pair(player, diamond, new ItemStack(Items.IRON_HELMET)).getFirst();
        require(HellforgedHelper.readiness(ordinary) == HellforgedHelper.Readiness.NOT_HELLFORGEABLE,
                "An unrelated mixed helmet qualified for Hellforging");
    }

    private static void verifyLegacy(MinecraftServer server, ServerPlayer player, ItemStack forged, ItemStack plain) {
        var original = CompositionRuleState.server();
        ItemStack oldInverse;
        try {
            var current = original.components();
            var declarations = new LinkedHashMap<>(current.declarations());
            declarations.put(MARKER, ComponentRule.of(ComponentPolicy.OWNER));
            CompositionRuleState.installServer(new CompositionRules(original.attributes(),
                    new ComponentRules(current.durability(), current.repairCost(), new ComponentRuleSet(declarations))));
            oldInverse = pair(player, forged, plain).getLast();
            require(!oldInverse.has(NVDataComponents.HELLFORGED) && !HellforgedHelper.isHellforged(oldInverse)
                            && !oldInverse.is(NVTags.Items.HELLFORGEABLE),
                    "An explicit OWNER rule was overridden or admitted a second paid operation");
        } finally {
            CompositionRuleState.installServer(original);
        }

        var old = encodedCopy(server, oldInverse);
        var recomposed = recompose(server, old);
        require(HellforgedHelper.readiness(old) == HellforgedHelper.Readiness.ALREADY_HELLFORGED
                        && HellforgedHelper.isHellforged(recomposed) && !recomposed.has(NVDataComponents.HELLFORGED)
                        && encode(server, oldInverse).equals(encode(server, old)),
                "The shared rule did not recognize the old inverse without writing a marker");
        require(ItemStack.matches(old, ritual(player, old, false)), "The native ritual charged for an already forged inverse");
        old.set(NVDataComponents.HELLFORGED, false);
        require(!HellforgedHelper.isHellforged(old) && !old.is(NVTags.Items.HELLFORGEABLE),
                "The inherited reader overrode an explicit live false marker");
    }

    private static ItemStack ritual(ServerPlayer player, ItemStack input, boolean eligible) {
        var level = player.level();
        var ritual = NVRituals.HELLFORGING.get();
        level.setBlockAndUpdate(MASTER, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(MASTER, NVBlocks.MASTER_RITUAL_STONE.block().get().defaultBlockState());
        for (var component : RitualLayouts.get(level, ritual)) {
            var block = BuiltInRegistries.BLOCK.stream().filter(candidate -> candidate instanceof BlockRitualStone stone
                    && stone.getRuneType() == component.runeType()).findFirst().orElseThrow();
            level.setBlockAndUpdate(component.getBlockPos(MASTER), block.defaultBlockState());
        }
        var master = (MasterRitualStoneBlockEntity) level.getBlockEntity(MASTER);
        require(master != null && master.checkStructure(ritual), "Actual Hellforging layout did not validate");
        var network = AnimaHelper.getAnima(player);
        network.set(AnimaTicket.create(2_000_000), 2_000_000);
        int balance = network.getCurrentEV();
        require(master.activateRitual(ritual, player, 2) && balance - network.getCurrentEV() == ritual.getActivationCost(),
                "Actual Hellforging activation or its payment failed");

        var target = new ItemEntity(level, MASTER.getX() + .5, 81.25, .5, input.copy());
        var gem = new ItemEntity(level, MASTER.getX() + 1, 81.25, .5, new ItemStack(NVItems.PRISMATIC_SPIRITUS_GEM.get(), 2));
        var metal = new ItemEntity(level, MASTER.getX() + 1.5, 81.25, .5, new ItemStack(NVItems.HELLFORGED_INGOT.get(), 2));
        require(level.addFreshEntity(target) && level.addFreshEntity(gem) && level.addFreshEntity(metal),
                "Could not add the actual Hellforging drops");
        try {
            int before = network.getCurrentEV();
            var active = master.getCurrentRitual();
            active.performRitual(master);
            var result = target.getItem().copy();
            int remaining = eligible ? 1 : 2;
            require(HellforgedHelper.isHellforged(result) && before - network.getCurrentEV() == (eligible ? active.getRefreshCost() : 0)
                            && gem.getItem().getCount() == remaining && metal.getItem().getCount() == remaining,
                    "Actual Hellforging lost its result or debited the wrong EV/reagents");
            int after = network.getCurrentEV();
            active.performRitual(master);
            require(ItemStack.matches(result, target.getItem()) && network.getCurrentEV() == after
                            && gem.getItem().getCount() == remaining && metal.getItem().getCount() == remaining,
                    "Repeating the ritual charged or changed an already Hellforged helmet");
            return result;
        } finally {
            target.discard();
            gem.discard();
            metal.discard();
            master.stopRitual(Ritual.BreakType.DEACTIVATE);
        }
    }

    private static ItemStack recompose(MinecraftServer server, ItemStack root) {
        var sources = MixedHelmetStructure.validData(root).orElseThrow();
        return MixedHelmetRecomposer.recompose(root, sources.left().source(), sources.right().source(), server.registryAccess());
    }

    private static ItemStack encodedCopy(MinecraftServer server, ItemStack root) {
        var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        return ItemStack.CODEC.parse(ops, encode(server, root)).getOrThrow();
    }

    private static Tag encode(MinecraftServer server, ItemStack root) {
        var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        return ItemStack.CODEC.encodeStart(ops, root).getOrThrow();
    }

    private static double total(ItemStack stack, Holder<Attribute> attribute) {
        return stack.getAttributeModifiers().modifiers().stream()
                .filter(entry -> entry.attribute().equals(attribute) && entry.slot().test(EquipmentSlot.HEAD))
                .mapToDouble(entry -> entry.modifier().amount()).sum();
    }

    private static void close(double actual, double expected, String message) {
        require(Math.abs(actual - expected) < 1.0E-9, message + " (" + actual + " vs " + expected + ")");
    }
}
