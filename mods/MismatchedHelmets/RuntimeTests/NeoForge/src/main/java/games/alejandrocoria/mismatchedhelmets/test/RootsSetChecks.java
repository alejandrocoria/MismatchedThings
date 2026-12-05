package games.alejandrocoria.mismatchedhelmets.test;

import elucent.rootsclassic.attachment.RootsAttachments;
import elucent.rootsclassic.datacomponent.SpellData;
import elucent.rootsclassic.datacomponent.SpellDataList;
import elucent.rootsclassic.datacomponent.StaffUses;
import elucent.rootsclassic.registry.RootsComponents;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.data.SuspendedHelmetData;
import games.alejandrocoria.mismatchedhelmets.test.rootsclassic.RootsTickTestControl;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.RootsTickChecks.nativeItem;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class RootsSetChecks {
    private RootsSetChecks() {
    }

    static void verify(MinecraftServer server) {
        var level = server.overworld();
        var player = FakePlayerFactory.getMinecraft(level);
        boolean siblings = Boolean.getBoolean("helmets.test.rootsSiblings");
        if (siblings) {
            require(ModList.get().isLoaded("mismatchedboots") && ModList.get().isLoaded("mismatchedleggings"),
                    "The joint Roots profile must load both sibling products");
        }
        var sylvan = new SetPieces(nativeItem("sylvan_hood"), nativeItem("sylvan_robe"),
                nativeItem("sylvan_tunic"), nativeItem("sylvan_boots"));
        var wildwood = new SetPieces(nativeItem("wildwood_mask"), nativeItem("wildwood_plate"),
                nativeItem("wildwood_leggings"), nativeItem("wildwood_boots"));
        sylvan.equip(player, sylvan.head(), null);
        checkStaves(player, true);
        wildwood.equip(player, wildwood.head(), null);
        checkHealing(player, 0, true);

        var iron = new ItemStack(Items.IRON_HELMET);
        var hood = MixedHelmetFactory.createPair(sylvan.head(), iron);
        var mask = MixedHelmetFactory.createPair(wildwood.head(), iron);
        var hybrid = MixedHelmetFactory.createPair(sylvan.head(), wildwood.head());
        var sylvanOutfit = siblings ? sylvan.withMixedSiblings(level) : sylvan;
        var wildwoodOutfit = siblings ? wildwood.withMixedSiblings(level) : wildwood;
        for (var root : List.of(hood.primary(), hood.inverse(), hybrid.primary(), hybrid.inverse())) {
            sylvanOutfit.equip(player, root, null);
            checkStaves(player, true);
        }
        for (var root : List.of(mask.primary(), mask.inverse(), hybrid.primary(), hybrid.inverse())) {
            wildwoodOutfit.equip(player, root, null);
            checkHealing(player, 0, true);
        }

        for (var missing : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            sylvanOutfit.equip(player, hybrid.primary(), missing);
            checkStaves(player, false);
            wildwoodOutfit.equip(player, hybrid.inverse(), missing);
            checkHealing(player, 0, false);
        }
        var suspended = hybrid.primary().copy();
        suspended.set(HelmetsContent.createSuspendedDataType(),
                SuspendedHelmetData.of(new CompoundTag(), new CompoundTag(), new CompoundTag()));
        for (var head : List.of(suspended, mask.primary())) {
            sylvanOutfit.equip(player, head, null);
            checkStaves(player, false);
        }
        for (var head : List.of(suspended, hood.primary())) {
            wildwoodOutfit.equip(player, head, null);
            checkHealing(player, 0, false);
        }
        wildwoodOutfit.equip(player, hybrid.primary(), null);
        checkHealing(player, 1, false);

        if (siblings && !Boolean.getBoolean("helmets.test.rootsTickFault")) {
            sylvanOutfit.equip(player, hybrid.primary(), null);
            checkJointTicks(player);
        }
    }

    private static void checkStaves(ServerPlayer player, boolean bonus) {
        for (boolean crystal : new boolean[]{false, true}) {
            player.removeAllEffects();
            player.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
            var mana = player.getData(RootsAttachments.MANA);
            mana.setMaxMana(40);
            mana.setMana(40);

            var staff = nativeItem(crystal ? "crystal_staff" : "staff");
            // The apple spell converts Poison into Regeneration with the resulting potency.
            var spell = new SpellData(2, 0, 0, "rootsclassic:apple");
            if (crystal) {
                NonNullList<SpellData> spells = NonNullList.create();
                spells.add(spell);
                staff.set(RootsComponents.SPELLS.get(), new SpellDataList(spells));
                staff.set(RootsComponents.SELECTED_SPELL.get(), 1);
            } else {
                staff.set(RootsComponents.SPELL.get(), spell);
                staff.set(RootsComponents.STAFF_USES.get(), new StaffUses(5, 5));
            }
            player.setItemSlot(EquipmentSlot.MAINHAND, staff);
            var head = player.getItemBySlot(EquipmentSlot.HEAD);
            var before = head.copy();
            staff.getItem().releaseUsing(staff, player.level(), player, staff.getUseDuration(player) - 20);
            var regeneration = player.getEffect(MobEffects.REGENERATION);
            int expected = (crystal ? 3 : 2) + (bonus ? 1 : 0);
            require(regeneration != null && regeneration.getAmplifier() == expected,
                    "Wrong native Sylvan potency for " + staff + " with " + head + ": expected " + expected
                            + ", got " + (regeneration == null ? "no effect" : regeneration.getAmplifier()));
            require(mana.getMana() == 24, "Root set check changed the spell's Terra cost");
            if (!crystal) {
                require(staff.get(RootsComponents.STAFF_USES.get()).uses() == 4, "Native staff usage changed");
            }
            require(ItemStack.matches(before, head), "Casting changed the helmet or its stored sources");
        }
    }

    private static void checkHealing(ServerPlayer player, int roll, boolean expected) {
        player.removeAllEffects();
        player.setHealth(10);
        player.getFoodData().setFoodLevel(0);
        player.tickCount = 1; // Avoid the unrelated periodic Terra event during the healing check.
        var head = player.getItemBySlot(EquipmentSlot.HEAD);
        var before = head.copy();
        try (var scope = RootsTickTestControl.begin(roll)) {
            NeoForge.EVENT_BUS.post(new EntityTickEvent.Pre(player));
            require(player.getHealth() == (expected ? 11 : 10), "Wrong native Wildwood healing for " + head);
            if (expected || roll == 1) {
                require(scope.bounds().equals(List.of(0)), "Native Wildwood healing must roll once for a full set");
            }
        }
        require(ItemStack.matches(before, head), "Healing changed the helmet or its stored sources");
    }

    private static void checkJointTicks(ServerPlayer player) {
        var slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        var mana = player.getData(RootsAttachments.MANA);
        mana.setMaxMana(40);
        mana.setMana(12);
        try (var scope = RootsTickTestControl.begin(0)) {
            for (var slot : slots) {
                var stack = player.getItemBySlot(slot);
                stack.setDamageValue(10);
                stack.inventoryTick(player.level(), player, slot);
                require(stack.getDamageValue() == 9, "Roots sibling repair proof did not coexist for " + slot);
            }
            require(scope.ticks() == 3 && scope.repairs() == 3 && scope.bounds().equals(List.of(80, 40, 80, 40, 80, 40))
                            && mana.getMana() == 15,
                    "Mixed Roots pieces did not each receive their own native tick");
        }
    }

    private record SetPieces(ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet) {
        void equip(ServerPlayer player, ItemStack helmet, EquipmentSlot missing) {
            player.setItemSlot(EquipmentSlot.HEAD, helmet.copy());
            player.setItemSlot(EquipmentSlot.CHEST, chest.copy());
            player.setItemSlot(EquipmentSlot.LEGS, legs.copy());
            player.setItemSlot(EquipmentSlot.FEET, feet.copy());
            if (missing != null) {
                player.setItemSlot(missing, ItemStack.EMPTY);
            }
        }

        SetPieces withMixedSiblings(ServerLevel level) {
            return new SetPieces(head, chest, mix(level, legs, new ItemStack(Items.DIAMOND_LEGGINGS)),
                    mix(level, feet, new ItemStack(Items.DIAMOND_BOOTS)));
        }

        private static ItemStack mix(ServerLevel level, ItemStack nativeItem, ItemStack vanillaItem) {
            var input = new WorkbenchInput(nativeItem, vanillaItem);
            var recipe = level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input, level).orElseThrow();
            var result = recipe.value().assemblePair(input, level.registryAccess());
            require(result.isComplete(), "Roots sibling recipes did not produce a pair for " + nativeItem);
            return result.primary();
        }
    }
}
