package games.alejandrocoria.mismatchedhelmets.config;

import java.util.Objects;

public final class CompositionRuleState {
    private static volatile CompositionRules server = CompositionRules.defaults();

    private CompositionRuleState() {
    }

    public static CompositionRules server() {
        return server;
    }

    public static void installServer(CompositionRules rules) {
        server = Objects.requireNonNull(rules, "rules");
    }
}
