package games.alejandrocoria.mismatchedhelmets.compatibility.createfly;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.injection.InjectionPoint;
import org.spongepowered.asm.mixin.injection.struct.InjectionPointData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.concurrent.atomic.AtomicBoolean;

public final class CreateFlyDivingHeadCheck extends InjectionPoint {
    static final String DESCRIPTOR = "(Lnet/minecraft/world/entity/player/Player;)Z";
    private static final String PLAYER = "net/minecraft/world/entity/player/Player";
    private static final String SLOT = "net/minecraft/world/entity/EquipmentSlot";
    private static final String STACK = "net/minecraft/world/item/ItemStack";
    private static final String DIVING_HELMET = "com/zurrtum/create/content/equipment/armor/DivingHelmetItem";
    private static final AtomicBoolean WARNED = new AtomicBoolean();

    public CreateFlyDivingHeadCheck(InjectionPointData data) {
        super(data);
    }

    @Override
    public boolean find(String descriptor, InsnList instructions, Collection<AbstractInsnNode> nodes) {
        var match = DESCRIPTOR.equals(descriptor) ? findHeadCheck(instructions) : null;
        if (match == null) {
            if (WARNED.compareAndSet(false, true)) {
                HelmetsContent.LOG.warn("Create Fly's diving HEAD check is incompatible; mixed diving fire-set support disabled");
            }
            return false;
        }

        nodes.add(match);
        return true;
    }

    private static AbstractInsnNode findHeadCheck(InsnList instructions) {
        var code = new ArrayList<AbstractInsnNode>();
        for (var instruction : instructions) {
            if (instruction.getOpcode() >= 0 && instruction.getOpcode() != Opcodes.NOP) {
                code.add(instruction);
            }
        }

        AbstractInsnNode match = null;
        for (int at = 4; at + 1 < code.size(); at++) {
            // Bind the class check to the same stack read from HEAD, independent of call ordinals.
            if (code.get(at - 4) instanceof FieldInsnNode slot && slot.getOpcode() == Opcodes.GETSTATIC
                    && SLOT.equals(slot.owner) && "HEAD".equals(slot.name) && ("L" + SLOT + ";").equals(slot.desc)
                    && calls(code.get(at - 3), PLAYER, "getItemBySlot", "(L" + SLOT + ";)L" + STACK + ";")
                    && code.get(at - 2) instanceof VarInsnNode store && store.getOpcode() == Opcodes.ASTORE
                    && code.get(at - 1) instanceof VarInsnNode load && load.getOpcode() == Opcodes.ALOAD && load.var == store.var
                    && calls(code.get(at), STACK, "getItem", "()Lnet/minecraft/world/item/Item;")
                    && code.get(at + 1) instanceof TypeInsnNode type && type.getOpcode() == Opcodes.INSTANCEOF
                    && DIVING_HELMET.equals(type.desc)) {
                if (match != null) {
                    return null;
                }
                match = code.get(at);
            }
        }
        return match;
    }

    private static boolean calls(AbstractInsnNode node, String owner, String name, String descriptor) {
        return node instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKEVIRTUAL
                && owner.equals(call.owner) && name.equals(call.name) && descriptor.equals(call.desc);
    }
}
