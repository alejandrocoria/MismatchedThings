package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.fml.ModList;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.JustDirePassivesChecks.setCharge;
import static games.alejandrocoria.mismatchedhelmets.test.JustDireSettingsChecks.nativeStack;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class JustDireHelmetWearChecks {
    private static boolean shortenDebit;

    private JustDireHelmetWearChecks() {
    }

    static void verify(MinecraftServer server) {
        server.setDifficulty(Difficulty.NORMAL, true);
        for (String tier : List.of("celestigem", "eclipsealloy")) {
            var source = nativeStack(tier + "_helmet");
            var otherTier = tier.equals("celestigem") ? "eclipsealloy" : "celestigem";
            var hybrid = MixedHelmetFactory.createPair(source, Items.IRON_HELMET.getDefaultInstance());
            var powered = MixedHelmetFactory.createPair(source, nativeStack(otherTier + "_helmet"));
            for (int charge : List.of(1000, 200, 199, 0)) {
                hit(server, "native " + tier, source.copy(), charge, Math.max(0, charge - 200), 0);
                for (var root : List.of(hybrid.primary(), hybrid.inverse())) {
                    boolean funded = charge >= 200;
                    hit(server, "one powered source " + tier, root.copy(), charge, funded ? charge - 200 : charge, funded ? 0 : 2);
                }
                for (var root : List.of(powered.primary(), powered.inverse())) {
                    hit(server, "two powered sources " + tier, root.copy(), charge, Math.max(0, charge - 200), 0);
                }
            }
        }

        var nativeDiscount = nativeStack("eclipsealloy_helmet");
        var mixedDiscount = hybrid();
        for (var root : List.of(nativeDiscount, mixedDiscount)) {
            root.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING), 3);
            hit(server, "Unbreaking III", root, 1000, 860, 0);
        }
        var unpowered = MixedHelmetFactory.createPair(nativeStack("blazegold_helmet"), Items.IRON_HELMET.getDefaultInstance()).primary();
        hit(server, "unpowered source with forged charge", unpowered, 1000, 1000, 2);
        var unbreakable = hybrid();
        unbreakable.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        hit(server, "unbreakable", unbreakable, 1000, 1000, 0);
        var disabled = hybrid();
        disabled.set(JustDireDataComponents.TOOL_ENABLED, false);
        hit(server, "global toggle off", disabled, 1000, 800, 0);

        var player = RepairFixtures.player(server);
        var direct = hybrid();
        setCharge(direct, 1000);
        player.setItemSlot(EquipmentSlot.HEAD, direct);
        direct.hurtAndBreak(7, player, EquipmentSlot.HEAD);
        require(direct.getDamageValue() == 7 && charge(direct) == 1000, "Direct damage was converted to FE");

        shortenDebit = true;
        try {
            hit(server, "short extraction", hybrid(), 1000, 1000, 2);
            require(!shortenDebit, "Short extraction did not reach the real helmet wallet");
        } finally {
            shortenDebit = false;
        }
        if (Boolean.getBoolean("helmets.test.jdtWearSiblings")) {
            require(ModList.get().isLoaded("mismatchedboots") && ModList.get().isLoaded("mismatchedleggings"), "Missing packaged armor siblings");
            siblings(server, 1000, 800, 0);
            siblings(server, 199, 199, 2);
        }
    }

    private static ItemStack hybrid() {
        return MixedHelmetFactory.createPair(nativeStack("eclipsealloy_helmet"), Items.IRON_HELMET.getDefaultInstance()).primary();
    }

    private static void siblings(MinecraftServer server, int helmetCharge, int helmetRemaining, int helmetWear) {
        var player = RepairFixtures.player(server);
        var helmet = hybrid();
        var leggings = sibling(player, "eclipsealloy_leggings", Items.IRON_LEGGINGS.getDefaultInstance());
        var boots = sibling(player, "eclipsealloy_boots", Items.IRON_BOOTS.getDefaultInstance());
        setCharge(helmet, helmetCharge);
        setCharge(leggings, 1500);
        setCharge(boots, 1750);
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        player.setItemSlot(EquipmentSlot.LEGS, leggings);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        var beforeHelmet = helmet.copy();
        var beforeLeggings = leggings.copy();
        var beforeBoots = boots.copy();
        incomingHit(player);
        verifyState("helmet on the same hit as funded siblings", helmet, beforeHelmet, helmetRemaining, helmetWear);
        verifyState("leggings on the same hit", leggings, beforeLeggings, 1300, 0);
        verifyState("boots on the same hit", boots, beforeBoots, 1550, 0);
    }

    private static ItemStack sibling(ServerPlayer player, String source, ItemStack ordinary) {
        var workbench = new WorkbenchMenu(86, player.getInventory());
        workbench.getSlot(0).set(nativeStack(source));
        workbench.getSlot(1).set(ordinary);
        var result = workbench.getSlot(2).getItem().copy();
        require(!result.isEmpty(), "The workbench did not create a mixed sibling for " + source);
        return result;
    }

    private static void hit(MinecraftServer server, String name, ItemStack root, int charge, int remaining, int damage) {
        var player = RepairFixtures.player(server);
        setCharge(root, charge);
        player.setItemSlot(EquipmentSlot.HEAD, root);
        var before = root.copy();
        incomingHit(player);
        verifyState(name, root, before, remaining, damage);
    }

    private static void incomingHit(ServerPlayer player) {
        player.connection.markClientLoaded();
        player.setNoGravity(true);
        player.setHealth(player.getMaxHealth());
        player.doTick();
        var attacker = new Zombie(EntityType.ZOMBIE, player.level());
        require(player.hurtServer(player.level(), player.damageSources().mobAttack(attacker), 8), "The fixture did not receive a real hit");
    }

    private static void verifyState(String name, ItemStack root, ItemStack before, int remaining, int damage) {
        var expected = before.copy();
        setCharge(expected, remaining);
        expected.setDamageValue(damage);
        require(ItemStack.matches(expected, root), name + ": FE=" + charge(root) + ", wear=" + root.getDamageValue());
    }

    private static int charge(ItemStack root) {
        return root.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0);
    }

    public static int probeDebit(int amount) {
        if (shortenDebit && amount > 0) {
            shortenDebit = false;
            return amount - 1;
        }
        return amount;
    }
}
