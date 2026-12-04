package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.common.items.PocketGenerator;
import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords;
import com.direwolf20.justdirethings.setup.Config;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireLavaRepair;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireRefundCompatibility;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireRefundCredits;
import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireSettings;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import static games.alejandrocoria.mismatchedhelmets.test.SmithingChecks.preview;
import static games.alejandrocoria.mismatchedhelmets.test.SmithingChecks.ready;
import static games.alejandrocoria.mismatchedhelmets.test.SmithingChecks.recipeUsed;
import static games.alejandrocoria.mismatchedhelmets.test.SmithingChecks.take;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class JustDireHelmetChecks {
    private static final List<String> TIERS = List.of("ferricore", "blazegold", "celestigem", "eclipsealloy");
    private static final List<Ability> SUPPORTED_UPGRADES =
            List.of(Ability.MINDFOG, Ability.STUPEFY, Ability.NIGHTVISION, Ability.WATERBREATHING, Ability.DEBUFFREMOVER, Ability.NOAI);

    private JustDireHelmetChecks() {
    }

    static void verify(MinecraftServer server) {
        var player = RepairFixtures.player(server);
        workbench(player);
        charging(player);
        paidUpgrades(player);
        refusals(player);
        recomposition(player);
        reload(server, player);
        persistence(server, tierTransforms(player));
    }

    private static void workbench(ServerPlayer player) {
        var ferricore = helmet("ferricore");
        ferricore.set(flag(Ability.MINDFOG), true);
        ferricore.set(flag(Ability.NIGHTVISION), true); // This tier cannot contribute Night Vision.
        ferricore.set(JustDireDataComponents.TOOL_ENABLED, false);
        ferricore.set(JustDireDataComponents.ABILITY_BINDINGS, List.of(new ToolRecords.AbilityBinding("mindfog", 86, false, true)));
        var eclipse = helmet("eclipsealloy");
        eclipse.set(flag(Ability.WATERBREATHING), true);
        eclipse.set(flag(Ability.STUPEFY), true);
        eclipse.set(flag(Ability.NOAI), true);
        ToggleableTool.setCustomSetting(eclipse, "stupefy", 1);
        ToggleableTool.setCustomSetting(eclipse, "noai", 1);
        eclipse.set(JustDireDataComponents.STUPEFY_TARGETS, List.of("old-target"));
        eclipse.set(JustDireDataComponents.FORGE_ENERGY, 201);
        var menu = new WorkbenchMenu(90, player.getInventory());
        menu.getSlot(0).set(ferricore.copy());
        menu.getSlot(1).set(eclipse.copy());
        var primary = menu.getSlot(2).getItem().copy();
        var inverse = menu.getSlot(3).getItem().copy();
        var credits = JustDireRefundCompatibility.component();
        require(new JustDireRefundCredits(List.of("mindfog")).equals(primary.get(credits))
                        && new JustDireRefundCredits(List.of("stupefy", "waterbreathing", "noai")).equals(inverse.get(credits)),
                "The workbench assigned the owner sources' purchases to the wrong outputs");
        for (var root : List.of(primary, inverse)) {
            require(root.getOrDefault(flag(Ability.MINDFOG), false) && root.getOrDefault(flag(Ability.WATERBREATHING), false)
                    && root.getOrDefault(flag(Ability.STUPEFY), false) && root.getOrDefault(flag(Ability.NOAI), false)
                    && !root.has(flag(Ability.NIGHTVISION))
                    && !root.has(JustDireDataComponents.STUPEFY_TARGETS), "Wrong eligible upgrade union or inherited active state");
            require(energy(root).getCapacityAsLong() == 500_000 && energy(root).getAmountAsLong() == 100, "Wrong initial helmet FE");
        }
        require(Boolean.FALSE.equals(primary.get(JustDireDataComponents.TOOL_ENABLED)) && !inverse.has(JustDireDataComponents.TOOL_ENABLED)
                && primary.get(JustDireDataComponents.ABILITY_BINDINGS).equals(ferricore.get(JustDireDataComponents.ABILITY_BINDINGS))
                && !inverse.has(JustDireDataComponents.ABILITY_BINDINGS)
                && ToggleableTool.getCustomSetting(primary, "stupefy") == 0
                && ToggleableTool.getCustomSetting(inverse, "stupefy") == 1
                && ToggleableTool.getCustomSetting(primary, "noai") == 0
                && ToggleableTool.getCustomSetting(inverse, "noai") == 1, "Owner controls did not stay independent");
        menu.clicked(2, 0, ContainerInput.PICKUP, player);
        var taken = menu.getCarried();
        require(ItemStack.matches(taken, primary) && !menu.getSlot(0).hasItem() && !menu.getSlot(1).hasItem(), "Workbench did not charge for the expected root");
        insert(energy(taken), 37, true);
        require(ItemStack.matches(menu.getSlot(3).getItem(), inverse) && energy(taken).getAmountAsLong() == 137,
                "Workbench outputs share a charge balance");
        var history = taken.get(HelmetsContent.mixedHelmetDataType());
        require(ItemStack.matches(history.left().source(), ferricore) && ItemStack.matches(history.right().source(), eclipse),
                "Changing the root changed either source");

        var celestigem = helmet("celestigem");
        celestigem.set(JustDireDataComponents.FORGE_ENERGY, 10_000);
        var pair = MixedHelmetFactory.createPair(celestigem, eclipse);
        require(energy(pair.primary()).getAmountAsLong() == 5_100 && energy(pair.inverse()).getAmountAsLong() == 5_100,
                "Two powered tiers were not combined conservatively");
        var forged = new ItemStack(Items.DIAMOND_HELMET);
        forged.set(JustDireDataComponents.FORGE_ENERGY, 500_000);
        forged.set(flag(Ability.NIGHTVISION), true);
        forged.set(credits, new JustDireRefundCredits(List.of("nightvision")));
        var root = MixedHelmetFactory.createPair(forged, eclipse).primary();
        require(energy(root).getAmountAsLong() == 100 && !root.has(flag(Ability.NIGHTVISION)) && !root.has(credits),
                "Ordinary source donated forged JDT state");
        var duplicates = MixedHelmetFactory.createPair(ferricore, ferricore.copy());
        var mindFog = new JustDireRefundCredits(List.of("mindfog"));
        require(mindFog.equals(duplicates.primary().get(credits)) && mindFog.equals(duplicates.inverse().get(credits)),
                "Two purchased copies did not each retain one credit");
    }

    private static void charging(ServerPlayer player) {
        var root = mixed("eclipsealloy");
        var before = root.copy();
        insert(energy(root), 57, false);
        require(ItemStack.matches(root, before), "Aborted FE insertion mutated the root");
        insert(energy(root), 150, true);
        try (var transaction = Transaction.openRoot()) {
            require(energy(root).extract(90, transaction) == 90, "Extraction quote differed");
        }
        require(energy(root).getAmountAsLong() == 150, "Aborted extraction spent FE");
        try (var transaction = Transaction.openRoot()) {
            require(energy(root).extract(130, transaction) == 130, "Extraction did not use the live root");
            transaction.commit();
        }
        require(energy(root).getAmountAsLong() == 20, "Committed extraction did not spend FE");

        var generator = nativeStack("pocket_generator");
        generator.set(JustDireDataComponents.TOOL_ENABLED, true);
        generator.set(JustDireDataComponents.FORGE_ENERGY, 5_000);
        var inventory = player.getInventory();
        inventory.setItem(0, generator);
        inventory.setItem(1, root);
        ((PocketGenerator) generator.getItem()).inventoryTick(generator, player.level(), player, null);
        long gained = energy(inventory.getItem(1)).getAmountAsLong() - 20;
        require(gained > 0 && 5_000 - energy(generator).getAmountAsLong() == gained, "Pocket Generator did not transfer exactly what it spent");

        var retained = ItemAccess.forPlayerSlot(player, 1).getCapability(Capabilities.Energy.ITEM);
        inventory.setItem(1, mixed("celestigem"));
        require(retained.getCapacityAsLong() == 10_000, "Retained capability still advertises Eclipse Alloy capacity");
        inventory.getItem(1).setCount(2);
        require(retained.getCapacityAsLong() == 0, "Invalid count retained FE storage");
        inventory.setItem(1, new ItemStack(Items.DIAMOND_HELMET));
        try (var transaction = Transaction.openRoot()) {
            require(retained.insert(10, transaction) == 0, "Replaced slot was writable through old capability");
            transaction.commit();
        }
        inventory.clearContent();
        require(energy(mixed("ferricore")) == null, "Unpowered roots received an FE handler");
        var bad = helmet("celestigem");
        bad.set(JustDireDataComponents.FORGE_ENERGY, 10_001);
        boolean rejected = false;
        try {
            MixedHelmetFactory.createPair(bad, new ItemStack(Items.IRON_HELMET));
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        root.set(JustDireDataComponents.FORGE_ENERGY, -1);
        require(rejected && energy(root) == null, "Invalid source or root charge was accepted");
    }

    private static void paidUpgrades(ServerPlayer player) {
        int confirmed = 0;
        for (String tier : TIERS) {
            var nativeHelmet = helmet(tier);
            for (Ability ability : SUPPORTED_UPGRADES) {
                var addition = nativeStack("upgrade_" + ability.getName());
                var control = ready(player, ItemStack.EMPTY, nativeHelmet.copy(), addition.copy());
                if (preview(control).isEmpty()) {
                    continue;
                }
                var recipe = recipeUsed(control);
                var pair = MixedHelmetFactory.createPair(nativeHelmet, new ItemStack(Items.IRON_HELMET));
                for (var root : List.of(pair.primary(), pair.inverse())) {
                    root.set(DataComponents.CUSTOM_NAME, Component.literal("Live JDT helmet"));
                    root.setDamageValue(4);
                    if (ability == Ability.STUPEFY) {
                        ToggleableTool.setCustomSetting(root, "stupefy", 1);
                        JustDireInputChecks.bind(root, Ability.STUPEFY, 71, false, true);
                        if (!tier.equals("blazegold")) {
                            root.set(JustDireDataComponents.FORGE_ENERGY, 7500);
                        }
                    }
                    if (ability == Ability.DEBUFFREMOVER || ability == Ability.NOAI) {
                        root.set(flag(Ability.STUPEFY), true);
                        root.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new ToolRecords.AbilityCooldown("stupefy", 27, false)));
                        JustDireInputChecks.bind(root, Ability.STUPEFY, 71, false, true);
                        JustDirePassivesChecks.setCharge(root, 125_000);
                    }
                    if (ability == Ability.NOAI) {
                        ToggleableTool.setCustomSetting(root, "noai", 1);
                    }
                    var original = root.copy();
                    var expected = root.copy();
                    expected.set(flag(ability), true);
                    expected.set(JustDireRefundCompatibility.component(), new JustDireRefundCredits(List.of(ability.getName())));
                    var menu = ready(player, ItemStack.EMPTY, root, addition.copy());
                    menu.createResult();
                    require(ItemStack.matches(preview(menu), expected) && ItemStack.matches(root, original) && recipeUsed(menu) == recipe,
                            "Native ability preview did not project just the new flag and refund credit: " + tier + '/' + ability);
                    int credits = SmithingCredits.count(player, recipe.id().identifier());
                    require(ItemStack.matches(take(player, menu, false), expected) && !menu.getSlot(1).hasItem()
                            && !menu.getSlot(2).hasItem() && take(player, menu, false).isEmpty()
                            && SmithingCredits.count(player, recipe.id().identifier()) == credits + 1, "Native upgrade did not pay or credit exactly once");
                    require(preview(ready(player, ItemStack.EMPTY, expected, addition.copy())).isEmpty(), "Repeated purchase reached a source");
                }
                confirmed++;
            }
        }
        require(confirmed == 13, "Unexpected pinned helmet recipe matrix");
    }

    private static void refusals(ServerPlayer player) {
        var ferricore = mixed("ferricore");
        var eclipse = mixed("eclipsealloy");
        var nightVision = nativeStack("upgrade_nightvision");
        require(preview(ready(player, ItemStack.EMPTY, ferricore, nightVision.copy())).isEmpty()
                && preview(ready(player, new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), eclipse, nightVision.copy())).isEmpty(),
                "Ineligible tier or mismatched template accepted an upgrade");
        require(preview(ready(player, ItemStack.EMPTY, ferricore, nativeStack("upgrade_stupefy"))).isEmpty(),
                "Ferricore accepted a Stupefy upgrade");
        var debuff = nativeStack("upgrade_debuffremover");
        require(preview(ready(player, ItemStack.EMPTY, mixed("celestigem"), debuff.copy())).isEmpty()
                && !preview(ready(player, ItemStack.EMPTY, eclipse, debuff)).isEmpty(), "Debuff Remover accepted the wrong provider");
        var noAi = nativeStack("upgrade_noai");
        require(preview(ready(player, ItemStack.EMPTY, mixed("celestigem"), noAi.copy())).isEmpty()
                && !preview(ready(player, ItemStack.EMPTY, eclipse, noAi)).isEmpty(), "No AI accepted the wrong provider");
        var setting = Config.AVAILABLE_ABILITY_MAP.get(Ability.NIGHTVISION);
        boolean before = setting.get();
        try {
            setting.set(false);
            require(preview(ready(player, ItemStack.EMPTY, eclipse, nightVision)).isEmpty(), "Disabled native upgrade was accepted");
            var nativeHelmet = helmet("eclipsealloy");
            nativeHelmet.set(flag(Ability.NIGHTVISION), true);
            require(MixedHelmetFactory.createPair(nativeHelmet, new ItemStack(Items.IRON_HELMET)).primary()
                    .getOrDefault(flag(Ability.NIGHTVISION), false), "Disabling the ability erased a stored installation");
        } finally {
            setting.set(before);
        }
    }

    private static void reload(MinecraftServer server, ServerPlayer player) {
        var root = mixed("ferricore");
        var upgrade = nativeStack("upgrade_mindfog");
        var menu = ready(player, ItemStack.EMPTY, root, upgrade.copy());
        var oldRecipe = recipeUsed(menu);
        require(oldRecipe != null && !preview(menu).isEmpty(), "Stale preview fixture did not start with a valid recipe");
        server.reloadResources(List.copyOf(server.getPackRepository().getSelectedIds())).join();
        require(take(player, menu, false).isEmpty() && menu.getSlot(1).hasItem() && menu.getSlot(2).hasItem(), "Stale JDT preview consumed ingredients");
        var fresh = ready(player, ItemStack.EMPTY, root.copy(), upgrade);
        require(recipeUsed(fresh) != oldRecipe && take(player, fresh, false).getOrDefault(flag(Ability.MINDFOG), false), "Reload did not offer a fresh JDT preview");
    }

    private static void recomposition(ServerPlayer player) {
        var source = helmet("eclipsealloy");
        source.set(JustDireDataComponents.FORGE_ENERGY, 500);
        source.set(flag(Ability.MINDFOG), true);
        var pair = MixedHelmetFactory.createPair(source, new ItemStack(Items.DIAMOND_HELMET));
        var credits = JustDireRefundCompatibility.component();
        ToggleableTool.setCustomSetting(pair.primary(), "noai", 1);
        pair.primary().set(JustDireDataComponents.FORGE_ENERGY, 0);
        pair.primary().set(flag(Ability.MINDFOG), false);
        pair.inverse().remove(JustDireDataComponents.FORGE_ENERGY);
        pair.inverse().remove(flag(Ability.MINDFOG));
        pair.inverse().set(credits, new JustDireRefundCredits(List.of()));
        var primary = trim(player, pair.primary());
        var inverse = trim(player, pair.inverse());
        require(Integer.valueOf(0).equals(primary.get(JustDireDataComponents.FORGE_ENERGY))
                && Boolean.FALSE.equals(primary.get(flag(Ability.MINDFOG)))
                && !inverse.has(JustDireDataComponents.FORGE_ENERGY) && !inverse.has(flag(Ability.MINDFOG))
                && ToggleableTool.getCustomSetting(primary, "noai") == 1
                && !inverse.has(JustDireDataComponents.ABILITY_CUSTOM_SETTINGS.get(Ability.NOAI))
                && new JustDireRefundCredits(List.of("mindfog")).equals(primary.get(credits))
                && new JustDireRefundCredits(List.of()).equals(inverse.get(credits)),
                "Recomposition changed charge, installations, No AI particles or refund credits");
    }

    private static ItemStack tierTransforms(ServerPlayer player) {
        var root = MixedHelmetFactory.createPair(new ItemStack(Items.DIAMOND_HELMET), helmet("ferricore")).primary();
        root = take(player, ready(player, ItemStack.EMPTY, root, nativeStack("upgrade_mindfog")), false);
        ToggleableTool.setSetting(root, "mindfog", false);
        root.set(JustDireDataComponents.ABILITY_BINDINGS, List.of(new ToolRecords.AbilityBinding("mindfog", 4, true, false)));
        root = trim(player, root);
        var data = root.get(HelmetsContent.mixedHelmetDataType());
        var left = data.left().source();
        require(left.has(DataComponents.TRIM) && data.right().source().has(DataComponents.TRIM), "Tier transform fixture lacks paid trims");
        root = transform(player, root, "blazegold", "blazegold_ingot");
        require(energy(root) == null, "Blazegold gained FE");
        require(JustDireSettings.supportedAbilities(root).contains(JustDireLavaRepair.ABILITY), "Blazegold did not gain its intrinsic Lava row");
        ToggleableTool.setSetting(root, JustDireLavaRepair.ABILITY, false);
        JustDireInputChecks.bind(root, Ability.LAVAREPAIR, 5, true, false);
        ToggleableTool.setCustomSetting(root, "stupefy", 1);
        root = transform(player, root, "celestigem", "celestigem");
        require(energy(root).getCapacityAsLong() == 10_000 && energy(root).getAmountAsLong() == 0
                && !root.has(JustDireDataComponents.FORGE_ENERGY), "First powered tier refilled or changed absent charge");
        require(!JustDireSettings.supportedAbilities(root).contains(JustDireLavaRepair.ABILITY)
                && Boolean.FALSE.equals(root.get(JustDireDataComponents.ABILITY_TOGGLES.get(Ability.LAVAREPAIR)))
                && Integer.valueOf(2).equals(root.get(JustDireDataComponents.ABILITY_BINDING_MODES.get(Ability.LAVAREPAIR))),
                "Losing Blazegold did not hide the Lava row or retain its dormant preferences");
        insert(energy(root), 777, true);
        root = transform(player, root, "eclipsealloy", "eclipsealloy_ingot");
        require(energy(root).getCapacityAsLong() == 500_000 && energy(root).getAmountAsLong() == 777, "Higher tier changed live charge");
        require(ToggleableTool.getCustomSetting(root, "stupefy") == 1, "Tier transforms changed the live particle setting");
        require(ItemStack.matches(left, root.get(HelmetsContent.mixedHelmetDataType()).left().source()), "Tier transforms edited the other trimmed source");
        return root;
    }

    private static ItemStack transform(ServerPlayer player, ItemStack root, String tier, String material) {
        var oldSource = root.get(HelmetsContent.mixedHelmetDataType()).right().source();
        var bindings = root.get(JustDireDataComponents.ABILITY_BINDINGS);
        var menu = ready(player, nativeStack("template_" + tier), root, nativeStack(material));
        var output = take(player, menu, false);
        require(!output.isEmpty() && !menu.getSlot(0).hasItem() && !menu.getSlot(1).hasItem() && !menu.getSlot(2).hasItem(), "A tier transform did not charge its inputs");
        var transformed = output.get(HelmetsContent.mixedHelmetDataType()).right().source();
        require(transformed.is(helmet(tier).getItem()) && Objects.equals(transformed.get(DataComponents.TRIM), oldSource.get(DataComponents.TRIM))
                && !transformed.getOrDefault(flag(Ability.MINDFOG), false), "Tier transform edited the wrong source data: " + tier);
        require(output.getOrDefault(flag(Ability.MINDFOG), false) && !ToggleableTool.getSetting(output, "mindfog")
                && Objects.equals(bindings, output.get(JustDireDataComponents.ABILITY_BINDINGS))
                && new JustDireRefundCredits(List.of("mindfog")).equals(output.get(JustDireRefundCompatibility.component())),
                "Tier transform changed the live helmet settings or paid credit: " + tier);
        return output;
    }

    private static void persistence(MinecraftServer server, ItemStack root) {
        var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var path = Path.of("jdt-helmet.nbt");
        try {
            NbtIo.write((CompoundTag) ItemStack.CODEC.encodeStart(ops, root).getOrThrow(), path);
            var decoded = ItemStack.CODEC.parse(ops, NbtIo.read(path)).getOrThrow();
            require(ItemStack.matches(root, decoded) && energy(decoded).getAmountAsLong() == 777, "Native typed root state changed after disk reload");
        } catch (IOException failure) {
            throw new IllegalStateException("Could not round-trip the JDT mixed helmet", failure);
        }
    }

    private static ItemStack mixed(String tier) {
        return MixedHelmetFactory.createPair(helmet(tier), new ItemStack(Items.IRON_HELMET)).primary();
    }

    private static ItemStack helmet(String tier) {
        return nativeStack(tier + "_helmet");
    }

    private static ItemStack trim(ServerPlayer player, ItemStack root) {
        var menu = ready(player, new ItemStack(Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE), root, new ItemStack(Items.AMETHYST_SHARD));
        var trimmed = take(player, menu, false);
        require(!trimmed.isEmpty(), "Native trim did not produce a mixed helmet");
        return trimmed;
    }

    private static ItemStack nativeStack(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(Identifier.fromNamespaceAndPath("justdirethings", path)).orElseThrow().value());
    }

    private static Supplier<DataComponentType<Boolean>> flag(Ability ability) {
        return JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(ability);
    }

    private static EnergyHandler energy(ItemStack root) {
        return ItemAccess.forStack(root).getCapability(Capabilities.Energy.ITEM);
    }

    private static void insert(EnergyHandler energy, int amount, boolean commit) {
        try (var transaction = Transaction.openRoot()) {
            require(energy.insert(amount, transaction) == amount, "The real capability refused the transfer");
            if (commit) {
                transaction.commit();
            }
        }
    }
}
