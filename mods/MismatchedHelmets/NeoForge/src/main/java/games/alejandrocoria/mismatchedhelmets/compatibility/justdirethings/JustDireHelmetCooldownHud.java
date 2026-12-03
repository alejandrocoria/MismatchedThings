package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public final class JustDireHelmetCooldownHud {
    private JustDireHelmetCooldownHud() {
    }

    public static ItemStack hudView(ItemStack root, EquipmentSlot slot) {
        if (slot != EquipmentSlot.HEAD) {
            return root;
        }
        var item = JustDireHelmetState.nativeHelmet(root);
        if (item == null) {
            return root;
        }

        var stupefy = JustDireStupefy.hudClock(root, item);
        var debuffRemover = JustDireHelmetAction.DEBUFF_REMOVER.hudClock(root, item);
        var noAi = JustDireHelmetAction.NO_AI.hudClock(root, item);
        if (stupefy == null && debuffRemover == null && noAi == null) {
            return root;
        }

        // The native overlay draws cooldowns in component list order.
        var clocks = Stream.of(stupefy, debuffRemover, noAi).filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(Entry::index)).toList();
        var view = new ItemStack(item);
        view.set(clocks.getFirst().type, clocks.stream().map(Entry::record).toList());
        return view;
    }

    record Entry(DataComponentType<List<Object>> type, int index, Object record) {
    }
}
