package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import games.alejandrocoria.mismatchedhelmets.data.MixedHelmetData;
import games.alejandrocoria.mismatchedhelmets.interaction.HelmetSmithing;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.ServiceLoader;

public interface JustDireHelmetComposition {
    JustDireHelmetComposition INSTANCE = ServiceLoader.load(JustDireHelmetComposition.class, JustDireHelmetComposition.class.getClassLoader())
            .findFirst().orElse(new JustDireHelmetComposition() {});

    default void prepare(@Nullable ItemStack previous, ItemStack output, MixedHelmetData data) {
    }

    default SmithingDecision smithing(ServerLevel level, ItemStack template, ItemStack root, ItemStack addition, MixedHelmetData data) {
        return SmithingDecision.PASS;
    }

    record SmithingDecision(boolean handled, Optional<HelmetSmithing.Result> result) {
        public static final SmithingDecision PASS = new SmithingDecision(false, Optional.empty());
        public static final SmithingDecision DENIED = new SmithingDecision(true, Optional.empty());
    }
}
