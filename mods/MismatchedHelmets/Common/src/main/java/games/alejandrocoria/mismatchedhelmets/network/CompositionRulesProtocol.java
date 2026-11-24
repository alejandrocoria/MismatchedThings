package games.alejandrocoria.mismatchedhelmets.network;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import net.minecraft.resources.Identifier;

/** Wire revision, independent of Helmets releases and other family products. */
public final class CompositionRulesProtocol {
    public static final String REVISION = "1";
    public static final Identifier READY_ID = Identifier.fromNamespaceAndPath(HelmetsContent.MOD_ID, "ready_v" + REVISION);
    public static final Identifier RULES_ID = Identifier.fromNamespaceAndPath(HelmetsContent.MOD_ID, "rules_v" + REVISION);

    private CompositionRulesProtocol() {
    }
}
