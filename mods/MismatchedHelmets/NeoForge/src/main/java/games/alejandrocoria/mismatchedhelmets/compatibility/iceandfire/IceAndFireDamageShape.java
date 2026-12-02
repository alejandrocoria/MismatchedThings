package games.alejandrocoria.mismatchedhelmets.compatibility.iceandfire;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;

/** Bytecode-only inspection: inspecting an absent optional mod must not load its classes. */
final class IceAndFireDamageShape {
    static final String HANDLER = "com/iafenvoy/iceandfire/event/handler/ServerEvents";
    static final String SCALE = "com/iafenvoy/iceandfire/item/armor/DragonScaleArmorItem";
    static final String STEEL = "com/iafenvoy/iceandfire/item/armor/DragonSteelArmorItem";
    static final String TROLL = "com/iafenvoy/iceandfire/item/armor/TrollArmorItem";
    static final String ITEMS = "com/iafenvoy/iceandfire/registry/IafItems";
    static final String METHOD = "onEntityDamage";
    static final String LIGHTNING_METHOD = "onLivingHurt";
    static final String DESCRIPTOR =
            "(Lnet/neoforged/neoforge/event/entity/living/LivingDamageEvent$Pre;)V";

    static final String ADAPTER = "games/alejandrocoria/mismatchedhelmets/compatibility/iceandfire/IceAndFireRecognition";

    /** Called only on the final transformed class. Validate the entire group before editing anything. */
    static boolean apply(ClassNode owner, boolean lightning) {
        if (!HANDLER.equals(owner.name)) { return false; }
        var methods = owner.methods.stream().filter(m -> (lightning ? LIGHTNING_METHOD : METHOD).equals(m.name)
                && DESCRIPTOR.equals(m.desc)).toList();
        if (methods.size() != 1 || !isPublicHandler(methods.getFirst())) { return false; }
        MethodNode method = methods.getFirst();
        for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call && ADAPTER.equals(call.owner)) { return false; }
        }
        var selected = lightning ? lightningHeadChecks(method.instructions) : headChecks(method.instructions);
        if (selected.size() != (lightning ? 1 : 3)) { return false; }
        for (var predicate : selected) {
            if (lightning) {
                // Preserve both actual native operands, including the exact registered item.
                method.instructions.insertBefore(predicate, new InsnNode(Opcodes.DUP2));
                method.instructions.insert(predicate, new MethodInsnNode(Opcodes.INVOKESTATIC, ADAPTER, "lightning",
                        "(Lnet/minecraft/world/item/ItemStack;Ljava/lang/Object;Z)Z", false));
            } else {
                var getItem = predicate.getPrevious();
                while (getItem.getOpcode() < 0 || getItem.getOpcode() == Opcodes.NOP) { getItem = getItem.getPrevious(); }
                method.instructions.insertBefore(getItem, new InsnNode(Opcodes.DUP));
                InsnList hook = new InsnList();
                hook.add(new LdcInsnNode(Type.getObjectType(((TypeInsnNode) predicate).desc)));
                hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ADAPTER, "armor",
                        "(Lnet/minecraft/world/item/ItemStack;ZLjava/lang/Class;)Z", false));
                method.instructions.insert(predicate, hook);
            }
        }
        method.maxStack += 2;
        return true;
    }

    private IceAndFireDamageShape() {
    }

    static boolean isCompatible(ClassNode handler, ClassNode scale, ClassNode steel, ClassNode troll) {
        if (handler == null || !HANDLER.equals(handler.name)
                || !isPublicItemClass(scale, SCALE) || !isPublicItemClass(steel, STEEL)
                || !isPublicItemClass(troll, TROLL)) {
            return false;
        }
        MethodNode method = handler.methods.stream()
                                           .filter(candidate -> METHOD.equals(candidate.name) && DESCRIPTOR.equals(candidate.desc))
                                           .findFirst().orElse(null);
        return isPublicHandler(method)
                && headChecks(method.instructions).size() == 3;
    }

    static boolean isLightningCompatible(ClassNode handler, ClassNode items) {
        if (handler == null || !HANDLER.equals(handler.name) || items == null || !ITEMS.equals(items.name)
                || items.fields.stream().noneMatch(field -> "DRAGONSTEEL_LIGHTNING_HELMET".equals(field.name)
                && "Lnet/neoforged/neoforge/registries/DeferredItem;".equals(field.desc)
                && (field.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC))
                == (Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC))) {
            return false;
        }
        MethodNode method = handler.methods.stream()
                                           .filter(candidate -> LIGHTNING_METHOD.equals(candidate.name) && DESCRIPTOR.equals(candidate.desc))
                                           .findFirst().orElse(null);
        return isPublicHandler(method) && lightningHeadChecks(method.instructions).size() == 1;
    }

    private static boolean isPublicHandler(MethodNode method) {
        return method != null && (method.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC))
                == (Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC)
                && (method.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) == 0;
    }

    private static boolean isPublicItemClass(ClassNode node, String name) {
        return node != null && name.equals(node.name)
                && "net/minecraft/world/item/Item".equals(node.superName)
                && (node.access & Opcodes.ACC_PUBLIC) != 0
                && (node.access & Opcodes.ACC_INTERFACE) == 0;
    }

    /** Select one native HEAD Troll operation and the Scale/Steel OR; never other-slot checks. */
    public static List<AbstractInsnNode> headChecks(InsnList instructions) {
        List<AbstractInsnNode> code = new ArrayList<>();
        for (AbstractInsnNode node : instructions) {
            if (node.getOpcode() >= 0 && node.getOpcode() != Opcodes.NOP) {
                code.add(node);
            }
        }

        List<AbstractInsnNode> result = new ArrayList<>();
        int candidates = 0;
        for (int index = 4; index < code.size(); index++) {
            if (!(code.get(index) instanceof TypeInsnNode check) || check.getOpcode() != Opcodes.INSTANCEOF
                    || !(TROLL.equals(check.desc) || SCALE.equals(check.desc) || STEEL.equals(check.desc))) {
                continue;
            }
            if (code.get(index - 3) instanceof FieldInsnNode slot && slot.getOpcode() == Opcodes.GETSTATIC
                    && slot.owner.equals("net/minecraft/world/entity/EquipmentSlot") && slot.name.equals("HEAD")
                    && isCall(code.get(index - 1), "net/minecraft/world/item/ItemStack", "getItem", "()Lnet/minecraft/world/item/Item;")) {
                candidates++;
            }
            if (code.get(index - 4) instanceof VarInsnNode entity && entity.getOpcode() == Opcodes.ALOAD
                    && isEventEntity(code, index - 4, entity.var)
                    && code.get(index - 3) instanceof FieldInsnNode slot
                    && slot.getOpcode() == Opcodes.GETSTATIC
                    && "net/minecraft/world/entity/EquipmentSlot".equals(slot.owner)
                    && "HEAD".equals(slot.name) && ("L" + slot.owner + ";").equals(slot.desc)
                    && isCall(code.get(index - 2), "net/minecraft/world/entity/LivingEntity", "getItemBySlot",
                              "(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;")
                    && isCall(code.get(index - 1), "net/minecraft/world/item/ItemStack", "getItem",
                              "()Lnet/minecraft/world/item/Item;")
                    && hasArmorContribution(code, index, check.desc)) {
                result.add(check);
            }
        }
        if (candidates != 3 || result.size() != 3
                || List.of(TROLL, SCALE, STEEL).stream().anyMatch(type -> result.stream()
                                                                                .filter(node -> type.equals(((TypeInsnNode) node).desc))
                                                                                .count() != 1)) {
            return List.of();
        }

        var scale = result.stream().filter(node -> SCALE.equals(((TypeInsnNode) node).desc)).findFirst().orElseThrow();
        var steel = result.stream().filter(node -> STEEL.equals(((TypeInsnNode) node).desc)).findFirst().orElseThrow();
        AbstractInsnNode scaleTarget = nextCode(((JumpInsnNode) nextCode(scale)).label);
        int steelIndex = code.indexOf(steel);
        if (scaleTarget != nextCode(nextCode(steel))
                && (steelIndex < 4 || scaleTarget != code.get(steelIndex - 4))) {
            return List.of(); // The selected HEAD pair itself must share one contribution, not another slot's Steel test.
        }

        return List.copyOf(result);
    }

    /** Select the native exact-item predicate, not the equipment read or the three other set checks. */
    public static List<AbstractInsnNode> lightningHeadChecks(InsnList instructions) {
        List<AbstractInsnNode> code = new ArrayList<>();
        for (AbstractInsnNode node : instructions) {
            if (node.getOpcode() >= 0 && node.getOpcode() != Opcodes.NOP) {
                code.add(node);
            }
        }

        List<AbstractInsnNode> result = new ArrayList<>();
        int candidates = 0;
        for (int index = 6; index < code.size(); index++) {
            if (isCall(code.get(index), "net/minecraft/world/item/ItemStack", "is", "(Ljava/lang/Object;)Z")
                    && code.get(index - 5) instanceof FieldInsnNode slot && slot.getOpcode() == Opcodes.GETSTATIC
                    && slot.owner.equals("net/minecraft/world/entity/EquipmentSlot") && slot.name.equals("HEAD")
                    && code.get(index - 3) instanceof FieldInsnNode item && item.owner.equals(ITEMS)
                    && item.name.equals("DRAGONSTEEL_LIGHTNING_HELMET")) { candidates++; }
            if (isCall(code.get(index), "net/minecraft/world/item/ItemStack", "is", "(Ljava/lang/Object;)Z")
                    && readsLightningPiece(code, index - 6, "HEAD", "HELMET")
                    && hasZeroDamageConsumer(code, index)) {
                result.add(code.get(index));
            }
        }

        return candidates == 1 && result.size() == 1 ? List.copyOf(result) : List.of();
    }

    private static boolean isCall(AbstractInsnNode node, String owner, String name, String descriptor) {
        return node instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKEVIRTUAL
                && owner.equals(call.owner) && name.equals(call.name) && descriptor.equals(call.desc);
    }

    /** Require direct event-entity assignments, not a hardcoded local ordinal or guessed aliases. */
    private static boolean isEventEntity(List<AbstractInsnNode> code, int read, int local) {
        boolean assigned = false;
        for (int index = 0; index < read; index++) {
            if (code.get(index) instanceof VarInsnNode store && store.getOpcode() == Opcodes.ASTORE && store.var == 0) {
                return false; // Our wrapper receives the original event parameter.
            }
            if (code.get(index) instanceof VarInsnNode store && store.getOpcode() == Opcodes.ASTORE
                    && store.var == local) {
                if (index < 2 || !(code.get(index - 2) instanceof VarInsnNode event) || event.getOpcode() != Opcodes.ALOAD
                        || event.var != 0 || !isCall(code.get(index - 1),
                                                     "net/neoforged/neoforge/event/entity/living/LivingDamageEvent$Pre", "getEntity",
                                                     "()Lnet/minecraft/world/entity/LivingEntity;")) {
                    return false;
                }
                assigned = true;
            }
        }

        return assigned;
    }

    /** Validate only the boolean -> one native coefficient subtraction, not the whole damage algorithm. */
    private static boolean hasArmorContribution(List<AbstractInsnNode> code, int predicate, String type) {
        if (predicate + 1 >= code.size() || !(code.get(predicate + 1) instanceof JumpInsnNode branch)) {
            return false;
        }

        // 2.2 gates Scale and Steel independently before their shared subtraction.
        // Keep beta.3's direct OR below; do not treat arbitrary boolean locals as config.
        if (!TROLL.equals(type) && predicate + 3 < code.size()
                && code.get(predicate + 2) instanceof VarInsnNode toggle && toggle.getOpcode() == Opcodes.ILOAD) {
            return hasConfiguredBreathContribution(code, predicate, type);
        }
        int contribution = predicate + 2;
        if (SCALE.equals(type)) {
            if (branch.getOpcode() != Opcodes.IFNE) {
                return false;
            }
            contribution = code.indexOf(nextCode(branch.label));
        } else if (branch.getOpcode() != Opcodes.IFEQ) {
            return false;
        }
        if (contribution < 0 || contribution + 3 >= code.size()
                || !(code.get(contribution) instanceof VarInsnNode load) || load.getOpcode() != Opcodes.FLOAD
                || !(code.get(contribution + 1) instanceof LdcInsnNode amount) || !(amount.cst instanceof Float)
                || code.get(contribution + 2).getOpcode() != Opcodes.FSUB
                || !(code.get(contribution + 3) instanceof VarInsnNode store) || store.getOpcode() != Opcodes.FSTORE
                || store.var != load.var) {
            return false;
        }
        if (!hasDamageSink(code, contribution + 4, load.var)) { return false; }
        if (SCALE.equals(type)) {
            // Scale and Steel must still converge on the same one-piece contribution.
            return contribution >= 2 && code.get(contribution - 2) instanceof TypeInsnNode steel
                    && steel.getOpcode() == Opcodes.INSTANCEOF && STEEL.equals(steel.desc)
                    && code.get(contribution - 1) instanceof JumpInsnNode steelBranch
                    && steelBranch.getOpcode() == Opcodes.IFEQ
                    && nextCode(steelBranch.label) == nextCode(code.get(contribution + 3));
        }

        return nextCode(branch.label) == nextCode(code.get(contribution + 3));
    }

    private static boolean hasDamageSink(List<AbstractInsnNode> code, int start, int coefficient) {
        for (int i = start; i + 2 < code.size(); i++) {
            if (code.get(i) instanceof VarInsnNode write && write.getOpcode() == Opcodes.FSTORE && write.var == coefficient) {
                if (i < 3 || !(code.get(i - 3) instanceof VarInsnNode prior) || prior.getOpcode() != Opcodes.FLOAD
                        || prior.var != coefficient || !(code.get(i - 2) instanceof LdcInsnNode amount)
                        || !(amount.cst instanceof Float) || code.get(i - 1).getOpcode() != Opcodes.FSUB) { return false; }
            }
            if (!(code.get(i) instanceof VarInsnNode load) || load.getOpcode() != Opcodes.FLOAD
                    || load.var != coefficient || i == 0 || !(code.get(i - 1) instanceof VarInsnNode previous)
                    || previous.getOpcode() != Opcodes.FLOAD) { continue; }
            if (code.get(i + 1).getOpcode() != Opcodes.FMUL || !(code.get(i - 1) instanceof VarInsnNode damage) || damage.getOpcode() != Opcodes.FLOAD
                    || !(code.get(i + 2) instanceof VarInsnNode store) || store.getOpcode() != Opcodes.FSTORE
                    || store.var != damage.var || damage.var == coefficient) { return false; }
            boolean origin = false;
            for (int j = 2; j < start; j++) {
                if (code.get(j) instanceof VarInsnNode initial && initial.getOpcode() == Opcodes.FSTORE && initial.var == damage.var
                        && code.get(j - 2) instanceof VarInsnNode event && event.getOpcode() == Opcodes.ALOAD && event.var == 0
                        && isCall(code.get(j - 1), "net/neoforged/neoforge/event/entity/living/LivingDamageEvent$Pre",
                                  "getNewDamage", "()F")) { origin = true; }
            }
            if (!origin) { return false; }
            for (int j = i + 3; j + 2 < code.size(); j++) {
                if (code.get(j) instanceof VarInsnNode event && event.getOpcode() == Opcodes.ALOAD && event.var == 0
                        && code.get(j + 1) instanceof VarInsnNode value && value.getOpcode() == Opcodes.FLOAD && value.var == damage.var
                        && isCall(code.get(j + 2), "net/neoforged/neoforge/event/entity/living/LivingDamageEvent$Pre",
                                  "setNewDamage", "(F)V")) { return true; }
            }
            return false;
        }
        return false;
    }

    private static boolean hasConfiguredBreathContribution(List<AbstractInsnNode> code, int predicate, String type) {
        boolean scale = SCALE.equals(type);
        // Scale can fall through Steel's slot lookup and toggle before the shared subtraction.
        int contribution = predicate + (scale ? 12 : 4);
        if (contribution + 3 >= code.size()
                || !(code.get(predicate + 1) instanceof JumpInsnNode branch) || branch.getOpcode() != Opcodes.IFEQ
                || !(code.get(predicate + 2) instanceof VarInsnNode toggle) || toggle.getOpcode() != Opcodes.ILOAD
                || !isNativeToggle(code, predicate + 2, toggle.var, scale ? "dragonScaleBreathReduction" : "dragonSteelBreathReduction")
                || !(code.get(predicate + 3) instanceof JumpInsnNode configBranch)
                || configBranch.getOpcode() != (scale ? Opcodes.IFNE : Opcodes.IFEQ)
                || !(code.get(contribution) instanceof VarInsnNode load) || load.getOpcode() != Opcodes.FLOAD
                || !(code.get(contribution + 1) instanceof LdcInsnNode amount) || !(amount.cst instanceof Float)
                || code.get(contribution + 2).getOpcode() != Opcodes.FSUB
                || !(code.get(contribution + 3) instanceof VarInsnNode store) || store.getOpcode() != Opcodes.FSTORE
                || store.var != load.var) {
            return false;
        }
        if (!hasDamageSink(code, contribution + 4, load.var)) {
            return false;
        }
        AbstractInsnNode end = nextCode(code.get(contribution + 3));
        if (!scale) {
            return nextCode(branch.label) == end && nextCode(configBranch.label) == end;
        }
        return nextCode(branch.label) == code.get(predicate + 4)
                && nextCode(configBranch.label) == code.get(contribution)
                && code.get(contribution - 4) instanceof TypeInsnNode steel
                && steel.getOpcode() == Opcodes.INSTANCEOF && STEEL.equals(steel.desc)
                && hasConfiguredBreathContribution(code, contribution - 4, STEEL);
    }

    /** Prove the last assignment comes from the named native option, not a guessed local ordinal. */
    private static boolean isNativeToggle(List<AbstractInsnNode> code, int read, int local, String option) {
        for (int index = read - 1; index >= 0; index--) {
            if (!(code.get(index) instanceof VarInsnNode store) || store.getOpcode() != Opcodes.ISTORE || store.var != local) {
                continue;
            }
            String config = "com/iafenvoy/iceandfire/config/IafCommonConfig";
            return index >= 6
                    && code.get(index - 6) instanceof FieldInsnNode instance && instance.getOpcode() == Opcodes.GETSTATIC
                    && instance.owner.equals(config) && instance.name.equals("INSTANCE") && instance.desc.equals("L" + config + ";")
                    && code.get(index - 5) instanceof FieldInsnNode armors && armors.getOpcode() == Opcodes.GETFIELD
                    && armors.owner.equals(config) && armors.name.equals("armors") && armors.desc.equals("L" + config + "$ArmorsConfig;")
                    && code.get(index - 4) instanceof FieldInsnNode field && field.getOpcode() == Opcodes.GETFIELD
                    && field.owner.equals(config + "$ArmorsConfig") && field.name.equals(option)
                    && field.desc.equals("Lcom/iafenvoy/jupiter/config/entry/BooleanEntry;")
                    && isCall(code.get(index - 3), "com/iafenvoy/jupiter/config/entry/BooleanEntry", "getValue", "()Ljava/lang/Object;")
                    && code.get(index - 2) instanceof TypeInsnNode cast && cast.getOpcode() == Opcodes.CHECKCAST && cast.desc.equals("java/lang/Boolean")
                    && isCall(code.get(index - 1), "java/lang/Boolean", "booleanValue", "()Z");
        }
        return false;
    }

    private static boolean hasZeroDamageConsumer(List<AbstractInsnNode> code, int predicate) {
        if (predicate + 1 >= code.size() || !(code.get(predicate + 1) instanceof JumpInsnNode branch)
                || branch.getOpcode() != Opcodes.IFEQ) { return false; }
        int end = code.indexOf(nextCode(branch.label));
        if (!hasOrdinaryLightningGate(code, predicate, branch)) { return false; }
        // Other-slot predicates may be wrapped/spilled by MixinExtras. Check the local
        // conjunction and zero-damage sink, without identifying their concrete handlers.
        if (end < predicate + 6 || !(code.get(end - 3) instanceof VarInsnNode event)
                || event.getOpcode() != Opcodes.ALOAD || event.var != 0
                || code.get(end - 2).getOpcode() != Opcodes.FCONST_0
                || !isCall(code.get(end - 1), "net/neoforged/neoforge/event/entity/living/LivingDamageEvent$Pre",
                           "setNewDamage", "(F)V")) { return false; }
        String[] slots = {"CHEST", "LEGS", "FEET"};
        String[] pieces = {"CHESTPLATE", "LEGGINGS", "BOOTS"};
        int setTests = 0;
        int start = predicate + 2;
        for (int i = predicate + 2; i < end - 3; i++) {
            var node = code.get(i);
            if (node instanceof JumpInsnNode test) {
                if (setTests >= slots.length || test.getOpcode() != Opcodes.IFEQ || nextCode(test.label) != code.get(end)
                        || !hasLaterLightningPiece(code, start, i, slots[setTests], pieces[setTests])) {
                    return false;
                }
                setTests++;
                start = i + 1;
            }
            if (node instanceof VarInsnNode write && write.var == 0 && write.getOpcode() == Opcodes.ASTORE
                    || node.getOpcode() >= Opcodes.IRETURN && node.getOpcode() <= Opcodes.RETURN
                    || node.getOpcode() == Opcodes.ATHROW) { return false; }
        }
        return setTests == slots.length;
    }

    private static boolean hasLaterLightningPiece(List<AbstractInsnNode> code, int start, int branch, String slot, String piece) {
        for (int i = start; i + 6 < branch; i++) {
            if (!readsLightningPiece(code, i, slot, piece)) {
                continue;
            }

            // A sibling can extend the native result or replace the comparison with WrapOperation.
            for (int check = i + 6; check < branch; check++) {
                var node = code.get(check);
                if (isCall(node, "net/minecraft/world/item/ItemStack", "is", "(Ljava/lang/Object;)Z")
                        || node instanceof MethodInsnNode wrapper && wrapper.getOpcode() == Opcodes.INVOKESTATIC
                        && HANDLER.equals(wrapper.owner)
                        && wrapper.desc.equals("(Lnet/minecraft/world/item/ItemStack;Ljava/lang/Object;"
                                + "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;)Z")) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean readsLightningPiece(List<AbstractInsnNode> code, int start, String slot, String piece) {
        return code.get(start) instanceof VarInsnNode entity && entity.getOpcode() == Opcodes.ALOAD && isEventEntity(code, start, entity.var)
                && code.get(start + 1) instanceof FieldInsnNode equipment && equipment.getOpcode() == Opcodes.GETSTATIC
                && equipment.owner.equals("net/minecraft/world/entity/EquipmentSlot") && equipment.name.equals(slot)
                && equipment.desc.equals("Lnet/minecraft/world/entity/EquipmentSlot;")
                && isCall(code.get(start + 2), "net/minecraft/world/entity/LivingEntity", "getItemBySlot",
                          "(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;")
                && code.get(start + 3) instanceof FieldInsnNode item && item.getOpcode() == Opcodes.GETSTATIC
                && item.owner.equals(ITEMS) && item.name.equals("DRAGONSTEEL_LIGHTNING_" + piece)
                && item.desc.equals("Lnet/neoforged/neoforge/registries/DeferredItem;")
                && isCall(code.get(start + 4), "net/neoforged/neoforge/registries/DeferredItem", "get", "()Ljava/lang/Object;")
                && code.get(start + 5) instanceof TypeInsnNode cast && cast.getOpcode() == Opcodes.CHECKCAST
                && cast.desc.equals("net/minecraft/world/item/Item");
    }

    private static boolean hasOrdinaryLightningGate(List<AbstractInsnNode> code, int predicate, JumpInsnNode exit) {
        int matches = 0;
        for (int i = 2; i + 1 < predicate; i++) {
            if (!isCall(code.get(i), "net/minecraft/world/damagesource/DamageSource", "is",
                        "(Lnet/minecraft/resources/ResourceKey;)Z")
                    || !(code.get(i - 1) instanceof FieldInsnNode type) || type.getOpcode() != Opcodes.GETSTATIC
                    || !type.owner.equals("net/minecraft/world/damagesource/DamageTypes")
                    || !type.name.equals("LIGHTNING_BOLT") || !type.desc.equals("Lnet/minecraft/resources/ResourceKey;")
                    || !(code.get(i - 2) instanceof VarInsnNode source) || source.getOpcode() != Opcodes.ALOAD
                    || !(code.get(i + 1) instanceof JumpInsnNode gate) || gate.getOpcode() != Opcodes.IFEQ
                    || nextCode(gate.label) != nextCode(exit.label)) { continue; }
            boolean assigned = false;
            for (int j = 0; j < i - 2; j++) {
                if (code.get(j) instanceof VarInsnNode store && store.getOpcode() == Opcodes.ASTORE && store.var == source.var) {
                    if (j < 2 || !(code.get(j - 2) instanceof VarInsnNode event) || event.getOpcode() != Opcodes.ALOAD
                            || event.var != 0 || !isCall(code.get(j - 1),
                            "net/neoforged/neoforge/event/entity/living/LivingDamageEvent$Pre", "getSource",
                            "()Lnet/minecraft/world/damagesource/DamageSource;")) { return false; }
                    assigned = true;
                }
            }
            if (assigned) { matches++; }
        }
        return matches == 1;
    }

    private static AbstractInsnNode nextCode(AbstractInsnNode node) {
        var next = node.getNext();
        while (next != null && (next.getOpcode() < 0 || next.getOpcode() == Opcodes.NOP)) {
            next = next.getNext();
        }
        return next;
    }
}
