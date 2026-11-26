package games.alejandrocoria.mismatchedhelmets.test;

import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.AllItems;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRules;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

final class DivingFixtures {
    static final int AIR = 120;

    private DivingFixtures() {
    }

    static List<Head> heads() {
        var heads = new ArrayList<Head>();
        heads.add(new Head("native copper diving", new ItemStack(AllItems.COPPER_DIVING_HELMET), true, false));
        heads.add(new Head("native netherite diving", new ItemStack(AllItems.NETHERITE_DIVING_HELMET), true, true));
        heads.add(new Head("vanilla netherite", new ItemStack(Items.NETHERITE_HELMET), false, false));
        addBoth(heads, "copper diving + iron", AllItems.COPPER_DIVING_HELMET, Items.IRON_HELMET, true, false);
        addBoth(heads, "netherite diving + iron", AllItems.NETHERITE_DIVING_HELMET, Items.IRON_HELMET, true, false);
        addBoth(heads, "netherite diving + netherite", AllItems.NETHERITE_DIVING_HELMET, Items.NETHERITE_HELMET, true, true);
        addBoth(heads, "iron + gold", Items.IRON_HELMET, Items.GOLDEN_HELMET, false, false);
        return heads;
    }

    static ItemStack tank(Item item, int air) {
        var tank = new ItemStack(item);
        tank.set(AllDataComponents.BACKTANK_AIR, air);
        return tank;
    }

    static ItemStack resistantMixedHelmet(List<Head> heads) {
        return heads.stream().filter(head -> head.lava() && MixedHelmetStructure.validData(head.stack()).isPresent())
                .findFirst().orElseThrow().stack();
    }

    private static void addBoth(List<Head> heads, String name, Item first, Item second, boolean water, boolean lava) {
        var pair = MixedHelmetFactory.createPair(new ItemStack(first), new ItemStack(second), CompositionRules.defaults());
        heads.add(new Head(name + " (left)", pair.primary(), water, lava));
        heads.add(new Head(name + " (right)", pair.inverse(), water, lava));
    }

    record Head(String label, ItemStack stack, boolean water, boolean lava) {
    }
}
