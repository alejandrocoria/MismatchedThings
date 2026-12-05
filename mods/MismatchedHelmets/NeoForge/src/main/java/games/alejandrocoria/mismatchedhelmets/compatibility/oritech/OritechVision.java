package games.alejandrocoria.mismatchedhelmets.compatibility.oritech;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.concurrent.atomic.AtomicBoolean;

public final class OritechVision {
    private static final Identifier EXO_HELMET = Identifier.parse("oritech:exo_helmet");
    private static final AtomicBoolean REPORTED_RECEIVER = new AtomicBoolean();

    private OritechVision() {
    }

    public static Item resolveReceiver(Item original, EquipmentSlot slot, ItemStack from, ItemStack to, boolean equipping) {
        if (slot != EquipmentSlot.HEAD) {
            return original;
        }
        boolean mixedFrom = isMixedExo(from);
        boolean mixedTo = isMixedExo(to);
        if (!mixedFrom && !mixedTo) {
            return original;
        }

        var receiver = BuiltInRegistries.ITEM.getValue(EXO_HELMET);
        if (!(receiver instanceof OritechVisionReadiness proof)
                || !receiver.getClass().getName().equals("rearth.oritech.item.tools.armor.ExoArmorItem")
                || !proof.mismatchedhelmets$exoVisionReady()) {
            if (REPORTED_RECEIVER.compareAndSet(false, true)) {
                HelmetsContent.LOG.warn("Oritech mixed helmet Night Vision disabled: native Exo callbacks are unsupported");
            }
            return original;
        }

        if ((mixedFrom || from.is(receiver)) && (mixedTo || to.is(receiver))) {
            // The two guarded instanceof checks can skip the Exo callbacks for a continuous transition.
            return Items.AIR;
        }
        return (equipping ? mixedTo : mixedFrom) ? receiver : original;
    }

    private static boolean isMixedExo(ItemStack stack) {
        var data = MixedHelmetStructure.validData(stack).orElse(null);
        return data != null && (isExo(data.left().source()) || isExo(data.right().source()));
    }

    private static boolean isExo(ItemStack stack) {
        return EXO_HELMET.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }
}
