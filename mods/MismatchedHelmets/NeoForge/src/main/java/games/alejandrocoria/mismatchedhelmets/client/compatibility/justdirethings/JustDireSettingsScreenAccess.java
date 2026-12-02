package games.alejandrocoria.mismatchedhelmets.client.compatibility.justdirethings;

import net.minecraft.world.item.ItemStack;

/** Access only to the actual native selection, never a projected inventory/tool identity. */
public interface JustDireSettingsScreenAccess {
    ItemStack mismatchedhelmets$jdtTool();

    int mismatchedhelmets$jdtSlot();

    boolean mismatchedhelmets$jdtReady();

    void mismatchedhelmets$jdtTool(ItemStack root);

    void mismatchedhelmets$jdtClear();
}
