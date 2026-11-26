package games.alejandrocoria.mismatchedleggings.component;

import games.alejandrocoria.mismatchedthings.api.composition.ComponentPolicy;
import games.alejandrocoria.mismatchedthings.api.composition.ComponentRule;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public record ComponentRuleSet(Map<Identifier, ComponentRule> rules) {
    private static final ComponentRule OWNER = ComponentRule.of(ComponentPolicy.OWNER);

    public ComponentRuleSet {
        var copy = new LinkedHashMap<Identifier, ComponentRule>();
        rules.forEach((id, rule) -> copy.put(
                Objects.requireNonNull(id, "component ID"),
                Objects.requireNonNull(rule, "component rule")));
        rules = Collections.unmodifiableMap(copy);
    }

    public ComponentRule ruleFor(Identifier componentId) {
        return rules.getOrDefault(componentId, OWNER);
    }
}
