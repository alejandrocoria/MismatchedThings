package games.alejandrocoria.mismatchedhelmets.config;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;

import java.nio.file.Path;

public final class CompositionRulesLifecycle {
    private CompositionRulesLifecycle() {
    }

    public static void load(Path directory) {
        var snapshot = CompositionRules.load(directory);
        CompositionRuleState.installServer(snapshot);
        HelmetsContent.LOG.info("Loaded helmet composition rules: {} attributes, {} component declarations",
                snapshot.attributes().rules().size(), snapshot.components().declarations().size());
    }

    public static void stopped() {
        CompositionRuleState.installServer(CompositionRules.defaults());
    }
}
