package games.alejandrocoria.mismatchedhelmets.compatibility.neovitae;

import games.alejandrocoria.mismatchedhelmets.config.CompositionRuleState;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.compatibility.neovitae.NeoVitaeHellforgedService;
import games.alejandrocoria.mismatchedthings.api.composition.ComponentPolicy;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class NeoVitaeHellforgedCompatibility {
    private static final Identifier MARKER = Identifier.fromNamespaceAndPath("neovitae", "hellforged");

    private NeoVitaeHellforgedCompatibility() {
    }

    public static void register(Item item) {
        NeoVitaeHellforgedService.INSTANCE.register(item, NeoVitaeHellforgedCompatibility::sources);
    }

    private static NeoVitaeHellforgedService.@Nullable Sources sources(ItemStack root, boolean client) {
        var data = MixedHelmetStructure.validData(root).orElse(null);
        if (data == null) {
            return null;
        }

        var rules = client ? CompositionRuleState.synchronizedPreview() : CompositionRuleState.server();
        if (rules == null) {
            return null;
        }
        return new NeoVitaeHellforgedService.Sources(data.left().source(), data.right().source(),
                rules.components().components().ruleFor(MARKER).policy() == ComponentPolicy.SHARE);
    }
}
