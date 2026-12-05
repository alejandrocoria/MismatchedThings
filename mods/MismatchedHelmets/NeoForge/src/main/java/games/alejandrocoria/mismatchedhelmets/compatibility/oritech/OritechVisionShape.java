package games.alejandrocoria.mismatchedhelmets.compatibility.oritech;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;

final class OritechVisionShape implements Opcodes {
    static final String DISPATCH = "rearth/oritech/item/tools/util/ArmorEventHandler";
    static final String EXO = "rearth/oritech/item/tools/armor/ExoArmorItem";
    private static final String ADAPTER = "games/alejandrocoria/mismatchedhelmets/compatibility/oritech/OritechVision";
    private static final String PROOF = "mismatchedhelmets$exoVisionReady";
    private static final String SLOT = "net/minecraft/world/entity/EquipmentSlot";
    private static final String PLAYER = "net/minecraft/world/entity/player/Player";
    private static final String ITEM = "net/minecraft/world/item/Item";
    private static final String STACK = ITEM + "Stack";
    private static final String LIVING = "net/minecraft/world/entity/LivingEntity";
    private static final String EFFECT = "net/minecraft/world/effect/MobEffectInstance";
    private static final String HOLDER = "net/minecraft/core/Holder";
    private static final String CALLBACK = "(L" + PLAYER + ";L" + STACK + ";)V";

    private OritechVisionShape() {
    }

    static boolean extendDispatch(ClassNode owner) {
        var method = method(owner, "processEvent", "(L" + LIVING + ";L" + SLOT + ";L" + STACK + ";L" + STACK + ";)V");
        if (!api(method, true)) {
            return false;
        }
        var code = code(method);
        if (writes(code, 0, 4, 0, code.size()) || code.stream().anyMatch(instruction -> instruction instanceof MethodInsnNode call
                && call.owner.equals(ADAPTER))) {
            return false;
        }

        int from = receiverLookup(code, 2, "onUnequipped");
        int to = receiverLookup(code, 3, "onEquipped");
        if (from < 0 || to <= from + 11 || !samePlayer(code, from, to)) {
            return false;
        }

        // Publish both receiver edits together. The native dispatcher still owns the callback branches and order.
        insertReceiver(method, code.get(from), false);
        insertReceiver(method, code.get(to), true);
        method.maxStack += 4;
        return true;
    }

    static boolean publishReceiverProof(ClassNode owner) {
        var proof = method(owner, PROOF, "()Z");
        if (proof == null || (proof.access & (ACC_STATIC | ACC_ABSTRACT | ACC_NATIVE)) != 0) {
            return false;
        }
        var original = code(proof);
        boolean ready = proof.access == ACC_PUBLIC && proof.tryCatchBlocks.isEmpty() && original.size() == 2
                && original.getFirst().getOpcode() == ICONST_0 && original.getLast().getOpcode() == IRETURN
                && ITEM.equals(owner.superName) && owner.interfaces.contains(DISPATCH)
                && callback(owner, "onEquipped", true) && callback(owner, "onUnequipped", false);

        proof.instructions.clear();
        proof.instructions.add(new InsnNode(ready ? ICONST_1 : ICONST_0));
        proof.instructions.add(new InsnNode(IRETURN));
        proof.tryCatchBlocks.clear();
        proof.localVariables = null;
        proof.visibleLocalVariableAnnotations = null;
        proof.invisibleLocalVariableAnnotations = null;
        proof.maxStack = 1;
        proof.maxLocals = 1;
        return ready;
    }

    private static int receiverLookup(List<AbstractInsnNode> code, int argument, String callback) {
        int found = -1;
        int uses = 0;
        for (int i = 0; i < code.size(); i++) {
            if (call(code.get(i), INVOKEINTERFACE, DISPATCH, callback, CALLBACK)) {
                uses++;
            }
            if (i == 0 || i + 11 >= code.size() || !var(code.get(i - 1), ALOAD, argument)
                    || !call(code.get(i), INVOKEVIRTUAL, STACK, "getItem", "()L" + ITEM + ";")
                    || !(code.get(i + 1) instanceof VarInsnNode receiver) || receiver.getOpcode() != ASTORE
                    || receiver.var < 4 || !var(code.get(i + 2), ALOAD, receiver.var)
                    || !type(code.get(i + 3), INSTANCEOF, DISPATCH)
                    || !(code.get(i + 4) instanceof JumpInsnNode none) || none.getOpcode() != IFEQ
                    || !var(code.get(i + 5), ALOAD, receiver.var) || !type(code.get(i + 6), CHECKCAST, DISPATCH)
                    || !(code.get(i + 7) instanceof VarInsnNode handler) || handler.getOpcode() != ASTORE
                    || handler.var < 4 || !var(code.get(i + 8), ALOAD, handler.var)
                    || !var(code.get(i + 10), ALOAD, argument)
                    || !call(code.get(i + 11), INVOKEINTERFACE, DISPATCH, callback, CALLBACK)
                    || next(code.get(i + 11)) == null || next(code.get(i + 11)) != next(none.label)) {
                continue;
            }
            if (found >= 0) {
                return -1;
            }
            found = i;
        }
        return uses == 1 ? found : -1;
    }

    private static boolean samePlayer(List<AbstractInsnNode> code, int from, int to) {
        if (!(code.get(from + 9) instanceof VarInsnNode actor) || actor.getOpcode() != ALOAD || actor.var < 4
                || !var(code.get(to + 9), ALOAD, actor.var)) {
            return false;
        }
        for (int i = 2; i < from - 1; i++) {
            if (var(code.get(i - 2), ALOAD, 0) && type(code.get(i - 1), CHECKCAST, PLAYER)
                    && var(code.get(i), ASTORE, actor.var)) {
                return !writes(code, actor.var, actor.var + 1, i + 1, to + 10);
            }
        }
        return false;
    }

    private static void insertReceiver(MethodNode method, AbstractInsnNode lookup, boolean equipping) {
        var hook = new InsnList();
        hook.add(new VarInsnNode(ALOAD, 1));
        hook.add(new VarInsnNode(ALOAD, 2));
        hook.add(new VarInsnNode(ALOAD, 3));
        hook.add(new InsnNode(equipping ? ICONST_1 : ICONST_0));
        hook.add(new MethodInsnNode(INVOKESTATIC, ADAPTER, "resolveReceiver",
                "(L" + ITEM + ";L" + SLOT + ";L" + STACK + ";L" + STACK + ";Z)L" + ITEM + ";", false));
        method.instructions.insert(lookup, hook);
    }

    private static boolean callback(ClassNode owner, String name, boolean equip) {
        var method = method(owner, name, CALLBACK);
        if (!api(method, false)) {
            return false;
        }
        int effectCalls = 0;
        int nightVision = 0;
        for (var instruction : code(method)) {
            if (instruction instanceof VarInsnNode local && local.var == 2
                    || instruction instanceof IincInsnNode increment && increment.var == 2) {
                return false;
            }
            if (instruction instanceof FieldInsnNode field && field.getOpcode() == GETSTATIC
                    && field.owner.equals("net/minecraft/world/effect/MobEffects") && field.name.equals("NIGHT_VISION")
                    && field.desc.equals("L" + HOLDER + ";")) {
                nightVision++;
            }
            if (!(instruction instanceof MethodInsnNode)) {
                continue;
            }
            if (call(instruction, INVOKEVIRTUAL, PLAYER, equip ? "addEffect" : "removeEffect",
                    "(L" + (equip ? EFFECT : HOLDER) + ";)Z")) {
                effectCalls++;
            } else if (!call(instruction, INVOKEVIRTUAL, EXO, "getEquipmentSlot", "()L" + SLOT + ";")
                    && !(equip && call(instruction, INVOKESPECIAL, EFFECT, "<init>", "(L" + HOLDER + ";IIZZZ)V"))) {
                return false;
            }
        }
        return effectCalls == 1 && nightVision == 1;
    }

    private static boolean api(MethodNode method, boolean isStatic) {
        int flags = ACC_PUBLIC | (isStatic ? ACC_STATIC : 0);
        return method != null && (method.access & (ACC_PUBLIC | ACC_STATIC | ACC_ABSTRACT | ACC_NATIVE)) == flags;
    }

    private static boolean writes(List<AbstractInsnNode> code, int first, int limit, int start, int end) {
        for (int i = start; i < end; i++) {
            var instruction = code.get(i);
            if (instruction instanceof VarInsnNode local && local.var >= first && local.var < limit
                    && local.getOpcode() >= ISTORE && local.getOpcode() <= ASTORE
                    || instruction instanceof IincInsnNode increment && increment.var >= first && increment.var < limit) {
                return true;
            }
        }
        return false;
    }

    private static boolean var(AbstractInsnNode node, int opcode, int local) {
        return node instanceof VarInsnNode variable && variable.getOpcode() == opcode && variable.var == local;
    }

    private static boolean call(AbstractInsnNode node, int opcode, String owner, String name, String descriptor) {
        return node instanceof MethodInsnNode method && method.getOpcode() == opcode && method.owner.equals(owner)
                && method.name.equals(name) && method.desc.equals(descriptor) && method.itf == (opcode == INVOKEINTERFACE);
    }

    private static boolean type(AbstractInsnNode node, int opcode, String name) {
        return node instanceof TypeInsnNode type && type.getOpcode() == opcode && type.desc.equals(name);
    }

    private static MethodNode method(ClassNode owner, String name, String descriptor) {
        var matches = owner.methods.stream().filter(method -> method.name.equals(name) && method.desc.equals(descriptor)).toList();
        return matches.size() == 1 ? matches.getFirst() : null;
    }

    private static List<AbstractInsnNode> code(MethodNode method) {
        var code = new ArrayList<AbstractInsnNode>();
        for (var instruction : method.instructions) {
            if (instruction.getOpcode() >= 0 && instruction.getOpcode() != NOP) {
                code.add(instruction);
            }
        }
        return code;
    }

    private static AbstractInsnNode next(AbstractInsnNode node) {
        do {
            node = node.getNext();
        } while (node != null && (node.getOpcode() < 0 || node.getOpcode() == NOP));
        return node;
    }
}
