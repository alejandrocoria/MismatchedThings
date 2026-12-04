package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.common.containers.ToolSettingContainer;
import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.AbilityParams;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords.AbilityBinding;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords.AbilityCooldown;
import com.direwolf20.justdirethings.setup.Config;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireLavaRepair;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireSettings;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireSettingsNetwork;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireSettingsNetwork.SettingsReply;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireSettingsNetwork.SettingsRequest;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class JustDireSettingsChecks {
    static final int HEAD = EquipmentSlot.HEAD.getIndex(Inventory.INVENTORY_SIZE);

    private JustDireSettingsChecks() {
    }

    static void verify(MinecraftServer server) {
        var player = RepairFixtures.player(server);
        var inventory = player.getInventory();
        player.containerMenu = new ToolSettingContainer(41, inventory, player);
        var pair = MixedHelmetFactory.createPair(helmet(), new ItemStack(Items.DIAMOND_HELMET));
        var root = pair.primary();
        var inverse = pair.inverse();
        inventory.setItem(0, root);
        inventory.setItem(1, inverse);

        var picked = select(player, 0, 1);
        require(picked.accepted(), "Native empty-hand menu or initial settings select failed");
        var toggle = request(picked, 0, JustDireSettingsNetwork.TOGGLE, "mindfog", 0, -1, false);
        require(JustDireSettingsNetwork.edit(player, toggle).accepted() && !enabled(root, Ability.MINDFOG)
                && enabled(inverse, Ability.MINDFOG), "Settings edit changed the wrong root");
        require(!JustDireSettingsNetwork.edit(player, toggle).accepted() && !enabled(root, Ability.MINDFOG), "Replay toggled a root again");

        int generation = 2;
        refused(player, root, generation++, JustDireSettingsNetwork.VALUE, "noai", 1, -1, false);
        refused(player, root, generation++, JustDireSettingsNetwork.PARTICLES, "noai", 2, -1, false);
        refused(player, root, generation++, JustDireSettingsNetwork.VALUE, "debuffremover", 1, -1, false);
        refused(player, root, generation++, JustDireSettingsNetwork.PARTICLES, "debuffremover", 1, -1, false);
        refused(player, root, generation++, JustDireSettingsNetwork.VALUE, "nightvision", 33, -1, false);
        refused(player, root, generation++, JustDireSettingsNetwork.BINDING, "mindfog", 1, 70, false);
        refused(player, root, generation++, JustDireSettingsNetwork.BINDING, "mindfog", 2, 1, true);
        refused(player, root, generation++, JustDireSettingsNetwork.PARTICLES, "mindfog", 1, -1, false);
        refused(player, root, generation++, JustDireSettingsNetwork.PARTICLES, "stupefy", 2, -1, false);
        refused(player, root, generation++, JustDireSettingsNetwork.VALUE, "stupefy", 1, -1, false);

        var config = Config.AVAILABLE_ABILITY_MAP.get(Ability.NIGHTVISION);
        boolean before = config.get();
        try {
            config.set(false);
            refused(player, root, generation++, JustDireSettingsNetwork.TOGGLE, "nightvision", 0, -1, false);
        } finally {
            config.set(before);
        }

        picked = select(player, 0, generation++);
        charge(player, 0, 33);
        require(JustDireSettingsNetwork.edit(player, request(picked, 0, JustDireSettingsNetwork.TOGGLE, "waterbreathing", 0, -1, false)).accepted(),
                "Live energy transfer invalidated the selected helmet");
        root = inventory.getItem(0);
        require(!enabled(root, Ability.WATERBREATHING) && root.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0) == 33,
                "The edit lost synchronized charge or the requested switch");

        var worn = root.copy();
        inventory.setItem(HEAD, worn);
        worn.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new AbilityCooldown("stupefy", 1, true)));
        worn.set(JustDireDataComponents.STUPEFY_TARGETS, List.of("expiring target"));
        picked = select(player, HEAD, generation++);
        worn.inventoryTick(player.level(), player, EquipmentSlot.HEAD);
        require(ToggleableTool.getCooldown(worn, Ability.STUPEFY, false) > 0 && !worn.has(JustDireDataComponents.STUPEFY_TARGETS)
                        && JustDireSettingsNetwork.edit(player, request(picked, HEAD, JustDireSettingsNetwork.PARTICLES, "stupefy", 1, -1, false)).accepted()
                        && ToggleableTool.getCustomSetting(worn, "stupefy") == 1
                        && ToggleableTool.getCustomSetting(inverse, "stupefy") == 0,
                "Clock expiry invalidated the selected root or a particle edit affected the inverse");

        picked = select(player, 0, generation++);
        var replacement = root.copy();
        inventory.setItem(0, replacement);
        require(!JustDireSettingsNetwork.edit(player, request(picked, 0, JustDireSettingsNetwork.TOGGLE, "mindfog", 0, -1, false)).accepted()
                && ItemStack.matches(root, replacement), "Replacement inherited the old selection token");
        picked = select(player, 0, generation++);
        require(!JustDireSettingsNetwork.edit(player, request(picked, 1, JustDireSettingsNetwork.TOGGLE, "mindfog", 0, -1, false)).accepted()
                && enabled(inverse, Ability.MINDFOG), "A packet for another slot used the selected token");
        inventory.setItem(2, helmet());
        inventory.setItem(3, new ItemStack(Items.DIAMOND_HELMET));
        inventory.setItem(EquipmentSlot.FEET.getIndex(Inventory.INVENTORY_SIZE), pair.inverse());
        require(!select(player, 2, generation++).accepted() && !select(player, 3, generation++).accepted()
                && !select(player, EquipmentSlot.FEET.getIndex(Inventory.INVENTORY_SIZE), generation++).accepted(),
                "Native, ordinary or feet-slot stack was accepted by the Helmets edit route");
        picked = select(player, 0, generation);
        player.containerMenu = player.inventoryMenu;
        require(!JustDireSettingsNetwork.edit(player, request(picked, 0, JustDireSettingsNetwork.TOGGLE, "mindfog", 0, -1, false)).accepted()
                && !enabled(replacement, Ability.MINDFOG), "A closed menu still authorizes edits");
        verifyLavaSettings(server);
    }

    private static void verifyLavaSettings(MinecraftServer server) {
        var player = RepairFixtures.player(server);
        player.containerMenu = new ToolSettingContainer(42, player.getInventory(), player);
        var eclipse = helmet();
        var pair = MixedHelmetFactory.createPair(nativeStack("blazegold_helmet"), eclipse);
        var root = pair.primary();
        var inverse = pair.inverse();
        var inventory = player.getInventory();
        inventory.setItem(0, root);
        inventory.setItem(1, inverse);

        String lava = Ability.LAVAREPAIR.getName();
        for (var hybrid : List.of(root, inverse)) {
            require(JustDireSettings.metadataItem(hybrid) == eclipse.getItem()
                    && JustDireSettings.screenParameters(hybrid, Ability.LAVAREPAIR) instanceof AbilityParams params
                    && params.minSlider == -1 && params.maxSlider == -1, "The Lava Repair row did not resolve Blazegold's toggle metadata");
        }
        var picked = select(player, 0, 1);
        require(picked.accepted(), "Could not select the Blazegold hybrid");
        var toggle = request(picked, 0, JustDireSettingsNetwork.TOGGLE, lava, 0, -1, false);
        require(JustDireSettingsNetwork.edit(player, toggle).accepted() && !enabled(root, Ability.LAVAREPAIR)
                && enabled(inverse, Ability.LAVAREPAIR), "Intrinsic toggle could not edit just the selected root");
        require(!JustDireSettingsNetwork.edit(player, toggle).accepted() && !enabled(root, Ability.LAVAREPAIR),
                "Stale Lava Repair edit replayed");

        picked = select(player, 0, 2);
        require(JustDireSettingsNetwork.edit(player, request(picked, 0, JustDireSettingsNetwork.BINDING, lava, 2, 4, true)).accepted()
                && root.getOrDefault(JustDireDataComponents.ABILITY_BINDINGS, List.of()).contains(new AbilityBinding(lava, 4, true, true)),
                "Intrinsic extra mouse binding refused");
        refused(player, root, 3, JustDireSettingsNetwork.VALUE, lava, 1, -1, false);
        refused(player, root, 4, JustDireSettingsNetwork.PARTICLES, lava, 1, -1, false);

        var config = Config.AVAILABLE_ABILITY_MAP.get(Ability.LAVAREPAIR);
        boolean before = config.get();
        try {
            config.set(false);
            refused(player, root, 5, JustDireSettingsNetwork.TOGGLE, lava, 0, -1, false);
        } finally {
            config.set(before);
        }
        var ineligible = MixedHelmetFactory.createPair(eclipse, new ItemStack(Items.DIAMOND_HELMET)).primary();
        inventory.setItem(0, ineligible);
        refused(player, ineligible, 6, JustDireSettingsNetwork.TOGGLE, lava, 0, -1, false);
    }

    // Run after all positive JDT checks in this dedicated process.
    static void verifyLavaSettingsRefusal() {
        var root = JustDireHelmetLavaChecks.hybrid(false, true);
        var provider = (ToggleableTool) nativeStack("blazegold_helmet").getItem();
        var params = provider.getAbilityParamsMap();
        var previous = params.put(Ability.LAVAREPAIR, new AbilityParams(0, 1, 1));
        try {
            var supported = JustDireSettings.supportedAbilities(root);
            require(!supported.contains(JustDireLavaRepair.ABILITY) && supported.containsAll(List.of(
                            "mindfog", "stupefy", "nightvision", "waterbreathing", "debuffremover", "noai"))
                    && JustDireLavaRepair.eligible(root), "Refusing Lava settings disabled another row or Lava Repair itself");
        } finally {
            if (previous == null) {
                params.remove(Ability.LAVAREPAIR);
            } else {
                params.put(Ability.LAVAREPAIR, previous);
            }
        }
    }

    private static void refused(ServerPlayer player, ItemStack root, int generation, int operation, String ability, int value, int key, boolean mouse) {
        var before = root.copy();
        var selected = select(player, 0, generation);
        require(selected.accepted(), "Refusal fixture failed to select root");
        require(!JustDireSettingsNetwork.edit(player, request(selected, 0, operation, ability, value, key, mouse)).accepted()
                && ItemStack.matches(root, before), "Invalid settings request modified the root: " + ability);
    }

    private static SettingsReply select(ServerPlayer player, int slot, int generation) {
        return JustDireSettingsNetwork.edit(player, new SettingsRequest(player.containerMenu.containerId, slot, generation, 1,
                JustDireSettingsNetwork.NONE, JustDireSettingsNetwork.SELECT, "", 0, -1, false, true));
    }

    private static SettingsRequest request(SettingsReply selection, int slot, int operation, String ability, int value, int key, boolean mouse) {
        return new SettingsRequest(selection.menu(), slot, selection.selection(), 2, selection.token(), operation, ability, value, key, mouse, true);
    }

    static void charge(ServerPlayer player, int slot, int amount) {
        var energy = ItemAccess.forPlayerSlot(player, slot).getCapability(Capabilities.Energy.ITEM);
        try (var transaction = Transaction.openRoot()) {
            require(energy != null && energy.insert(amount, transaction) == amount, "Fixture FE offer refused");
            transaction.commit();
        }
    }

    static boolean enabled(ItemStack root, Ability ability) {
        return ToggleableTool.getSetting(root, ability.getName());
    }

    static ItemStack helmet() {
        var stack = nativeStack("eclipsealloy_helmet");
        for (var ability : List.of(Ability.MINDFOG, Ability.NIGHTVISION, Ability.WATERBREATHING,
                Ability.STUPEFY, Ability.DEBUFFREMOVER, Ability.NOAI)) {
            stack.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(ability), true);
        }
        return stack;
    }

    static ItemStack nativeStack(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(Identifier.fromNamespaceAndPath("justdirethings", path)).orElseThrow().value());
    }
}
