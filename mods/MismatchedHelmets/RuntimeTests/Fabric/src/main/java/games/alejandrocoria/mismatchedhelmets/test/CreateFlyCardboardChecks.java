package games.alejandrocoria.mismatchedhelmets.test;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.equipment.armor.CardboardArmorHandler;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class CreateFlyCardboardChecks {
    private CreateFlyCardboardChecks() {
    }

    static void verify(MinecraftServer server) {
        var player = RepairFixtures.player(server);
        var nativeHelmet = new ItemStack(AllItems.CARDBOARD_HELMET);
        var iron = new ItemStack(Items.IRON_HELMET);
        var menu = new WorkbenchMenu(1, player.getInventory());
        menu.getSlot(0).set(nativeHelmet.copy());
        menu.getSlot(1).set(iron.copy());
        var primary = menu.getSlot(2).getItem().copy();
        var inverse = menu.getSlot(3).getItem().copy();
        require(MixedHelmetStructure.validData(primary).orElseThrow().left().source().is(AllItems.CARDBOARD_HELMET)
                        && MixedHelmetStructure.validData(inverse).orElseThrow().right().source().is(AllItems.CARDBOARD_HELMET),
                "The workbench lost a Cardboard source");

        player.setItemSlot(EquipmentSlot.HEAD, nativeHelmet);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AllItems.CARDBOARD_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(AllItems.CARDBOARD_LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(AllItems.CARDBOARD_BOOTS));
        player.setPose(Pose.CROUCHING);
        var dimensions = CardboardArmorHandler.playerHitboxChangesWhenHidingAsBox(player);
        require(dimensions != null, "Native Cardboard set did not have a box hitbox");
        for (var helmet : List.of(primary, inverse)) {
            checkDisguise(player, helmet, dimensions);
            trim(server, helmet);
        }

        var legs = sibling(server, new ItemStack(AllItems.CARDBOARD_LEGGINGS), new ItemStack(Items.IRON_LEGGINGS));
        var feet = sibling(server, new ItemStack(AllItems.CARDBOARD_BOOTS), new ItemStack(Items.IRON_BOOTS));
        player.setItemSlot(EquipmentSlot.LEGS, legs);
        player.setItemSlot(EquipmentSlot.FEET, feet);
        for (var helmet : List.of(primary, inverse)) {
            checkDisguise(player, helmet, dimensions);
        }
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        require(!CardboardArmorHandler.testForStealth(player), "Cardboard recognition bypassed the chest-slot condition");
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AllItems.CARDBOARD_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.HEAD, iron);
        player.setItemSlot(EquipmentSlot.MAINHAND, primary);
        require(!CardboardArmorHandler.testForStealth(player), "A mixed helmet in hand enabled the disguise");

        var malformed = primary.copy();
        malformed.remove(DataComponents.EQUIPPABLE);
        require(!CardboardArmorHandler.isCardboardArmor(malformed)
                        && !CardboardArmorHandler.isCardboardArmor(new ItemStack(primary.getItem())),
                "Invalid mixed helmets were recognized by Create");
    }

    private static void checkDisguise(ServerPlayer player, ItemStack helmet, EntityDimensions dimensions) {
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        player.setPose(Pose.CROUCHING);
        require(CardboardArmorHandler.testForStealth(player), "Create rejected the equipped mixed Cardboard set");
        var actual = CardboardArmorHandler.playerHitboxChangesWhenHidingAsBox(player);
        require(actual != null && dimensions.width() == actual.width() && dimensions.height() == actual.height(),
                "Mixed Cardboard did not retain Create's native disguise and box hitbox");
        player.getAbilities().flying = true;
        require(!CardboardArmorHandler.testForStealth(player), "A flying player entered the disguise");
        player.getAbilities().flying = false;
        player.setPose(Pose.STANDING);
        require(!CardboardArmorHandler.testForStealth(player), "A standing player entered the disguise");
        player.setPose(Pose.CROUCHING);
    }

    private static void trim(MinecraftServer server, ItemStack helmet) {
        var player = RepairFixtures.player(server);
        var smithing = new SmithingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
        smithing.getSlot(0).set(new ItemStack(Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, 2));
        smithing.getSlot(1).set(helmet.copy());
        smithing.getSlot(2).set(new ItemStack(Items.AMETHYST_SHARD, 2));
        var result = smithing.getSlot(3).safeTake(1, 1, player);
        var data = MixedHelmetStructure.validData(result).orElseThrow();
        require(data.left().source().has(DataComponents.TRIM) && data.right().source().has(DataComponents.TRIM)
                        && smithing.getSlot(0).getItem().getCount() == 1 && smithing.getSlot(1).getItem().isEmpty()
                        && smithing.getSlot(2).getItem().getCount() == 1,
                "Native smithing did not apply and pay for the Cardboard trim");
    }

    private static ItemStack sibling(MinecraftServer server, ItemStack cardboard, ItemStack vanilla) {
        var level = server.overworld();
        var input = new WorkbenchInput(cardboard, vanilla);
        var recipe = level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input, level).orElseThrow();
        var pair = recipe.value().assemblePair(input, level.registryAccess());
        require(pair.isComplete(), "The sibling workbench recipe did not produce a Cardboard pair");
        return pair.inverse();
    }
}
