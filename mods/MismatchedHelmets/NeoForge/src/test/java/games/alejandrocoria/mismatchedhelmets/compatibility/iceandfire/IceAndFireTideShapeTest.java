package games.alejandrocoria.mismatchedhelmets.compatibility.iceandfire;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import static games.alejandrocoria.mismatchedhelmets.compatibility.iceandfire.IceAndFireDamageShapeTest.nativeClass;

class IceAndFireTideShapeTest {
    private static final String ENTRY_GETTER = "mismatchedhelmets$tideEntryReady";
    private static final String BASE_GETTER = "mismatchedhelmets$tideBaseReady";
    private static final String TIDE_MIXINS = "/games/alejandrocoria/mismatchedhelmets/mixin/compatibility/iceandfire/";

    @Test
    void publishesHeadReadinessOnlyForTheProvedEntry() throws Exception {
        var nativeArmor = armorWithGetter();
        var plugin = new IceAndFireTideMixinPlugin();
        plugin.export(null, nativeArmor.name, false, nativeArmor);
        Assertions.assertEquals(Opcodes.ICONST_0, readiness(nativeArmor, ENTRY_GETTER));
        Assertions.assertEquals("installed own HEAD result hook", IceAndFireTideShape.entryFailure(nativeArmor));

        var withHead = armorWithGetter();
        installCompiledHeadHook(withHead);
        Assertions.assertEquals(Opcodes.ICONST_0, readiness(withHead, ENTRY_GETTER));
        Assertions.assertNull(IceAndFireTideShape.entryFailure(withHead));
        plugin.export(null, withHead.name, false, withHead);
        Assertions.assertEquals(Opcodes.ICONST_1, readiness(withHead, ENTRY_GETTER));
    }

    @Test
    void refusesCarrierReadsOutsideTheNativeCallAndAnUnsafeBaseTick() throws Exception {
        var plugin = new IceAndFireTideMixinPlugin();
        var withHead = armorWithGetter();
        installCompiledHeadHook(withHead);
        var entry = IceAndFireTideShape.method(withHead, "inventoryTick", IceAndFireTideShape.TICK);
        var carrierRead = new InsnList();
        carrierRead.add(new VarInsnNode(Opcodes.ALOAD, 1));
        carrierRead.add(new InsnNode(Opcodes.POP));
        entry.instructions.insert(carrierRead);

        plugin.export(null, withHead.name, false, withHead);
        Assertions.assertNotNull(IceAndFireTideShape.entryFailure(withHead));
        Assertions.assertEquals(Opcodes.ICONST_0, readiness(withHead, ENTRY_GETTER));

        var base = new ClassNode();
        base.name = IceAndFireTideShape.ITEM;
        var tick = new MethodNode(Opcodes.ACC_PUBLIC, "inventoryTick", IceAndFireTideShape.TICK, null, null);
        tick.instructions.add(new InsnNode(Opcodes.RETURN));
        base.methods.add(tick);
        base.methods.add(compiledMixinMethod("IceAndFireTideBaseMixin", BASE_GETTER));
        plugin.export(null, base.name, false, base);
        Assertions.assertEquals(Opcodes.ICONST_1, readiness(base, BASE_GETTER));

        var baseRead = new InsnList();
        baseRead.add(new VarInsnNode(Opcodes.ALOAD, 1));
        baseRead.add(new InsnNode(Opcodes.POP));
        tick.instructions.insert(baseRead);
        base.methods.removeIf(method -> method.name.equals(BASE_GETTER));
        base.methods.add(compiledMixinMethod("IceAndFireTideBaseMixin", BASE_GETTER));
        plugin.export(null, base.name, false, base);
        Assertions.assertEquals(Opcodes.ICONST_0, readiness(base, BASE_GETTER));
    }

    private static ClassNode armorWithGetter() throws Exception {
        var armor = nativeClass(IceAndFireTideShape.ARMOR);
        armor.methods.add(compiledMixinMethod("IceAndFireTideEntryMixin", ENTRY_GETTER));
        return armor;
    }

    private static int readiness(ClassNode owner, String getter) {
        return IceAndFireTideShape.code(IceAndFireTideShape.method(owner, getter, "()Z")).getFirst().getOpcode();
    }

    private static void installCompiledHeadHook(ClassNode armor) throws Exception {
        var handler = compiledMixinMethod("IceAndFireTideHeadMixin", "mismatchedhelmets$tideHeadResult");
        armor.methods.add(handler);
        var entry = IceAndFireTideShape.method(armor, "inventoryTick", IceAndFireTideShape.TICK);
        var code = IceAndFireTideShape.code(entry);
        var head = code.stream().filter(node -> node instanceof FieldInsnNode field
                && IceAndFireTideShape.SLOT.equals(field.owner) && "HEAD".equals(field.name)).findFirst().orElseThrow();
        var predicate = code.get(code.indexOf(head) + 3);
        Assertions.assertEquals(Opcodes.INSTANCEOF, predicate.getOpcode());
        var call = new InsnList();
        call.add(new VarInsnNode(Opcodes.ALOAD, 0));
        call.add(new InsnNode(Opcodes.SWAP));
        call.add(new VarInsnNode(Opcodes.ALOAD, 3));
        call.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, armor.name, handler.name, handler.desc, false));
        entry.instructions.insert(predicate, call);
    }

    private static MethodNode compiledMixinMethod(String mixin, String name) throws Exception {
        var node = new ClassNode();
        try (var bytes = IceAndFireTideShapeTest.class.getResourceAsStream(TIDE_MIXINS + mixin + ".class")) {
            Assertions.assertNotNull(bytes, mixin);
            new ClassReader(bytes).accept(node, 0);
        }
        return node.methods.stream().filter(method -> method.name.equals(name)).findFirst().orElseThrow();
    }
}
