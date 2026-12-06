package games.alejandrocoria.mismatchedhelmets.test;

import com.breakinblocks.neovitae.NeoVitae;
import com.breakinblocks.neovitae.api.soul.AnimaTicket;
import com.breakinblocks.neovitae.common.block.NVBlocks;
import com.breakinblocks.neovitae.common.blockentity.HellfireForgeBlockEntity;
import com.breakinblocks.neovitae.common.datacomponent.Binding;
import com.breakinblocks.neovitae.common.datacomponent.NVDataComponents;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.common.event.CommonEventHandler;
import com.breakinblocks.neovitae.common.item.NVItems;
import com.breakinblocks.neovitae.common.recipe.forge.ForgeSpiritusInfusionRecipe;
import com.breakinblocks.neovitae.ritual.types.RitualDeusArmourEvolve;
import com.breakinblocks.neovitae.spiritus.SpiritusHelper;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetRecomposer;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.NeoVitaeHelmetChecks.item;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class NeoVitaeHelmetInfusionChecks {
    private static final BlockPos FORGE = new BlockPos(7, 4, 0);
    private static final ResourceKey<Recipe<?>> INFUSION_RECIPE =
            ResourceKey.create(Registries.RECIPE, Identifier.parse("neovitae:hellfire_forge/spiritus_infusion"));

    private NeoVitaeHelmetInfusionChecks() {
    }

    static void verify(MinecraftServer server) throws ReflectiveOperationException {
        var player = RepairFixtures.player(server);
        var diamond = infuse(server, new ItemStack(Items.DIAMOND_HELMET), "spiritus_gem_petty");
        diamond = mending(server, diamond);
        var iron = infuse(server, new ItemStack(Items.IRON_HELMET), "spiritus_gem_lesser");
        require(SpiritusHelper.fillSpiritus(diamond, SpiritusType.RAW, 31.5, true) == 31.5
                        && SpiritusHelper.fillSpiritus(iron, SpiritusType.RAW, 80, true) == 80,
                "Native sources did not accept the test balances");
        for (var root : pair(player, diamond, new ItemStack(Items.GOLDEN_HELMET))) {
            checkSpiritus(root, 64, 15.75, SpiritusType.RAW);
            require(Boolean.TRUE.equals(root.get(NVDataComponents.BLOOD_MENDING)), "One marked source did not grant Blood Mending to both results");
        }
        for (var root : pair(player, diamond, iron)) {
            checkSpiritus(root, 256, 55.75, SpiritusType.RAW);
        }
        SpiritusHelper.setSpiritus(iron, SpiritusType.RUINA, 80);
        var conflict = pair(player, diamond, iron);
        checkSpiritus(conflict.getFirst(), 256, 31.5, SpiritusType.RAW);
        checkSpiritus(conflict.getLast(), 256, 80, SpiritusType.RUINA);

        var plain = pair(player, new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.IRON_HELMET));
        for (var root : plain) {
            require(!root.has(NVDataComponents.SPIRITUS_MAX) && !root.has(NVDataComponents.BLOOD_MENDING),
                    "Plain inputs created Spiritus or Blood Mending");
            root.setDamageValue(7);
            var marked = mending(server, infuse(server, root, "spiritus_gem_common"));
            verifyRepair(player, marked.copy());
            verifySmithing(server, player, marked);
        }

        var onlyMending = mending(server, new ItemStack(Items.IRON_HELMET));
        for (var root : pair(player, onlyMending, new ItemStack(Items.GOLDEN_HELMET))) {
            require(Boolean.TRUE.equals(root.get(NVDataComponents.BLOOD_MENDING)) && !root.has(NVDataComponents.SPIRITUS_MAX),
                    "Blood Mending inheritance depended on Spiritus");
        }
        verifyRecomposition(server, player, conflict.getFirst(), diamond, iron);
        verifyDeusTargets(player);
    }

    private static ItemStack infuse(MinecraftServer server, ItemStack target, String gemId) {
        var gem = item(gemId);
        var infused = forge(server, List.of(target, gem), 0);
        checkSpiritus(infused, SpiritusHelper.resolveMaxSpiritus(gem), 0, SpiritusType.RAW);
        var expected = target.copy();
        expected.set(NVDataComponents.SPIRITUS_MAX, infused.get(NVDataComponents.SPIRITUS_MAX));
        expected.set(NVDataComponents.SPIRITUS_AMOUNT, 0D);
        expected.set(NVDataComponents.SPIRITUS_TYPE, SpiritusType.RAW);
        require(ItemStack.matches(expected, infused), "Native infusion altered the target's existing data");
        return infused;
    }

    private static ItemStack mending(MinecraftServer server, ItemStack target) {
        var result = forge(server, List.of(target, item("tabula_robur"),
                new ItemStack(Items.LAPIS_LAZULI), new ItemStack(Items.NETHER_WART)), 200);
        var expected = target.copy();
        expected.set(NVDataComponents.BLOOD_MENDING, true);
        require(ItemStack.matches(expected, result), "Native forge changed data beyond the Blood Mending marker");
        return result;
    }

    private static ItemStack forge(MinecraftServer server, List<ItemStack> ingredients, double payment) {
        var level = server.overworld();
        level.removeBlock(FORGE, false);
        var block = NVBlocks.HELLFIRE_FORGE.block().get();
        level.setBlockAndUpdate(FORGE, block.defaultBlockState());
        var forge = (HellfireForgeBlockEntity) level.getBlockEntity(FORGE);
        for (int slot = 0; slot < ingredients.size(); slot++) {
            forge.inv.setStackInSlot(slot, ingredients.get(slot).copy());
        }
        var fuel = item("spiritus_gem_common");
        double charge = SpiritusHelper.resolveMaxSpiritus(fuel);
        require(SpiritusHelper.fillSpiritus(fuel, SpiritusType.RAW, charge, true) == charge, "Could not seed the native Forge fuel");
        forge.inv.setStackInSlot(HellfireForgeBlockEntity.GEM_SLOT, fuel);
        for (int tick = 0; tick <= 100 && forge.inv.getStackInSlot(HellfireForgeBlockEntity.OUTPUT_SLOT).isEmpty(); tick++) {
            HellfireForgeBlockEntity.tick(level, FORGE, level.getBlockState(FORGE), forge);
        }
        var result = forge.inv.getStackInSlot(HellfireForgeBlockEntity.OUTPUT_SLOT).copy();
        require(!result.isEmpty() && SpiritusHelper.getSpiritus(forge.inv.getStackInSlot(HellfireForgeBlockEntity.GEM_SLOT),
                SpiritusType.RAW) == charge - payment, "Native Forge refused the target or debited the wrong fuel");
        for (int slot = 0; slot < 4; slot++) {
            require(forge.inv.getStackInSlot(slot).isEmpty(), "Native Forge did not consume its ingredients");
        }
        if (payment == 0) {
            var recipe = (ForgeSpiritusInfusionRecipe) server.getRecipeManager().byKey(INFUSION_RECIPE).orElseThrow().value();
            forge.inv.setStackInSlot(0, result.copy());
            forge.inv.setStackInSlot(1, ingredients.get(1).copy());
            require(!recipe.matches(forge.getInput(), level), "The native Forge accepted a second infusion");
        }
        for (int slot = 0; slot < HellfireForgeBlockEntity.SLOT_COUNT; slot++) {
            forge.inv.setStackInSlot(slot, ItemStack.EMPTY);
        }
        return result;
    }

    private static void verifyRepair(ServerPlayer player, ItemStack root) {
        var orb = new ItemStack(NVItems.ORB_WEAK.get());
        orb.set(NVDataComponents.BINDING, new Binding(player.getUUID(), player.getGameProfile().name()));
        var network = AnimaHelper.getAnima(player);
        int cost = NeoVitae.SERVER_CONFIG.BLOOD_MENDING_REPAIR_COST.get();
        network.set(AnimaTicket.create(2 * cost), 2 * cost);
        player.getInventory().setItem(9, orb);
        var packed = root.copy();
        player.getInventory().setItem(10, packed);
        player.setItemSlot(EquipmentSlot.HEAD, root);
        player.tickCount = 20;
        CommonEventHandler.onPlayerTickBloodMending(new PlayerTickEvent.Post(player));
        require(root.getDamageValue() == 6 && packed.getDamageValue() == 7 && network.getCurrentEV() == cost,
                "Native Blood Mending did not repair only the worn helmet and pay exact EV");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.getInventory().clearContent();
    }

    private static void verifySmithing(MinecraftServer server, ServerPlayer player, ItemStack root) {
        require(SpiritusHelper.fillSpiritus(root, SpiritusType.RUINA, 23.25, true) == 23.25, "Direct infusion did not accept a native fill");
        require(SpiritusHelper.drainSpiritus(root, SpiritusType.RUINA, 1, true) == 1, "Direct infusion did not accept a native drain");
        int damage = root.getDamageValue();
        var smithing = new SmithingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
        smithing.getSlot(0).set(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
        smithing.getSlot(1).set(root);
        smithing.getSlot(2).set(new ItemStack(Items.NETHERITE_INGOT));
        smithing.createResult();
        var result = smithing.getSlot(3).safeTake(1, 1, player);
        var sources = MixedHelmetStructure.validData(result).orElseThrow();
        require((sources.left().source().is(Items.NETHERITE_HELMET) || sources.right().source().is(Items.NETHERITE_HELMET))
                        && !smithing.getSlot(0).hasItem() && !smithing.getSlot(1).hasItem() && !smithing.getSlot(2).hasItem(),
                "Paid smithing did not upgrade the diamond source");

        var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var restored = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, result).getOrThrow()).getOrThrow();
        checkSpiritus(restored, SpiritusHelper.resolveMaxSpiritus(item("spiritus_gem_common")), 22.25, SpiritusType.RUINA);
        require(Boolean.TRUE.equals(restored.get(NVDataComponents.BLOOD_MENDING)) && restored.getDamageValue() == damage,
                "Smithing and serialization lost the live helmet state");
    }

    private static void verifyRecomposition(MinecraftServer server, ServerPlayer player, ItemStack root,
                                            ItemStack diamond, ItemStack iron) {
        var data = MixedHelmetStructure.validData(root).orElseThrow();
        var refreshed = MixedHelmetRecomposer.recompose(root, iron, data.right().source(), server.registryAccess());
        checkSpiritus(refreshed, 256, 31.5, SpiritusType.RAW);
        require(Boolean.TRUE.equals(refreshed.get(NVDataComponents.BLOOD_MENDING)), "Source replacement cleared live Blood Mending");

        // Represent an old inverse with an uninfused owner and no live Neo Vitae components.
        var legacy = pair(player, new ItemStack(Items.GOLDEN_HELMET), diamond).getFirst();
        legacy.remove(NVDataComponents.SPIRITUS_MAX);
        legacy.remove(NVDataComponents.SPIRITUS_AMOUNT);
        legacy.remove(NVDataComponents.SPIRITUS_TYPE);
        legacy.remove(NVDataComponents.BLOOD_MENDING);
        var legacySources = MixedHelmetStructure.validData(legacy).orElseThrow();
        refreshed = MixedHelmetRecomposer.recompose(legacy, diamond, legacySources.right().source(), server.registryAccess());
        require(!refreshed.has(NVDataComponents.SPIRITUS_MAX) && !refreshed.has(NVDataComponents.SPIRITUS_AMOUNT)
                        && !refreshed.has(NVDataComponents.SPIRITUS_TYPE) && !refreshed.has(NVDataComponents.BLOOD_MENDING),
                "Source replacement reintroduced Neo Vitae state into an existing uninfused helmet");
    }

    private static void verifyDeusTargets(ServerPlayer player) throws ReflectiveOperationException {
        var assign = RitualDeusArmourEvolve.class.getDeclaredMethod("applyBloodMending", Player.class);
        assign.setAccessible(true);
        for (var root : pair(player, item("sentient_helmet"), new ItemStack(Items.DIAMOND_HELMET))) {
            var before = root.copy();
            player.setItemSlot(EquipmentSlot.HEAD, root);
            require((boolean) assign.invoke(null, player), "Deus did not recognize a mixed Sentient helmet");
            before.set(NVDataComponents.BLOOD_MENDING, true);
            require(ItemStack.matches(before, root), "Deus changed data beyond the live Blood Mending marker");
        }
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
    }

    private static List<ItemStack> pair(ServerPlayer player, ItemStack first, ItemStack second) {
        var menu = new WorkbenchMenu(1, player.getInventory());
        menu.getSlot(0).set(first.copy());
        menu.getSlot(1).set(second.copy());
        menu.clicked(2, 0, ContainerInput.PICKUP, player);
        var primary = menu.getCarried();
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(3, 0, ContainerInput.PICKUP, player);
        var inverse = menu.getCarried();
        require(!primary.isEmpty() && !inverse.isEmpty() && !menu.getSlot(0).hasItem() && !menu.getSlot(1).hasItem(),
                "The workbench did not pay for and deliver both orientations");
        return List.of(primary, inverse);
    }

    private static void checkSpiritus(ItemStack stack, double capacity, double amount, SpiritusType type) {
        require(Double.valueOf(capacity).equals(stack.get(NVDataComponents.SPIRITUS_MAX))
                        && Double.valueOf(amount).equals(stack.get(NVDataComponents.SPIRITUS_AMOUNT))
                        && stack.get(NVDataComponents.SPIRITUS_TYPE) == type,
                "Wrong Spiritus state for " + stack + ", expected " + amount + "/" + capacity + " " + type);
    }
}
