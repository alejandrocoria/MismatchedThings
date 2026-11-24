package games.alejandrocoria.mismatchedhelmets.config;

import games.alejandrocoria.mismatchedhelmets.attribute.AttributeRuleDefaults;
import games.alejandrocoria.mismatchedhelmets.attribute.AttributeRuleSet;
import games.alejandrocoria.mismatchedhelmets.component.ComponentRuleDefaults;
import games.alejandrocoria.mismatchedhelmets.component.ComponentRules;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedthings.api.config.TomlConfigIO;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.Objects;

/** One snapshot of the rules used to construct both orientations. */
public record CompositionRules(AttributeRuleSet attributes, ComponentRules components) {
    public static final String ATTRIBUTES_FILE = HelmetsContent.MOD_ID + "-attributes.toml";
    public static final String COMPONENTS_FILE = HelmetsContent.MOD_ID + "-components.toml";

    public CompositionRules {
        Objects.requireNonNull(attributes, "attributes");
        Objects.requireNonNull(components, "components");
    }

    public static CompositionRules defaults() {
        return new CompositionRules(AttributeRuleDefaults.ruleSet(), ComponentRuleDefaults.state());
    }

    public static CompositionRules load(Path directory) {
        var files = new TomlConfigIO(HelmetsContent.LOG);
        var attributes = new AttributeRulesConfigPart();
        var components = new ComponentRulesConfigPart();
        files.load(directory.resolve(ATTRIBUTES_FILE), attributes);
        files.load(directory.resolve(COMPONENTS_FILE), components);
        return new CompositionRules(attributes.resolved(), components.resolved());
    }

    static @Nullable Identifier parseExplicitIdentifier(String value) {
        int separator = value.indexOf(':');
        if (separator <= 0 || separator != value.lastIndexOf(':') || separator == value.length() - 1) {
            return null;
        }
        return Identifier.tryParse(value);
    }
}
