package games.alejandrocoria.mismatchedhelmets.client.render;

import net.minecraft.client.renderer.SubmitNodeCollector;

/** A source's recorded equipment passes, prepared before either half is submitted. */
public interface HelmetEquipmentCapture {
    boolean prepareSplit(boolean left);

    boolean prepareCompleteHead();

    void flush(SubmitNodeCollector destination);
}
