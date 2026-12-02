package games.alejandrocoria.mismatchedhelmets.compatibility.iceandfire;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.jar.JarFile;

class IceAndFireDamageShapeTest {
    @Test
    void extendsOnlyTheFourSelectedHeadPredicates() throws Exception {
        var handler = nativeClass(IceAndFireDamageShape.HANDLER);
        Assertions.assertTrue(IceAndFireDamageShape.isCompatible(handler, nativeClass(IceAndFireDamageShape.SCALE),
                nativeClass(IceAndFireDamageShape.STEEL), nativeClass(IceAndFireDamageShape.TROLL)));
        Assertions.assertTrue(IceAndFireDamageShape.isLightningCompatible(handler, nativeClass(IceAndFireDamageShape.ITEMS)));
        for (boolean lightning : List.of(false, true)) {
            Assertions.assertTrue(IceAndFireDamageShape.apply(handler, lightning));
            var method = method(handler, lightning ? IceAndFireDamageShape.LIGHTNING_METHOD : IceAndFireDamageShape.METHOD);
            long hooks = Arrays.stream(method.instructions.toArray())
                    .filter(node -> node instanceof MethodInsnNode call && call.owner.equals(IceAndFireDamageShape.ADAPTER))
                    .count();
            Assertions.assertEquals(lightning ? 1 : 3, hooks);
            Assertions.assertFalse(IceAndFireDamageShape.apply(handler, lightning));
        }
    }

    @Test
    void acceptsAResultExtensionAndAWrappedSiblingComparison() throws Exception {
        var handler = nativeClass(IceAndFireDamageShape.HANDLER);
        var method = method(handler, IceAndFireDamageShape.LIGHTNING_METHOD);
        var legs = comparison(method, "DRAGONSTEEL_LIGHTNING_LEGGINGS");
        method.instructions.insertBefore(legs, new InsnNode(Opcodes.DUP2));
        method.instructions.insert(legs, new MethodInsnNode(Opcodes.INVOKESTATIC, "fixture/Sibling", "ownsResult",
                "(Lnet/minecraft/world/item/ItemStack;Ljava/lang/Object;Z)Z", false));

        var feet = comparison(method, "DRAGONSTEEL_LIGHTNING_BOOTS");
        method.instructions.insertBefore(feet, new InsnNode(Opcodes.ACONST_NULL));
        method.instructions.set(feet, new MethodInsnNode(Opcodes.INVOKESTATIC, handler.name, "wrapSiblingComparison",
                "(Lnet/minecraft/world/item/ItemStack;Ljava/lang/Object;Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;)Z",
                false));
        Assertions.assertTrue(IceAndFireDamageShape.apply(handler, true));
    }

    @Test
    void refusesAChangedLaterSetBranchOrSlot() throws Exception {
        var wrongBranch = nativeClass(IceAndFireDamageShape.HANDLER);
        var compare = comparison(method(wrongBranch, IceAndFireDamageShape.LIGHTNING_METHOD), "DRAGONSTEEL_LIGHTNING_LEGGINGS");
        nextBranch(compare).setOpcode(Opcodes.IFNE);
        Assertions.assertFalse(IceAndFireDamageShape.apply(wrongBranch, true));
        Assertions.assertTrue(IceAndFireDamageShape.apply(wrongBranch, false));

        var wrongSlot = nativeClass(IceAndFireDamageShape.HANDLER);
        var lightning = method(wrongSlot, IceAndFireDamageShape.LIGHTNING_METHOD);
        var chestSlot = Arrays.stream(lightning.instructions.toArray())
                .filter(node -> node instanceof FieldInsnNode field && field.owner.equals("net/minecraft/world/entity/EquipmentSlot")
                        && field.name.equals("CHEST"))
                .map(FieldInsnNode.class::cast).findFirst().orElseThrow();
        chestSlot.name = "FEET";
        Assertions.assertFalse(IceAndFireDamageShape.apply(wrongSlot, true));
    }

    private static MethodInsnNode comparison(MethodNode method, String item) {
        boolean found = false;
        for (var instruction : method.instructions) {
            if (instruction instanceof FieldInsnNode field && field.owner.equals(IceAndFireDamageShape.ITEMS) && field.name.equals(item)) {
                found = true;
            }
            if (found && instruction instanceof MethodInsnNode call && call.owner.equals("net/minecraft/world/item/ItemStack")
                    && call.name.equals("is")) {
                return call;
            }
        }
        throw new AssertionError("Missing native item comparison for " + item);
    }

    private static JumpInsnNode nextBranch(MethodInsnNode compare) {
        var instruction = compare.getNext();
        while (instruction != null && instruction.getOpcode() < 0) {
            instruction = instruction.getNext();
        }
        return (JumpInsnNode) instruction;
    }

    private static MethodNode method(ClassNode owner, String name) {
        return owner.methods.stream()
                .filter(method -> method.name.equals(name) && method.desc.equals(IceAndFireDamageShape.DESCRIPTOR))
                .findFirst().orElseThrow();
    }

    private static ClassNode nativeClass(String name) throws Exception {
        var path = Path.of(System.getProperty("mismatchedhelmets.test.iceAndFireGuardJar"));
        try (var jar = new JarFile(path.toFile());
             var bytes = jar.getInputStream(jar.getJarEntry(name + ".class"))) {
            var node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            return node;
        }
    }
}
