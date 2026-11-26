package games.alejandrocoria.mismatchedleggings.config;

import games.alejandrocoria.mismatchedleggings.attribute.AttributeRuleDefaults;
import games.alejandrocoria.mismatchedleggings.attribute.AttributeRuleSet;
import games.alejandrocoria.mismatchedleggings.component.ComponentRuleDefaults;
import games.alejandrocoria.mismatchedleggings.component.ComponentRules;
import games.alejandrocoria.mismatchedleggings.content.LeggingsContent;
import games.alejandrocoria.mismatchedthings.api.config.TomlConfigIO;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.Objects;

/** One immutable snapshot, installed atomically by the server lifecycle or client synchronization. */
public record CompositionRules(AttributeRuleSet attributes, ComponentRules components) {
    public static final String ATTRIBUTES_FILE = LeggingsContent.MOD_ID + "-attributes.toml";
    public static final String COMPONENTS_FILE = LeggingsContent.MOD_ID + "-components.toml";

    public CompositionRules {
        Objects.requireNonNull(attributes, "attributes");
        Objects.requireNonNull(components, "components");
    }

    public static CompositionRules defaults() {
        return new CompositionRules(AttributeRuleDefaults.ruleSet(), ComponentRuleDefaults.state());
    }

    public static CompositionRules load(Path directory) {
        var files = new TomlConfigIO(LeggingsContent.LOG);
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
