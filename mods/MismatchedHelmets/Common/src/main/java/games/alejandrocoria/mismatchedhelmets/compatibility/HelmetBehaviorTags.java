package games.alejandrocoria.mismatchedhelmets.compatibility;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.compatibility.neovitae.NeoVitaeHellforgedService;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class HelmetBehaviorTags {
    private static final TagKey<Item> CRYSTALITE_SET =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("betterend", "armor_set/crystalite"));
    private static final TagKey<Item> SENTIENT_SET =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("neovitae", "sentient_upgrade_set/sentient"));
    private static final TagKey<Item> SENTIENT_UPGRADE_SET =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("neovitae", "sentient_upgrade_set"));
    private static final TagKey<Item> SPIRITUS_CAPABLE =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("neovitae", "spiritus_capable"));
    private static final TagKey<Item> HELLFORGEABLE =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("neovitae", "hellforgeable"));

    private HelmetBehaviorTags() {
    }

    public static boolean projects(ItemStack stack, TagKey<?> tag) {
        if (ItemTags.PIGLIN_SAFE_ARMOR.equals(tag)) {
            return hasSourceTag(stack, ItemTags.PIGLIN_SAFE_ARMOR);
        }
        if (ItemTags.FREEZE_IMMUNE_WEARABLES.equals(tag)) {
            return hasSourceTag(stack, ItemTags.FREEZE_IMMUNE_WEARABLES);
        }
        if (CRYSTALITE_SET.equals(tag)) {
            return hasSourceTag(stack, CRYSTALITE_SET);
        }
        if (SENTIENT_SET.equals(tag)) {
            return hasSourceTag(stack, SENTIENT_SET);
        }
        if (SENTIENT_UPGRADE_SET.equals(tag)) {
            return hasSourceTag(stack, SENTIENT_UPGRADE_SET);
        }
        if (SPIRITUS_CAPABLE.equals(tag)) {
            return hasSourceTag(stack, SPIRITUS_CAPABLE);
        }
        if (HELLFORGEABLE.equals(tag)) {
            return NeoVitaeHellforgedService.INSTANCE.projects(stack);
        }
        return false;
    }

    private static boolean hasSourceTag(ItemStack stack, TagKey<Item> tag) {
        var data = MixedHelmetStructure.validData(stack).orElse(null);
        return data != null && (data.left().source().is(tag) || data.right().source().is(tag));
    }
}
