package games.alejandrocoria.mismatchedhelmets.compatibility.justdirethings;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.ext.Extensions;
import org.spongepowered.asm.mixin.transformer.ext.IExtension;
import org.spongepowered.asm.mixin.transformer.ext.ITargetClassContext;
import org.spongepowered.asm.service.MixinService;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Each effect keeps its own narrow native seam and transformed readiness. */
public final class JustDireHelmetPassivesMixinPlugin implements IMixinConfigPlugin, IExtension {
    private static final String TARGETS = "com/direwolf20/justdirethings/common/events/LivingEntityEvents";
    private static final String ABILITIES = "com/direwolf20/justdirethings/common/items/interfaces/AbilityMethods";
    private static final String LIGHTMAP = "net/minecraft/client/renderer/LightmapRenderStateExtractor";
    private static final String INTERFACES = "com/direwolf20/justdirethings/common/items/interfaces/";
    private static final String PLAYER = "net/minecraft/world/entity/player/Player";
    private static final String MOB = "net/minecraft/world/entity/Mob";
    private static final String SLOT = "net/minecraft/world/entity/EquipmentSlot";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String ABILITY = "L" + INTERFACES + "Ability;";
    private static final String LIGHTMAP_STATE = "net/minecraft/client/renderer/state/LightmapRenderState";
    private final Set<String> admitted = ConcurrentHashMap.newKeySet();
    private final Set<ActionSeam> admittedActions = ConcurrentHashMap.newKeySet();
    private boolean observing;

    @Override
    public void onLoad(String mixinPackage) {
        var transformer = MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
        if (transformer instanceof IMixinTransformer mixin && mixin.getExtensions() instanceof Extensions extensions) {
            extensions.add(this);
            observing = true;
        }
    }

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        var action = helmetAction(mixin);
        if (!observing) {
            missing(action == null ? target : action.label);
            return false;
        }
        try {
            var node = MixinService.getService().getBytecodeProvider().getClassNode(target);
            if (action != null) {
                boolean proven = node.name.equals(ABILITIES) && actionEntry(node, action, false);
                if (proven) {
                    admittedActions.add(action);
                } else {
                    missing(action.label);
                }
                return proven;
            }
            var method = consumer(node);
            boolean proven = method != null && switch (node.name) {
                case TARGETS -> mindFogEntry(method);
                case ABILITIES -> waterEntry(method);
                case LIGHTMAP -> lightmapEntry(node, method);
                default -> false;
            };
            if (proven) {
                admitted.add(node.name);
            } else {
                missing(target);
            }
            return proven;
        } catch (Exception | LinkageError failure) {
            missing(action == null ? target : action.label);
            return false;
        }
    }

    private static ActionSeam helmetAction(String mixin) {
        if (mixin.endsWith(".JustDireDebuffRemoverMixin")) {
            return ActionSeam.DEBUFF_REMOVER;
        }
        return mixin.endsWith(".JustDireNoAiMixin") ? ActionSeam.NO_AI : null;
    }

    private static MethodNode consumer(ClassNode node) {
        var method = switch (node.name) {
            case TARGETS -> method(node, "changeTargets", "(Lnet/neoforged/neoforge/event/entity/living/LivingChangeTargetEvent;)V");
            case ABILITIES -> method(node, "waterBreathing", "(Lnet/minecraft/world/level/Level;L" + PLAYER + ";" + STACK + ")Z");
            case LIGHTMAP -> method(node, "extract", "(L" + LIGHTMAP_STATE + ";F)V");
            default -> null;
        };
        int expected = node.name.equals(LIGHTMAP) ? 0 : Opcodes.ACC_STATIC;
        return method != null && (method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) == expected ? method : null;
    }

    private static MethodNode method(ClassNode node, String name, String descriptor) {
        return node.methods.stream().filter(method -> method.name.equals(name) && method.desc.equals(descriptor)).findFirst().orElse(null);
    }

    private static boolean mindFogEntry(MethodNode method) {
        int reads = 0;
        boolean head = false;
        boolean ability = false;
        for (var instruction : method.instructions) {
            if (instruction instanceof FieldInsnNode field && instruction.getOpcode() == Opcodes.GETSTATIC
                    && field.owner.equals(INTERFACES + "Ability") && field.name.equals("MINDFOG")) {
                ability = true;
            }
            if (instruction instanceof MethodInsnNode call && call.owner.equals(PLAYER) && call.name.equals("getItemBySlot")
                    && call.desc.equals("(L" + SLOT + ";)" + STACK)) {
                reads++;
                var previous = instruction.getPrevious();
                while (previous != null && previous.getOpcode() < 0) {
                    previous = previous.getPrevious();
                }
                head = previous instanceof FieldInsnNode field && field.owner.equals(SLOT) && field.name.equals("HEAD");
            }
        }
        return reads == 1 && head && ability;
    }

    private static boolean waterEntry(MethodNode method) {
        int payments = 0;
        boolean air = false;
        boolean sound = false;
        for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call) {
                if (call.owner.equals(INTERFACES + "Helpers") && call.name.equals("damageTool")
                        && call.desc.equals("(" + STACK + "Lnet/minecraft/world/entity/LivingEntity;L" + INTERFACES + "Ability;)V")) {
                    payments++;
                }
                air |= call.owner.equals(PLAYER) && call.name.equals("setAirSupply") && call.desc.equals("(I)V");
                sound |= call.owner.equals(INTERFACES + "Helpers") && call.name.equals("playSoundToAll");
            }
        }
        return payments == 1 && air && sound;
    }

    private static boolean actionEntry(ClassNode node, ActionSeam action, boolean transformed) {
        boolean noAi = action == ActionSeam.NO_AI;
        String hook = noAi ? "mismatchedhelmets$noAi" : "mismatchedhelmets$debuff";
        String tool = INTERFACES + "ToggleableTool";
        var nativeAction = method(node, action.nativeMethod, "(Lnet/minecraft/world/level/Level;L" + PLAYER + ";" + STACK + ")Z");
        if (nativeAction == null || (nativeAction.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE))
                != Opcodes.ACC_STATIC) {
            return false;
        }

        var gates = new ArrayList<JumpInsnNode>();
        var waits = new ArrayList<AbstractInsnNode>();
        var effects = new ArrayList<AbstractInsnNode>();
        var debits = new ArrayList<AbstractInsnNode>();
        JumpInsnNode paidGate = null;
        for (var instruction : nativeAction.instructions) {
            if (call(instruction, tool, "canUseAbilityAndDurability", "(" + STACK + ABILITY + ")Z")) {
                var input = previousCode(instruction);
                if (!(input instanceof FieldInsnNode field) || !ability(field, action.nativeField)
                        || !(previousCode(input) instanceof VarInsnNode stack) || stack.getOpcode() != Opcodes.ALOAD || stack.var != 2
                        || !(nextCode(instruction) instanceof JumpInsnNode skip) || skip.getOpcode() != Opcodes.IFEQ) {
                    return false;
                }
                gates.add(skip);
            }
            if (noAi && transformed && reachesHook(node, instruction, hook + "Candidate")) {
                if (paidGate != null || !(nextCode(instruction) instanceof JumpInsnNode skip) || skip.getOpcode() != Opcodes.IFEQ) {
                    return false;
                }
                paidGate = skip;
                gates.add(skip);
            }
            if (actionCall(node, instruction, transformed, hook + "Wait", tool, "addCooldown", "(" + STACK + ABILITY + "IZ)V")) {
                waits.add(instruction);
            }
            boolean applies = noAi ? call(instruction, MOB, "setNoAi", "(Z)V")
                    : actionCall(node, instruction, transformed, hook + "Remove", PLAYER, "removeEffect", "(Lnet/minecraft/core/Holder;)Z");
            if (applies) {
                effects.add(instruction);
            }
            if (actionCall(node, instruction, transformed, hook + "Debit", INTERFACES + "Helpers", "damageTool",
                    "(" + STACK + "Lnet/minecraft/world/entity/LivingEntity;" + ABILITY + ")V")) {
                debits.add(instruction);
            }
        }
        if (gates.size() != 2 || waits.size() != 1 || effects.size() != 1 || debits.size() != 1
                || noAi && transformed && paidGate != gates.getLast()) {
            return false;
        }

        // Admission precedes the clock. The loop's failed check must bypass both the effect and payment.
        var instructions = nativeAction.instructions;
        int wait = instructions.indexOf(waits.getFirst());
        int effect = instructions.indexOf(effects.getFirst());
        int debit = instructions.indexOf(debits.getFirst());
        var effectOperand = noAi ? previousCode(effects.getFirst()) : nextCode(effects.getFirst());
        return instructions.indexOf(gates.getFirst()) < wait && wait < instructions.indexOf(gates.getLast())
                && instructions.indexOf(gates.getLast()) < effect && effect < debit
                && debit < instructions.indexOf(gates.getLast().label) && debit < instructions.indexOf(gates.getFirst().label)
                && effectOperand != null && effectOperand.getOpcode() == (noAi ? Opcodes.ICONST_1 : Opcodes.POP);
    }

    private static boolean actionCall(ClassNode node, AbstractInsnNode instruction, boolean transformed, String hook,
                                      String owner, String name, String descriptor) {
        return transformed ? reachesHook(node, instruction, hook) : call(instruction, owner, name, descriptor);
    }

    private static boolean reachesHook(ClassNode node, AbstractInsnNode instruction, String hook) {
        return instruction instanceof MethodInsnNode invocation && invocation.owner.equals(node.name)
                && reaches(node, method(node, invocation.name, invocation.desc), hook, new HashSet<>());
    }

    private static AbstractInsnNode previousCode(AbstractInsnNode instruction) {
        var previous = instruction.getPrevious();
        while (previous != null && previous.getOpcode() < 0) {
            previous = previous.getPrevious();
        }
        return previous;
    }

    private static boolean stupefyEntry(MethodNode method) {
        var fields = new ArrayList<FieldInsnNode>();
        for (var instruction : method.instructions) {
            if (instruction instanceof FieldInsnNode field && ability(field, "STUPEFY")) {
                fields.add(field);
            }
        }
        if (fields.size() != 2) {
            return false;
        }

        // Both resource and active-clock checks must branch to the same Mind Fog continuation.
        var code = new ArrayList<AbstractInsnNode>();
        for (AbstractInsnNode cursor = fields.getFirst(); cursor != null && code.size() < 18; cursor = cursor.getNext()) {
            if (cursor.getOpcode() >= 0) {
                code.add(cursor);
            }
        }
        String tool = INTERFACES + "ToggleableTool";
        return code.size() == 18
                && call(code.get(1), tool, "canUseAbilityAndDurability", "(" + STACK + "L" + INTERFACES + "Ability;)Z")
                && code.get(2) instanceof JumpInsnNode unpaid && unpaid.getOpcode() == Opcodes.IFEQ
                && code.get(3) instanceof VarInsnNode stack && stack.getOpcode() == Opcodes.ALOAD
                && code.get(4) == fields.getLast() && code.get(5).getOpcode() == Opcodes.ICONST_1
                && call(code.get(6), tool, "getCooldown", "(" + STACK + "L" + INTERFACES + "Ability;Z)I")
                && code.get(7).getOpcode() == Opcodes.ICONST_M1
                && jumpTo(code.get(8), Opcodes.IF_ICMPEQ, unpaid)
                && code.get(9) instanceof VarInsnNode sameStack && sameStack.getOpcode() == Opcodes.ALOAD && sameStack.var == stack.var
                && call(code.get(10), ABILITIES, "getStupefyTargets", "(" + STACK + ")Ljava/util/List;")
                && call(code.get(12), "net/minecraft/world/entity/LivingEntity", "getStringUUID", "()Ljava/lang/String;")
                && call(code.get(13), "java/util/List", "contains", "(Ljava/lang/Object;)Z")
                && jumpTo(code.get(14), Opcodes.IFEQ, unpaid)
                && code.get(15) instanceof VarInsnNode event && event.getOpcode() == Opcodes.ALOAD && event.var == 0
                && code.get(16).getOpcode() == Opcodes.ICONST_1
                && call(code.get(17), "net/neoforged/neoforge/event/entity/living/LivingChangeTargetEvent", "setCanceled", "(Z)V")
                && nextCode(unpaid.label) instanceof VarInsnNode
                && nextCode(nextCode(nextCode(unpaid.label))) instanceof FieldInsnNode mindFog && ability(mindFog, "MINDFOG");
    }

    private static boolean ability(FieldInsnNode field, String name) {
        return field.getOpcode() == Opcodes.GETSTATIC && field.owner.equals(INTERFACES + "Ability")
                && field.name.equals(name) && field.desc.equals("L" + INTERFACES + "Ability;");
    }

    private static boolean call(AbstractInsnNode instruction, String owner, String name, String descriptor) {
        return instruction instanceof MethodInsnNode call && call.owner.equals(owner) && call.name.equals(name)
                && call.desc.equals(descriptor);
    }

    private static boolean jumpTo(AbstractInsnNode instruction, int opcode, JumpInsnNode branch) {
        return instruction instanceof JumpInsnNode jump && jump.getOpcode() == opcode && jump.label == branch.label;
    }

    private static AbstractInsnNode nextCode(AbstractInsnNode instruction) {
        var next = instruction == null ? null : instruction.getNext();
        while (next != null && next.getOpcode() < 0) {
            next = next.getNext();
        }
        return next;
    }

    private static boolean lightmapEntry(ClassNode node, MethodNode method) {
        if (node.fields.stream().noneMatch(field -> field.name.equals("minecraft") && field.desc.equals("Lnet/minecraft/client/Minecraft;")
                && (field.access & (Opcodes.ACC_FINAL | Opcodes.ACC_STATIC)) == Opcodes.ACC_FINAL)) {
            return false;
        }

        boolean intensity = false;
        boolean nightVision = false;
        for (var instruction : method.instructions) {
            if (instruction instanceof FieldInsnNode field) {
                intensity |= field.owner.equals(LIGHTMAP_STATE) && field.name.equals("nightVisionEffectIntensity")
                        && field.desc.equals("F") && field.getOpcode() == Opcodes.PUTFIELD;
                nightVision |= field.owner.equals("net/minecraft/world/effect/MobEffects") && field.name.equals("NIGHT_VISION")
                        && field.getOpcode() == Opcodes.GETSTATIC;
            }
        }
        return intensity && nightVision;
    }

    @Override
    public void export(MixinEnvironment environment, String name, boolean force, ClassNode node) {
        if (node.name.equals(ABILITIES)) {
            for (var action : admittedActions) {
                boolean ready = actionEntry(node, action, true);
                switch (action) {
                    case DEBUFF_REMOVER -> JustDireHelmetAction.DEBUFF_REMOVER.actionReady(ready);
                    case NO_AI -> JustDireHelmetAction.NO_AI.actionReady(ready);
                }
                if (!ready) {
                    missing(action.label);
                }
            }
        }
        if (!admitted.contains(node.name)) {
            return;
        }
        var consumer = consumer(node);
        String hook = switch (node.name) {
            case TARGETS -> "mismatchedhelmets$mindFogHead";
            case ABILITIES -> "mismatchedhelmets$waterBreathingPayment";
            case LIGHTMAP -> "mismatchedhelmets$nightVisionLightmap";
            default -> throw new IllegalStateException("Unknown Just Dire Things helmet target " + node.name);
        };
        boolean ready = reaches(node, consumer, hook, new HashSet<>());
        switch (node.name) {
            case TARGETS -> {
                JustDireHelmetPassives.targetReady(ready);
                boolean stupefy = ready && stupefyEntry(consumer);
                JustDireStupefy.targetReady(stupefy);
                if (ready && !stupefy) {
                    missing(node.name + " Stupefy branch");
                }
            }
            case ABILITIES -> JustDireHelmetPassives.waterReady(ready);
            case LIGHTMAP -> JustDireHelmetPassives.lightmapReady(ready);
            default -> {
            }
        }
        if (!ready) {
            missing(node.name);
        }
    }

    private static boolean reaches(ClassNode node, MethodNode method, String handler, Set<String> visited) {
        if (method == null || !visited.add(method.name + method.desc)) {
            return false;
        }
        if (method.name.contains(handler)) {
            return true;
        }
        for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call && call.owner.equals(node.name)
                    && reaches(node, method(node, call.name, call.desc), handler, visited)) {
                return true;
            }
            if (instruction instanceof InvokeDynamicInsnNode dynamic
                    && dynamic.desc.endsWith(")Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;")) {
                for (var argument : dynamic.bsmArgs) {
                    if (argument instanceof Handle handle && handle.getOwner().equals(node.name)
                            && reaches(node, method(node, handle.getName(), handle.getDesc()), handler, visited)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static void missing(String target) {
        HelmetsContent.LOG.warn("Just Dire Things mixed helmet effect skipped for {} due to an incompatible native seam", target);
    }

    // Keep mixin admission free of gameplay classes while other mixins are still being registered.
    private enum ActionSeam {
        DEBUFF_REMOVER("debuffRemover", "DEBUFFREMOVER", "Debuff Remover"),
        NO_AI("noAI", "NOAI", "No AI");

        private final String nativeMethod;
        private final String nativeField;
        private final String label;

        ActionSeam(String nativeMethod, String nativeField, String label) {
            this.nativeMethod = nativeMethod;
            this.nativeField = nativeField;
            this.label = label;
        }
    }

    @Override public boolean checkActive(MixinEnvironment environment) { return observing; }
    @Override public void preApply(ITargetClassContext context) {}
    @Override public void postApply(ITargetClassContext context) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
