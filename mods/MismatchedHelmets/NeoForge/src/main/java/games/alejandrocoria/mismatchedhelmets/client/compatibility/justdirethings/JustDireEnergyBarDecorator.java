package games.alejandrocoria.mismatchedhelmets.client.compatibility.justdirethings;

import games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings.JustDireHelmetState;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.transfer.access.ItemAccess;

/** The cyan FE row moves around the ordinary durability bar. */
public final class JustDireEnergyBarDecorator implements IItemDecorator {
    public static final JustDireEnergyBarDecorator INSTANCE = new JustDireEnergyBarDecorator();
    private boolean failed;

    private JustDireEnergyBarDecorator() {
    }

    @Override
    public boolean render(GuiGraphicsExtractor graphics, Font font, ItemStack root, int x, int y) {
        if (failed) {
            return false;
        }

        int width;
        int offset;
        try {
            var receiver = JustDireHelmetState.nativeHelmet(root);
            var storage = receiver == null ? null : ItemAccess.forStack(root).getCapability(Capabilities.Energy.ITEM);
            if (storage == null || storage.getCapacityAsLong() <= 0 || !receiver.isBarVisible(root)) {
                return false;
            }
            width = receiver.getBarWidth(root);
            if (width < 0 || width > 13) {
                throw new IllegalStateException("Unexpected native FE bar width: " + width);
            }
            offset = root.isBarVisible() ? 10 : 13;
        } catch (RuntimeException | LinkageError failure) {
            failed = true;
            HelmetsContent.LOG.warn("Just Dire Things helmet energy bar unavailable", failure);
            return false;
        }

        graphics.fill(x + 2, y + offset, x + 15, y + offset + 2, 0xFF000000);
        if (width > 0) {
            graphics.fill(x + 2, y + offset, x + 2 + width, y + offset + 1, 0xFF40CFFF);
        }
        return true;
    }
}
