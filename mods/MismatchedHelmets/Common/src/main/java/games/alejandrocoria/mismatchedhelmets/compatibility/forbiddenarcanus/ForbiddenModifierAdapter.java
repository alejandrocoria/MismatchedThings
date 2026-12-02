package games.alejandrocoria.mismatchedhelmets.compatibility.forbiddenarcanus;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.interaction.HelmetSmithing;
import games.alejandrocoria.mismatchedthings.api.compatibility.forbiddenarcanus.ForbiddenModifierService;
import games.alejandrocoria.mismatchedthings.api.compatibility.forbiddenarcanus.ForbiddenModifiers;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ForbiddenModifierAdapter {
    private static final AtomicBoolean WARNED = new AtomicBoolean();

    private ForbiddenModifierAdapter() {
    }

    public static ItemStack finish(ItemStack output, HolderLookup.@Nullable Provider registries) {
        var state = output.getOrDefault(HelmetsContent.forbiddenModifiersType(), ForbiddenModifiers.EMPTY);
        var result = ForbiddenModifierService.INSTANCE.finish(output, state, registries);
        if (!state.equals(result.getOrDefault(HelmetsContent.forbiddenModifiersType(), ForbiddenModifiers.EMPTY))) {
            throw new IllegalArgumentException("Native modifier application changed mixed helmet authority");
        }
        return result;
    }

    public static SmithingDecision smithing(ServerLevel level, ItemStack template, ItemStack root, ItemStack addition) {
        var data = MixedHelmetStructure.validData(root).orElse(null);
        if (data == null) {
            return SmithingDecision.PASS;
        }
        try {
            var current = root.getOrDefault(HelmetsContent.forbiddenModifiersType(), ForbiddenModifiers.EMPTY);
            var decision = ForbiddenModifierService.INSTANCE.smithing(level, template, root, addition, current,
                    List.of(data.left().source(), data.right().source()));
            if (decision.match().isEmpty()) {
                return decision.handled() ? SmithingDecision.DENIED : SmithingDecision.PASS;
            }

            var match = decision.match().orElseThrow();
            var output = root.copy();
            output.set(HelmetsContent.forbiddenModifiersType(), match.modifiers());
            var finalized = finish(output, level.registryAccess());
            if (MixedHelmetStructure.validData(finalized).isEmpty()) {
                throw new IllegalArgumentException("Modifier smithing changed mixed helmet structure");
            }
            return new SmithingDecision(true, Optional.of(new HelmetSmithing.Result(finalized, match.recipe(), null)));
        } catch (RuntimeException | LinkageError failure) {
            if (WARNED.compareAndSet(false, true)) {
                HelmetsContent.LOG.warn("Forbidden Arcanus mixed helmet smithing refused: {}", failure.toString());
            }
            return SmithingDecision.DENIED;
        }
    }

    public record SmithingDecision(boolean handled, Optional<HelmetSmithing.Result> result) {
        private static final SmithingDecision PASS = new SmithingDecision(false, Optional.empty());
        private static final SmithingDecision DENIED = new SmithingDecision(true, Optional.empty());
    }
}
