package games.alejandrocoria.mismatchedhelmets.content;

import games.alejandrocoria.mismatchedhelmets.data.MixedHelmetData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

import java.util.Objects;
import java.util.Optional;

/** Owns structural root fields independently of tag admission and composition policies. */
public final class MixedHelmetStructure {
    public enum State { BARE, MALFORMED, VALID }

    private static final String NAME_KEY = "item.mismatchedhelmets.mixed_helmet";

    private MixedHelmetStructure() {
    }

    public static boolean isMixedItem(ItemStack stack) {
        return stack != null && stack.getItem() instanceof MixedHelmetItem;
    }

    public static State classify(ItemStack stack) {
        if (!isMixedItem(stack) || stack.getCount() != 1 || ItemStack.validateStrict(stack).isError()) {
            return State.MALFORMED;
        }

        var data = stack.get(HelmetsContent.mixedHelmetDataType());
        if (data == null) {
            return stack.has(DataComponents.EQUIPPABLE) ? State.MALFORMED : State.BARE;
        }

        return stack.getMaxStackSize() == 1
                && HelmetsContent.MIXED_HELMET_ID.equals(stack.get(DataComponents.ITEM_MODEL))
                && Component.translatable(NAME_KEY).equals(stack.get(DataComponents.ITEM_NAME))
                && projectEquipment(data).equals(stack.get(DataComponents.EQUIPPABLE)) ? State.VALID : State.MALFORMED;
    }

    public static Optional<MixedHelmetData> validData(ItemStack stack) {
        return classify(stack) == State.VALID
                ? Optional.of(stack.get(HelmetsContent.mixedHelmetDataType())) : Optional.empty();
    }

    public static boolean canEquip(ItemStack stack) {
        return classify(stack) == State.VALID;
    }

    /** Apply after any owner-effective components have been projected onto the root. */
    public static void apply(ItemStack root, MixedHelmetData data) {
        if (!isMixedItem(root) || root.getCount() != 1) {
            throw new IllegalArgumentException("Structural fields require a single mixed helmet root");
        }
        var equipment = projectEquipment(Objects.requireNonNull(data, "data"));

        root.set(DataComponents.MAX_STACK_SIZE, 1);
        root.set(DataComponents.ITEM_NAME, Component.translatable(NAME_KEY));
        root.set(DataComponents.ITEM_MODEL, HelmetsContent.MIXED_HELMET_ID);
        root.set(DataComponents.EQUIPPABLE, equipment);
        root.set(HelmetsContent.mixedHelmetDataType(), data);
        ItemStack.validateStrict(root).getOrThrow();
    }

    public static Equippable projectEquipment(MixedHelmetData data) {
        var owner = data.left().source().get(DataComponents.EQUIPPABLE);
        var other = data.right().source().get(DataComponents.EQUIPPABLE);
        var sound = owner.equipSound();
        if ("minecraft".equals(sound.value().location().getNamespace())
                && !"minecraft".equals(other.equipSound().value().location().getNamespace())) {
            sound = other.equipSound();
        }
        return new Equippable(EquipmentSlot.HEAD, sound, owner.assetId(), Optional.empty(), owner.allowedEntities(),
                owner.dispensable(), owner.swappable(), owner.damageOnHurt(), owner.equipOnInteract(),
                owner.canBeSheared(), owner.shearingSound());
    }
}
