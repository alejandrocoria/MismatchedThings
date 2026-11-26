package games.alejandrocoria.mismatchedhelmets.test;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetItem;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.data.HelmetHalf;
import games.alejandrocoria.mismatchedhelmets.data.MixedHelmetData;
import io.netty.buffer.Unpooled;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

final class StructureChecks {
    private static boolean ran;

    private StructureChecks() {
    }

    static void tick(MinecraftServer server, double expectedEffectiveLuck) {
        tick(server, expectedEffectiveLuck, ignored -> { });
    }

    static void tick(MinecraftServer server, double expectedEffectiveLuck, Consumer<MinecraftServer> verifyCompatibility) {
        if (!server.isDedicatedServer() || ran) {
            return;
        }
        if (!GrindstoneChecks.prepare(server)) {
            return;
        }
        ran = true;
        try {
            var item = BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID);
            require(item instanceof MixedHelmetItem, "Missing mixed helmet registration");
            require(item.getClass().getProtectionDomain().getCodeSource().getLocation().toString().contains(".jar"),
                    "The mixed helmet was loaded outside its JAR");

            var first = new ItemStack(Items.IRON_HELMET);
            first.set(DataComponents.CUSTOM_NAME, Component.literal("Left source"));
            first.setDamageValue(7);
            first.remove(DataComponents.REPAIRABLE);
            var half = new HelmetHalf(first);
            var exposed = half.source();
            first.setDamageValue(24);
            exposed.remove(DataComponents.CUSTOM_NAME);
            require(half.source().getDamageValue() == 7 && half.source().has(DataComponents.CUSTOM_NAME),
                    "Source snapshot changed through the input or accessor");

            var data = new MixedHelmetData(half, new HelmetHalf(new ItemStack(Items.GOLDEN_HELMET)));
            admissionAndTagChanges(server, data);
            rejectNestedData(server, data);
            roundTrip(server, data);
            equipment(server, data);
            CompositionChecks.verify(server, expectedEffectiveLuck);
            WorkbenchChecks.verify(server);
            VanillaHelmetChecks.verify(server);
            AnvilRepairChecks.verify(server);
            CraftingRepairChecks.verify(server);
            GrindstoneChecks.verify(server);
            SmithingChecks.verify(server);
            if (Boolean.getBoolean("helmets.test.advancednetherite")) {
                AdvancedNetheriteChecks.verify(server);
            }
            if (Boolean.getBoolean("helmets.test.betterend")) {
                BetterEndChecks.verify(server);
            }
            verifyCompatibility.accept(server);
            Files.writeString(Path.of("structure.ok"),
                    "Helmets source, equipment, composition, workbench, vanilla behavior, repair, grindstone and smithing checks passed\n");
        } catch (IOException | ReflectiveOperationException failure) {
            throw new IllegalStateException("Helmets checks failed", failure);
        } finally {
            GrindstoneChecks.release(server);
            server.halt(false);
        }
    }

    private static void admissionAndTagChanges(MinecraftServer server, MixedHelmetData data) throws ReflectiveOperationException {
        for (var helmet : List.of(Items.LEATHER_HELMET, Items.COPPER_HELMET, Items.CHAINMAIL_HELMET, Items.GOLDEN_HELMET,
                Items.IRON_HELMET, Items.DIAMOND_HELMET, Items.NETHERITE_HELMET, Items.TURTLE_HELMET)) {
            require(HelmetHalf.isEligibleSource(new ItemStack(helmet)), "Vanilla helmet was rejected: " + helmet);
        }

        var untagged = new ItemStack(Items.STONE);
        untagged.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).build());
        for (var rejected : List.of(ItemStack.EMPTY, new ItemStack(Items.CARVED_PUMPKIN), new ItemStack(Items.PLAYER_HEAD),
                new ItemStack(Items.ZOMBIE_HEAD), new ItemStack(Items.IRON_BOOTS), new ItemStack(Items.IRON_HELMET, 2),
                untagged, root(data))) {
            require(!HelmetHalf.isEligibleSource(rejected), "Invalid source was admitted: " + rejected);
        }

        var holder = (Holder.Reference<?>) untagged.getItem().builtInRegistryHolder();
        var originalTags = holder.tags().toList();
        var bindTags = Holder.Reference.class.getDeclaredMethod("bindTags", Collection.class);
        bindTags.setAccessible(true);
        var tagField = Holder.Reference.class.getDeclaredField("tags");
        tagField.setAccessible(true);
        try {
            bindTags.invoke(holder, List.of(ItemTags.HEAD_ARMOR));
            require(HelmetHalf.isEligibleSource(untagged), "Admission did not follow the new tag");
            var pair = new MixedHelmetData(new HelmetHalf(untagged), data.right());
            var ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
            var saved = ItemStack.CODEC.encodeStart(ops, root(pair)).getOrThrow();

            bindTags.invoke(holder, List.of());
            require(!HelmetHalf.isEligibleSource(untagged), "Admission did not follow tag removal");
            require(MixedHelmetStructure.validData(ItemStack.CODEC.parse(ops, saved).getOrThrow()).orElseThrow().equals(pair),
                    "Tag removal invalidated existing sources");

            tagField.set(holder, null);
            require(MixedHelmetStructure.validData(ItemStack.CODEC.parse(ops, saved).getOrThrow()).orElseThrow().equals(pair),
                    "Existing sources could not be read before tags were bound");
        } finally {
            bindTags.invoke(holder, originalTags);
        }
    }

    private static void rejectNestedData(MinecraftServer server, MixedHelmetData data) {
        var ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
        var nested = MixedHelmetData.CODEC.encodeStart(ops, data).getOrThrow().getAsJsonObject();
        var component = HelmetsContent.MIXED_HELMET_DATA_ID.toString();
        nested.getAsJsonObject("left").getAsJsonObject("components").add(component, nested.deepCopy());
        require(MixedHelmetData.CODEC.parse(ops, nested).isError(), "Saved data accepted a nested pair");
        var missing = JsonParser.parseString("{\"id\":\"absent:helmet\",\"count\":1}");
        require(HelmetHalf.CODEC.parse(ops, missing).result().isEmpty(), "A missing source was substituted");

        var disguised = data.left().source();
        disguised.set(HelmetsContent.mixedHelmetDataType(), data);
        require(!HelmetHalf.isValidSource(disguised) && MixedHelmetStructure.validData(disguised).isEmpty(),
                "Mixed data on a native item bypassed the source or root check");

        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
        try {
            // Raw ItemStacks bypass the snapshot constructor and exercise the wire decoder's guard.
            ItemStack.STREAM_CODEC.encode(buffer, disguised);
            ItemStack.STREAM_CODEC.encode(buffer, data.right().source());
            try {
                MixedHelmetData.STREAM_CODEC.decode(buffer);
                throw new AssertionError("The network codec accepted a nested pair");
            } catch (RuntimeException expected) {
                // The next round trip also verifies the recursion guard was cleared.
            }
        } finally {
            buffer.release();
        }
    }

    private static void roundTrip(MinecraftServer server, MixedHelmetData data) {
        var root = root(data);
        var ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
        var saved = ItemStack.CODEC.encodeStart(ops, root).getOrThrow();
        var loaded = ItemStack.CODEC.parse(ops, saved).getOrThrow();
        var restored = MixedHelmetStructure.validData(loaded).orElseThrow();
        require(restored.equals(data) && !restored.left().source().has(DataComponents.REPAIRABLE),
                "The persistent codec changed source order or component patches");

        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
        try {
            ItemStack.STREAM_CODEC.encode(buffer, root);
            var received = ItemStack.STREAM_CODEC.decode(buffer);
            require(MixedHelmetStructure.validData(received).orElseThrow().equals(data),
                    "The network codec changed the pair or its equipment");
        } finally {
            buffer.release();
        }
    }

    private static void equipment(MinecraftServer server, MixedHelmetData data) {
        var sound = Holder.direct(SoundEvent.createFixedRangeEvent(Identifier.parse("fixture:helmet_equip"), 9.0F));
        var custom = data.right().source();
        custom.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).setEquipSound(sound).build());
        var customHalf = new HelmetHalf(custom);
        for (var order : List.of(new MixedHelmetData(data.left(), customHalf), new MixedHelmetData(customHalf, data.left()))) {
            require(MixedHelmetStructure.projectEquipment(order).equipSound().equals(sound),
                    "The lone custom equip sound depended on orientation");
        }

        var player = new ServerPlayer(server, server.overworld(), new GameProfile(UUID.randomUUID(), "helmet-check"),
                ClientInformation.createDefault());
        var valid = root(data);
        var headSlot = player.inventoryMenu.getSlot(5);
        require(headSlot.mayPlace(valid) && player.getEquipmentSlotForItem(valid) == EquipmentSlot.HEAD
                        && player.canEquipWithDispenser(valid), "Native equipment paths rejected a valid mixed helmet");
        player.setItemInHand(InteractionHand.MAIN_HAND, valid.copy());
        valid.getItem().use(server.overworld(), player, InteractionHand.MAIN_HAND);
        require(ItemStack.matches(player.getItemBySlot(EquipmentSlot.HEAD), valid), "Use did not equip a valid helmet");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);

        var bare = new ItemStack(valid.getItem());
        require(MixedHelmetStructure.classify(bare) == MixedHelmetStructure.State.BARE && !bare.has(DataComponents.EQUIPPABLE),
                "A fresh mixed helmet is not bare");
        var missingData = valid.copy();
        missingData.remove(HelmetsContent.mixedHelmetDataType());
        var wrongEquipment = valid.copy();
        wrongEquipment.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.FEET).build());
        for (var invalid : List.of(bare, missingData, wrongEquipment, valid.copyWithCount(2))) {
            require(!headSlot.mayPlace(invalid) && !player.isEquippableInSlot(invalid, EquipmentSlot.FEET)
                            && player.getEquipmentSlotForItem(invalid) == EquipmentSlot.MAINHAND && !player.canEquipWithDispenser(invalid),
                    "An invalid mixed helmet could enter an armor slot or dispenser path");
            player.setItemInHand(InteractionHand.MAIN_HAND, invalid.copy());
            invalid.getItem().use(server.overworld(), player, InteractionHand.MAIN_HAND);
            require(player.getItemBySlot(EquipmentSlot.HEAD).isEmpty() && player.getItemBySlot(EquipmentSlot.FEET).isEmpty(),
                    "Use equipped an invalid mixed helmet");
        }

        var nativeHelmet = new ItemStack(Items.IRON_HELMET);
        require(headSlot.mayPlace(nativeHelmet) && player.canEquipWithDispenser(nativeHelmet),
                "The mixed helmet guards affected a native helmet");
    }

    private static ItemStack root(MixedHelmetData data) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID));
        MixedHelmetStructure.apply(stack, data);
        return stack;
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
