package games.alejandrocoria.mismatchedhelmets.client.compatibility.oritech;

/** Optional client state attachment, cleared/replaced for every native extraction. */
public interface OritechRenderState {
    OritechHelmetEquipmentSource.Frame mismatchedhelmets$exoFrame();

    void mismatchedhelmets$exoFrame(OritechHelmetEquipmentSource.Frame frame);
}
