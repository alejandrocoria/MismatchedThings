package games.alejandrocoria.mismatchedleggings.attribute;

import games.alejandrocoria.mismatchedthings.api.composition.AttributePolicy;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public record AttributeRuleSet(AttributePolicy fallback, Map<Identifier, AttributePolicy> rules) {
    public AttributeRuleSet {
        Objects.requireNonNull(fallback, "fallback");
        var copy = new LinkedHashMap<Identifier, AttributePolicy>();
        rules.forEach((id, policy) -> copy.put(
                Objects.requireNonNull(id, "attribute ID"), Objects.requireNonNull(policy, "attribute policy")));
        rules = Collections.unmodifiableMap(copy);
    }

    public AttributePolicy policyFor(Identifier attributeId) {
        return rules.getOrDefault(attributeId, fallback);
    }
}
