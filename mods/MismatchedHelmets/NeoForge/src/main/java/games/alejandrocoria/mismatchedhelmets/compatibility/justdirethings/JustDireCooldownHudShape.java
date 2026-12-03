package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Proves the local slot-read and cooldown-consumer flow before enabling the HEAD projection. */
final class JustDireCooldownHudShape implements Opcodes {
    static final String HUD = "com/direwolf20/justdirethings/client/overlays/AbilityCooldownOverlay";
    private static final String PLAYER = "net/minecraft/world/entity/player/Player";
    private static final String ITEM_STACK = "net/minecraft/world/item/ItemStack";
    private static final String STACK = "L" + ITEM_STACK + ";";
    private static final String SLOT = "Lnet/minecraft/world/entity/EquipmentSlot;";
    private static final String OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;";
    private static final String JDT = "com/direwolf20/justdirethings/common/items/";
    private static final String PARAMS = JDT + "interfaces/AbilityParams";
    private static final String RENDER = "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V";
    private static final String PROJECTION = "(" + STACK + SLOT + ")" + STACK;
    private static final String READY = "mismatchedhelmets$cooldownHudReady";
    private static final String HANDLER = "mismatchedhelmets$cooldownHudView";
    private static final String MIXIN = "games.alejandrocoria.mismatchedhelmets.mixin.compatibility.justdirethings.JustDireCooldownHudMixin";
    private static final String VIEW = "games/alejandrocoria/mismatchedhelmets/compatibility/justdirethings/JustDireHelmetCooldownHud";

    private JustDireCooldownHudShape() {
    }

    static boolean entry(ClassNode node) throws AnalyzerException {
        var render = render(node);
        if (render == null) {
            return false;
        }
        MethodInsnNode read = null;
        for (var instruction : render.instructions) {
            if (instruction instanceof MethodInsnNode call && nativeRead(call)) {
                if (read != null) {
                    return false;
                }
                read = call;
            }
        }
        return read != null && new Flow(node, render).consumes(read);
    }

    static boolean publish(ClassNode node) {
        try {
            var render = render(node);
            var ready = method(node, READY, "()Z");
            if (ready == null || !owned(ready)) {
                return false;
            }
            var readiness = code(ready);
            boolean intact = ready.access == (ACC_PRIVATE | ACC_STATIC) && readiness.size() == 2
                    && readiness.get(0).getOpcode() == ICONST_0 && readiness.get(1).getOpcode() == IRETURN;
            ready.instructions.clear();
            ready.instructions.add(new InsnNode(ICONST_0));
            ready.instructions.add(new InsnNode(IRETURN));
            ready.tryCatchBlocks.clear();
            ready.maxStack = 1;
            if (render == null || !intact) {
                return false;
            }

            MethodInsnNode route = null;
            for (var instruction : render.instructions) {
                if (instruction instanceof MethodInsnNode call && call.owner.equals(node.name)
                        && call.name.contains(HANDLER) && call.desc.equals(PROJECTION)) {
                    if (route != null) {
                        return false;
                    }
                    route = call;
                }
            }
            if (route == null || !adapter(node, method(node, route.name, route.desc))) {
                return false;
            }
            var flow = new Flow(node, render);
            var slot = flow.source(route, 1);
            if (slot == null || !flow.equipment(flow.source(route, 2), slot, new HashSet<>()) || !flow.consumes(route)) {
                return false;
            }
            ready.instructions.set(ready.instructions.getFirst(), new InsnNode(ICONST_1));
            return true;
        } catch (AnalyzerException | RuntimeException incompatible) {
            return false;
        }
    }

    private static boolean adapter(ClassNode node, MethodNode handler) {
        if (handler == null || !owned(handler)) {
            return false;
        }
        var body = code(handler);
        return body.size() == 8
                && isCall(body.get(0), node.name, READY, "()Z")
                && body.get(1) instanceof JumpInsnNode fallback && fallback.getOpcode() == IFEQ
                && load(body.get(2), 1) && load(body.get(3), 2)
                && isCall(body.get(4), VIEW, "hudView", PROJECTION)
                && body.get(5) instanceof JumpInsnNode done && done.getOpcode() == GOTO
                && nextCode(fallback.label) == body.get(6) && load(body.get(6), 1)
                && nextCode(done.label) == body.get(7) && body.get(7).getOpcode() == ARETURN;
    }

    private static boolean nativeRead(MethodInsnNode call) {
        return isCall(call, PLAYER, "getItemBySlot", "(" + SLOT + ")" + STACK);
    }

    private static boolean isCall(AbstractInsnNode instruction, String owner, String name, String descriptor) {
        return instruction instanceof MethodInsnNode call && call.owner.equals(owner) && call.name.equals(name)
                && call.desc.equals(descriptor);
    }

    private static boolean load(AbstractInsnNode instruction, int slot) {
        return instruction instanceof VarInsnNode load && load.getOpcode() == ALOAD && load.var == slot;
    }

    private static AbstractInsnNode nextCode(AbstractInsnNode instruction) {
        var next = instruction.getNext();
        while (next != null && next.getOpcode() < 0) {
            next = next.getNext();
        }
        return next;
    }

    private static List<AbstractInsnNode> code(MethodNode method) {
        var code = new ArrayList<AbstractInsnNode>();
        for (var instruction : method.instructions) {
            if (instruction.getOpcode() >= 0) {
                code.add(instruction);
            }
        }
        return code;
    }

    private static MethodNode render(ClassNode node) {
        var render = method(node, "render", RENDER);
        return render == null || (render.access & (ACC_STATIC | ACC_ABSTRACT | ACC_NATIVE)) != 0 ? null : render;
    }

    private static MethodNode method(ClassNode node, String name, String descriptor) {
        return node.methods.stream().filter(method -> method.name.equals(name) && method.desc.equals(descriptor)).findFirst().orElse(null);
    }

    private static boolean owned(MethodNode method) {
        return method.visibleAnnotations != null && method.visibleAnnotations.stream().anyMatch(annotation ->
                annotation.desc.equals("Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;")
                        && annotation.values != null && annotation.values.contains(MIXIN));
    }

    private static final class Flow {
        private final ClassNode node;
        private final MethodNode render;
        private final Frame<SourceValue>[] frames;

        private Flow(ClassNode node, MethodNode render) throws AnalyzerException {
            this.node = node;
            this.render = render;
            var interpreter = new SourceInterpreter(ASM9) {
                @Override
                public SourceValue copyOperation(AbstractInsnNode instruction, SourceValue value) {
                    return instruction.getOpcode() == SWAP || instruction.getOpcode() == DUP
                           ? value : super.copyOperation(instruction, value);
                }
            };
            // MixinExtras can export before final maxs; preserve the transformer's metadata.
            int stack = render.maxStack;
            int locals = render.maxLocals;
            try {
                frames = new Analyzer<>(interpreter).analyzeAndComputeMaxs(node.name, render);
            } finally {
                render.maxStack = stack;
                render.maxLocals = locals;
            }
        }

        private boolean consumes(MethodInsnNode read) {
            boolean clocks = false;
            boolean active = false;
            boolean inactive = false;
            for (var instruction : render.instructions) {
                if (isCall(instruction, ITEM_STACK, "get", "(Ljava/util/function/Supplier;)Ljava/lang/Object;")
                        && source(instruction, 1) instanceof FieldInsnNode field && field.getOpcode() == GETSTATIC
                        && field.owner.equals(JDT + "datacomponents/JustDireDataComponents") && field.name.equals("ABILITY_COOLDOWNS")) {
                    clocks |= projects(source(instruction, 2), read);
                }
                if (instruction instanceof FieldInsnNode phase && phase.getOpcode() == GETFIELD && phase.owner.equals(PARAMS)) {
                    var parameters = source(phase, 1);
                    if (!isCall(parameters, JDT + "interfaces/ToggleableTool", "getAbilityParams",
                            "(L" + JDT + "interfaces/Ability;)L" + PARAMS + ";")) {
                        continue;
                    }
                    var item = source(parameters, 2);
                    if (isCall(item, ITEM_STACK, "getItem", "()Lnet/minecraft/world/item/Item;") && projects(source(item, 1), read)) {
                        active |= phase.name.equals("activeCooldown");
                        inactive |= phase.name.equals("cooldown");
                    }
                }
            }
            return clocks && active && inactive;
        }

        private boolean projects(AbstractInsnNode origin, MethodInsnNode read) {
            var seen = new HashSet<AbstractInsnNode>();
            while (origin != read && origin instanceof MethodInsnNode call && call.owner.equals(node.name)
                    && call.desc.equals(PROJECTION) && seen.add(origin)) {
                origin = source(call, 2);
            }
            return origin == read;
        }

        private boolean equipment(AbstractInsnNode origin, AbstractInsnNode slot, Set<AbstractInsnNode> seen) {
            if (!(origin instanceof MethodInsnNode call) || !seen.add(origin) || source(call, 1) == null) {
                return false;
            }
            if (nativeRead(call)) {
                return source(call, 1) == slot;
            }
            if (!call.owner.equals(node.name)) {
                return false;
            }
            if (call.desc.equals(PROJECTION)) {
                return source(call, 1) == slot && equipment(source(call, 2), slot, seen);
            }
            return call.desc.equals("(L" + PLAYER + ";" + SLOT + OPERATION + ")" + STACK)
                    && source(call, 2) == slot && source(call, 1) instanceof InvokeDynamicInsnNode operation
                    && operationReads(operation, new HashSet<>());
        }

        private boolean operationReads(InvokeDynamicInsnNode operation, Set<InvokeDynamicInsnNode> seen) {
            if (!seen.add(operation)) {
                return false;
            }
            // MixinExtras may capture another original Operation instead of calling the native read in this bridge.
            if (reachesRead(operation, new HashSet<>())) {
                return true;
            }
            var arguments = Type.getArgumentTypes(operation.desc);
            for (int i = 0; i < arguments.length; i++) {
                if (arguments[i].getDescriptor().equals(OPERATION)
                        && source(operation, arguments.length - i) instanceof InvokeDynamicInsnNode nested
                        && operationReads(nested, seen)) {
                    return true;
                }
            }
            return false;
        }

        private boolean reachesRead(InvokeDynamicInsnNode operation, Set<MethodNode> seen) {
            for (Object argument : operation.bsmArgs) {
                if (argument instanceof Handle handle && handle.getOwner().equals(node.name)
                        && reachesRead(method(node, handle.getName(), handle.getDesc()), seen)) {
                    return true;
                }
            }
            return false;
        }

        private boolean reachesRead(MethodNode method, Set<MethodNode> seen) {
            if (method == null || !seen.add(method)) {
                return false;
            }
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call && (nativeRead(call)
                        || call.owner.equals(node.name) && reachesRead(method(node, call.name, call.desc), seen))) {
                    return true;
                }
                if (instruction instanceof InvokeDynamicInsnNode operation && reachesRead(operation, seen)) {
                    return true;
                }
            }
            return false;
        }

        private AbstractInsnNode source(AbstractInsnNode instruction, int depth) {
            var frame = frames[render.instructions.indexOf(instruction)];
            return frame == null ? null : terminal(frame.getStack(frame.getStackSize() - depth));
        }

        private AbstractInsnNode terminal(SourceValue value) {
            for (var seen = new HashSet<AbstractInsnNode>(); value != null && value.insns.size() == 1;) {
                var instruction = value.insns.iterator().next();
                var at = frames[render.instructions.indexOf(instruction)];
                if (at == null || !seen.add(instruction)) {
                    return null;
                }
                if (instruction instanceof VarInsnNode load && load.getOpcode() == ALOAD) {
                    value = at.getLocal(load.var);
                } else if (instruction.getOpcode() == ASTORE || instruction.getOpcode() == CHECKCAST) {
                    value = at.getStack(at.getStackSize() - 1);
                } else {
                    return instruction;
                }
            }
            return null;
        }
    }
}
