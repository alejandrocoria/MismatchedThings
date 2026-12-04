package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetRecomposer;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import games.alejandrocoria.mismatchedthings.api.WorkbenchResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import quek.undergarden.block.entity.InfuserBlockEntity;
import quek.undergarden.component.RogdoriumInfusion;
import quek.undergarden.component.UndergardenData;
import quek.undergarden.inventory.InfuserMenu;
import quek.undergarden.recipe.InfuserInput;
import quek.undergarden.recipe.InfusingRecipe;
import quek.undergarden.registry.UGAttachments;
import quek.undergarden.registry.UGDataComponents;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class RogdoriumHelmetChecks {
    private static final BlockPos INFUSER = new BlockPos(5, 4, 0);
    private static boolean ran;

    private RogdoriumHelmetChecks() {
    }

    static void tick(MinecraftServer server) {
        if (!server.isDedicatedServer() || ran) {
            return;
        }
        ran = true;
        try {
            verify(server);
            Files.writeString(Path.of("structure.ok"), "Rogdorium composition, payment, native HEAD spending and state passed\n");
        } catch (IOException failure) {
            throw new IllegalStateException("Could not record Rogdorium checks", failure);
        } finally {
            server.halt(false);
        }
    }

    private static void verify(MinecraftServer server) {
        var level = server.overworld();
        var player = FakePlayerFactory.getMinecraft(level);
        player.connection.markClientLoaded();
        var iron = new ItemStack(Items.IRON_HELMET);
        var diamond = new ItemStack(Items.DIAMOND_HELMET);
        var nativeCharged = infuse(level, player, iron, 2);
        var helmets = pair(level, nativeCharged, diamond);
        var otherCharged = diamond.copy();
        charge(otherCharged, 301, 4800);
        var twoCharged = pair(level, nativeCharged, otherCharged);
        for (var root : List.of(twoCharged.primary(), twoCharged.inverse())) {
            require(infusion(root).equals(new RogdoriumInfusion(750, 4800)), "Both charged sources lost amount or capacity");
        }

        var well = (InfusingRecipe) server.getRecipeManager().getRecipes().stream()
                .filter(entry -> entry.id().identifier().equals(Identifier.parse("undergarden:armor_infusing")))
                .findFirst().orElseThrow().value();
        var bare = new ItemStack(BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID));
        require(!well.matches(new InfuserInput(bare, InfusingRecipe.SlotType.ROGDORIUM), level),
                "Bare mixed helmet qualified for infusion");
        var uncharged = pair(level, iron, diamond).primary();
        require(!uncharged.has(UGDataComponents.ROGDORIUM_INFUSION), "Ordinary mixing invented an infusion component");
        infuse(level, player, uncharged, 1);

        lethalBiome(level);
        for (var root : List.of(helmets.primary(), helmets.inverse())) {
            require(infusion(root).equals(new RogdoriumInfusion(600, 3600)), "Infused source only charged one output");
            var paid = infuse(level, player, root, 1);
            verifySpending(player, nativeCharged, paid);
            var data = MixedHelmetStructure.validData(paid).orElseThrow();
            var left = data.left().source();
            var right = data.right().source();
            charge(left, 3200, 3600);
            require(infusion(MixedHelmetRecomposer.recompose(paid, left, right, level.registryAccess())).equals(infusion(paid)),
                    "Transformed source restored charge over live root");
            paid.remove(UGDataComponents.ROGDORIUM_INFUSION);
            require(!MixedHelmetRecomposer.recompose(paid, left, right, level.registryAccess()).has(UGDataComponents.ROGDORIUM_INFUSION),
                    "Recomposition revived explicitly removed charge");
        }

        if (ModList.get().isLoaded("mismatchedboots") && ModList.get().isLoaded("mismatchedleggings")) {
            infuse(level, player, pair(level, new ItemStack(Items.IRON_BOOTS), new ItemStack(Items.DIAMOND_BOOTS)).primary(), 1);
            infuse(level, player, pair(level, new ItemStack(Items.IRON_LEGGINGS), new ItemStack(Items.DIAMOND_LEGGINGS)).primary(), 1);
        }
    }

    private static WorkbenchResult pair(ServerLevel level, ItemStack first, ItemStack second) {
        var input = new WorkbenchInput(first, second);
        var recipe = level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input, level).orElseThrow();
        var pair = recipe.value().assemblePair(input, level.registryAccess());
        require(pair.isComplete(), "Workbench rejected an infusion fixture pair");
        return pair;
    }

    private static ItemStack infuse(ServerLevel level, FakePlayer player, ItemStack input, int fuel) {
        var block = BuiltInRegistries.BLOCK.getValue(Identifier.parse("undergarden:infuser"));
        level.removeBlock(INFUSER, false);
        level.setBlockAndUpdate(INFUSER, block.defaultBlockState());
        var machine = (InfuserBlockEntity) level.getBlockEntity(INFUSER);
        var menu = new InfuserMenu(0, player.getInventory(), machine, new SimpleContainerData(2));
        player.getInventory().clearContent();
        player.getInventory().setItem(9, input.copy());
        menu.quickMoveStack(player, 4);
        require(ItemStack.matches(machine.getItem(0), input), "Infuser quick-move declined " + input);

        var ingot = BuiltInRegistries.ITEM.getOptional(Identifier.parse("undergarden:rogdorium")).orElseThrow();
        machine.setItem(2, new ItemStack(ingot, fuel));
        for (int tick = 0; tick < 500 && machine.getItem(3).isEmpty(); tick++) {
            InfuserBlockEntity.serverTick(level, INFUSER, level.getBlockState(INFUSER), machine);
        }
        int expectedCharge = Math.min(3600, infusion(input).infusionAmount() + fuel * 600);
        var expected = input.copy();
        charge(expected, expectedCharge, 3600);
        require(ItemStack.matches(expected, machine.getItem(3)) && machine.getItem(0).isEmpty() && machine.getItem(2).isEmpty(),
                "Infuser paid result changed item data or did not consume its fuel");
        menu.quickMoveStack(player, 3);
        require(machine.getItem(3).isEmpty() && player.getInventory().contains(stack -> ItemStack.matches(stack, expected)),
                "Infuser output extraction lost paid result");
        return expected;
    }

    private static void lethalBiome(ServerLevel level) {
        var key = ResourceKey.create(Registries.BIOME, Identifier.parse("undergarden:depths"));
        var biome = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key);
        var sampler = level.getChunkSource().randomState().sampler();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                level.getChunk(x, z).fillBiomesFromNoise((qx, qy, qz, climate) -> biome, sampler);
            }
        }
    }

    private static void verifySpending(FakePlayer player, ItemStack nativeSource, ItemStack root) {
        player.setPos(.5, 4, .5);
        var nativeControl = nativeSource.copy();
        nativeControl.set(UGDataComponents.ROGDORIUM_INFUSION, infusion(root));
        var history = MixedHelmetStructure.validData(root);
        int before = infusion(root).infusionAmount();
        var nativeInfection = tickInfection(player, nativeControl);
        var mixedInfection = tickInfection(player, root);
        require(infusion(nativeControl).infusionAmount() < before && infusion(root).equals(infusion(nativeControl))
                        && Math.abs(mixedInfection - nativeInfection) < .0001
                        && history.equals(MixedHelmetStructure.validData(root)),
                "Native HEAD spending or infection diverged for the mixed helmet");
    }

    private static float tickInfection(FakePlayer player, ItemStack helmet) {
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        player.setData(UGAttachments.UNDERGARDEN_DATA, new UndergardenData(0, 0, true));
        player.tickCount = 20;
        NeoForge.EVENT_BUS.post(new EntityTickEvent.Pre(player));
        return player.getData(UGAttachments.UNDERGARDEN_DATA).uthericInfection();
    }

    static RogdoriumInfusion infusion(ItemStack stack) {
        return stack.getOrDefault(UGDataComponents.ROGDORIUM_INFUSION, RogdoriumInfusion.DEFAULT);
    }

    static void charge(ItemStack stack, int amount, int capacity) {
        stack.set(UGDataComponents.ROGDORIUM_INFUSION, new RogdoriumInfusion(amount, capacity));
    }
}
