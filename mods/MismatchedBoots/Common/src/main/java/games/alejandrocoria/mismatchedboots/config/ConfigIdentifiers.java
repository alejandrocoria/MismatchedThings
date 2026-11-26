package games.alejandrocoria.mismatchedboots.config;

import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

final class ConfigIdentifiers {
    private ConfigIdentifiers() {
    }

    static @Nullable Identifier parseExplicitIdentifier(String value) {
        int separator = value.indexOf(':');
        if (separator <= 0 || separator != value.lastIndexOf(':') || separator == value.length() - 1) {
            return null;
        }
        return Identifier.tryParse(value);
    }
}
