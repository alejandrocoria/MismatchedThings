package games.alejandrocoria.helmetsjdtspike;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.PocketGenerator;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.mojang.authlib.GameProfile;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;
import java.util.UUID;

import static games.alejandrocoria.helmetsjdtspike.HelmetsJdtSpike.nativeStack;
import static games.alejandrocoria.helmetsjdtspike.HelmetsJdtSpike.require;

final class ServerChecks {
    private ServerChecks() {
    }

    static void verify(MinecraftServer server) {
        var player = new ServerPlayer(server, server.overworld(), new GameProfile(UUID.randomUUID(), "helmets-jdt"),
                ClientInformation.createDefault());
        new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false));
        player.setGameMode(GameType.SURVIVAL);
        workbench(player);
        installation(player);
        tiers(player);
    }

    private static void workbench(ServerPlayer player) {
        var ferricore = nativeStack("ferricore_helmet");
        var eclipse = nativeStack("eclipsealloy_helmet");
        ferricore.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.MINDFOG), true);
        eclipse.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.STUPEFY), true);
        eclipse.set(JustDireDataComponents.FORGE_ENERGY, 201);
        var menu = new WorkbenchMenu(90, player.getInventory());
        menu.getSlot(0).set(ferricore.copy());
        menu.getSlot(1).set(eclipse.copy());
        var first = menu.getSlot(2).getItem().copy();
        var inverse = menu.getSlot(3).getItem().copy();
        for (var root : List.of(first, inverse)) {
            require(ToggleableTool.hasUpgrade(root, Ability.MINDFOG) && ToggleableTool.hasUpgrade(root, Ability.STUPEFY),
                    "Eligible upgrades were not inherited by both orientations");
            require(energy(root).getCapacityAsLong() == 500_000 && energy(root).getAmountAsLong() == 100,
                    "Initial capacity or charge differs");
        }
        menu.clicked(2, 0, ContainerInput.PICKUP, player);
        first = menu.getCarried();
        require(!menu.getSlot(0).hasItem() && !menu.getSlot(1).hasItem() && ItemStack.matches(menu.getSlot(3).getItem(), inverse),
                "Workbench extraction did not charge the sources and preserve the other output");
        var snapshot = first.copy();
        insert(energy(first), 37, false);
        require(ItemStack.matches(first, snapshot), "Aborted insertion mutated root");
        insert(energy(first), 37, true);
        require(energy(first).getAmountAsLong() == 137 && energy(menu.getSlot(3).getItem()).getAmountAsLong() == 100,
                "Finite root charge did not settle independently");
        require(ItemStack.matches(Candidate.sources(first).getFirst(), ferricore)
                && ItemStack.matches(Candidate.sources(first).getLast(), eclipse), "Energy transaction changed either source");
        var generator = nativeStack("pocket_generator");
        generator.set(JustDireDataComponents.TOOL_ENABLED, true);
        generator.set(JustDireDataComponents.FORGE_ENERGY, 5_000);
        player.getInventory().setItem(0, generator);
        player.getInventory().setItem(1, first);
        ((PocketGenerator) generator.getItem()).inventoryTick(generator, player.level(), player, null);
        long gained = energy(player.getInventory().getItem(1)).getAmountAsLong() - 137;
        require(gained > 0 && 5_000 - energy(generator).getAmountAsLong() == gained,
                "Native Pocket Generator did not transfer the exact amount to the mixed inventory item");
        player.getInventory().clearContent();
        var unpowered = MixedHelmetFactory.createPair(ferricore, new ItemStack(Items.IRON_HELMET)).primary();
        require(energy(unpowered) == null, "Unpowered root received a capability");
    }

    private static void installation(ServerPlayer player) {
        var eclipse = nativeStack("eclipsealloy_helmet");
        var upgrade = nativeStack("upgrade_nightvision");
        var nativeMenu = menu(player, ItemStack.EMPTY, eclipse, upgrade.copy());
        require(ToggleableTool.hasUpgrade(nativeMenu.getSlot(3).getItem(), Ability.NIGHTVISION), "Native upgrade control failed");
        var pair = MixedHelmetFactory.createPair(nativeStack("ferricore_helmet"), eclipse);
        for (var root : List.of(pair.primary(), pair.inverse())) {
            root.set(DataComponents.CUSTOM_NAME, Component.literal("Live spike root"));
            insert(energy(root), 42, true);
            var expected = root.copy();
            expected.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.NIGHTVISION), true);
            var smithing = menu(player, ItemStack.EMPTY, root, upgrade.copy());
            require(ItemStack.matches(smithing.getSlot(3).getItem(), expected)
                    && !ToggleableTool.hasUpgrade(root, Ability.NIGHTVISION), "Upgrade preview changed its input or other components");
            require(ItemStack.matches(take(smithing, player), expected), "Player could not take the expected native upgrade result");
            require(!smithing.getSlot(1).hasItem() && !smithing.getSlot(2).hasItem() && take(smithing, player).isEmpty(),
                    "Upgrade did not pay exactly once");
            require(!menu(player, ItemStack.EMPTY, expected, upgrade.copy()).getSlot(3).hasItem(), "Duplicate root upgrade returned a result");
        }
        var unpowered = MixedHelmetFactory.createPair(nativeStack("ferricore_helmet"), new ItemStack(Items.IRON_HELMET)).primary();
        require(!menu(player, ItemStack.EMPTY, unpowered, upgrade.copy()).getSlot(3).hasItem(), "Ineligible tier accepted Night Vision");
    }

    private static void tiers(ServerPlayer player) {
        var root = MixedHelmetFactory.createPair(new ItemStack(Items.DIAMOND_HELMET), nativeStack("ferricore_helmet")).primary();
        root = take(menu(player, ItemStack.EMPTY, root, nativeStack("upgrade_mindfog")), player);
        require(ToggleableTool.hasUpgrade(root, Ability.MINDFOG), "Root Mind Fog install failed");
        ToggleableTool.setSetting(root, Ability.MINDFOG.getName(), false);
        root = upgradeTier(player, root, "blazegold", "blazegold_ingot");
        require(energy(root) == null, "Blazegold gained a capability");
        root = upgradeTier(player, root, "celestigem", "celestigem");
        require(energy(root).getCapacityAsLong() == 10_000 && energy(root).getAmountAsLong() == 0,
                "First powered tier had the wrong capacity or initial charge");
        insert(energy(root), 777, true);
        root = upgradeTier(player, root, "eclipsealloy", "eclipsealloy_ingot");
        require(energy(root).getCapacityAsLong() == 500_000 && energy(root).getAmountAsLong() == 777,
                "Higher tier reset the live charge or failed to expand capacity");
    }

    private static ItemStack upgradeTier(ServerPlayer player, ItemStack root, String tier, String material) {
        var smithing = menu(player, nativeStack("template_" + tier), root, nativeStack(material));
        var result = take(smithing, player);
        require(!result.isEmpty() && !smithing.getSlot(0).hasItem() && !smithing.getSlot(1).hasItem() && !smithing.getSlot(2).hasItem(),
                "Tier transform did not pay all its inputs: " + tier);
        require(Candidate.sources(result).getFirst().is(Items.DIAMOND_HELMET)
                && Candidate.sources(result).getLast().is(nativeStack(tier + "_helmet").getItem())
                && ToggleableTool.hasUpgrade(result, Ability.MINDFOG) && !ToggleableTool.getSetting(result, Ability.MINDFOG.getName())
                && !ToggleableTool.hasUpgrade(Candidate.sources(result).getLast(), Ability.MINDFOG), "Tier transform moved live or source state");
        return result;
    }

    private static SmithingMenu menu(ServerPlayer player, ItemStack template, ItemStack base, ItemStack addition) {
        var menu = new SmithingMenu(91, player.getInventory(), ContainerLevelAccess.create(player.level(), BlockPos.ZERO));
        require(menu.getSlot(1).mayPlace(base) && menu.getSlot(2).mayPlace(addition), "Native smithing menu rejected input");
        menu.getSlot(0).set(template);
        menu.getSlot(1).set(base);
        menu.getSlot(2).set(addition);
        return menu;
    }

    private static ItemStack take(SmithingMenu menu, ServerPlayer player) {
        return menu.getSlot(3).safeTake(1, 1, player);
    }

    private static EnergyHandler energy(ItemStack root) {
        return ItemAccess.forStack(root).getCapability(Capabilities.Energy.ITEM);
    }

    private static void insert(EnergyHandler energy, int amount, boolean commit) {
        try (var transaction = Transaction.openRoot()) {
            require(energy.insert(amount, transaction) == amount, "NeoForge energy handler rejected the offered charge");
            if (commit) {
                transaction.commit();
            }
        }
    }
}
