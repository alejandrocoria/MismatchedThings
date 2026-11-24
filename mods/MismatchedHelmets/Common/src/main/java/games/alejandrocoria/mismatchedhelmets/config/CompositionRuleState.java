package games.alejandrocoria.mismatchedhelmets.config;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

/** Server authority and client preview stay separate in an integrated server. */
public final class CompositionRuleState {
    private static volatile CompositionRules server = CompositionRules.defaults();
    private static volatile @Nullable CompositionRules synchronizedPreview;

    private CompositionRuleState() {
    }

    public static CompositionRules server() {
        return server;
    }

    public static void installServer(CompositionRules rules) {
        server = Objects.requireNonNull(rules, "rules");
    }

    public static @Nullable CompositionRules synchronizedPreview() {
        return synchronizedPreview;
    }

    public static void installPreview(CompositionRules rules) {
        synchronizedPreview = Objects.requireNonNull(rules, "rules");
    }

    public static void resetPreview() {
        synchronizedPreview = null;
    }
}
