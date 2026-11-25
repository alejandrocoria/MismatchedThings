package games.alejandrocoria.mismatchedhelmets.test;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.List;

interface ViewerProbe {
    boolean ready();
    List<Cycle> cycles();
    void open();
    void verifyCategories();
    void verifyUsages(List<ItemStack> mixed);
    void verifyOutputTooltips();

    record Cycle(List<ItemStack> left, List<ItemStack> right, List<ItemStack> primary, List<ItemStack> inverse) {
        String owner() {
            return BuiltInRegistries.ITEM.getKey(primary.getFirst().getItem()).getNamespace();
        }
    }
}
