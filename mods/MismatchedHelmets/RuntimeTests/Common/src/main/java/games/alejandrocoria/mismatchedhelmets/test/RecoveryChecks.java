package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.data.HelmetHalf;
import games.alejandrocoria.mismatchedhelmets.data.RecoveryRefusalException;
import games.alejandrocoria.mismatchedhelmets.data.SuspendedHelmetData;
import games.alejandrocoria.mismatchedhelmets.data.SuspendedHelmetItemCodec;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import games.alejandrocoria.mismatchedthings.api.WorkbenchResult;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.AABB;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class RecoveryChecks {
    private static final BlockPos STORAGE = new BlockPos(0, 65, 0);
    private static final ChunkPos CHUNK = ChunkPos.containing(STORAGE);
    private static final Identifier WALLET_ID = fixtureId("wallet");
    private static final long WALLET = 9_007_199_254_740_993L;
    private static final Component RENAMED = Component.literal("Name changed while suspended");
    private static final List<String> KEYS = List.of("helmet", "worn", "leggings", "boots", "bare", "ordinary");
    private static boolean started;
    private static boolean done;

    private RecoveryChecks() {
    }

    static boolean enabled() {
        return !stage().isEmpty();
    }

    static void tick(MinecraftServer server) {
        if (done || !server.isDedicatedServer()) {
            return;
        }
        var level = server.overworld();
        if (!started) {
            level.setChunkForced(CHUNK.x(), CHUNK.z(), true);
            started = true;
        }
        if (!level.areEntitiesActuallyLoadedAndTicking(CHUNK)) {
            return;
        }
        done = true;

        try {
            if (stage().equals("write")) {
                write(server);
            } else {
                verify(server);
            }
            server.saveAllChunks(false, true, true);
            Files.writeString(report(stage() + ".ok"), "Native recovery " + stage() + " passed\n");
        } catch (IOException | ReflectiveOperationException failure) {
            throw new IllegalStateException("Helmets recovery failed at " + stage(), failure);
        } finally {
            level.setChunkForced(CHUNK.x(), CHUNK.z(), false);
            server.halt(false);
        }
    }

    private static void write(MinecraftServer server) throws IOException, ReflectiveOperationException {
        var level = server.overworld();
        level.setBlock(STORAGE, Blocks.BARREL.defaultBlockState(), 3);
        var storage = storage(server);
        var pair = pair(server, new ItemStack(Items.TURTLE_HELMET), source("helmet"));
        var stand = new ArmorStand(level, 1.5, 65, 0.5);
        stand.setNoGravity(true);
        stand.setInvulnerable(true);
        stand.setItemSlot(EquipmentSlot.HEAD, decorate(server, pair.inverse()));
        require(level.addFreshEntity(stand), "Could not persist the equipped helmet fixture");

        storage.setItem(0, decorate(server, pair.primary()));
        storage.setItem(2, decorate(server, pair(server, source("leggings"), new ItemStack(Items.GOLDEN_LEGGINGS)).primary()));
        storage.setItem(3, decorate(server, pair(server, source("boots"), new ItemStack(Items.GOLDEN_BOOTS)).primary()));
        storage.setItem(4, new ItemStack(BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID)));
        storage.setItem(5, new ItemStack(Items.DIAMOND_HELMET));
        storage.setChanged();

        var original = new CompoundTag();
        for (int slot = 0; slot < KEYS.size(); slot++) {
            original.put(KEYS.get(slot), encode(server, stack(storage, stand, slot)));
        }
        NbtIo.writeCompressed(original, report("original.nbt"));

        verifyTagRemoval(server, original.getCompoundOrEmpty("helmet"));
        quarantineAndBudget(server);
    }

    private static void verify(MinecraftServer server) throws IOException {
        boolean absent = stage().startsWith("absent");
        boolean active = stage().equals("restore") || stage().equals("reloaded");
        require(BuiltInRegistries.ITEM.containsKey(fixtureId("helmet")) == !absent
                        && BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(WALLET_ID) == !absent,
                "Fixture mod presence does not match the recovery stage");

        var storage = storage(server);
        var stands = server.overworld().getEntitiesOfClass(ArmorStand.class, new AABB(STORAGE).inflate(3));
        require(stands.size() == 1, "The native world did not restore the equipped armor stand");
        var stand = stands.getFirst();
        var original = NbtIo.readCompressed(report("original.nbt"), NbtAccounter.unlimitedHeap());

        for (int slot = 0; slot < KEYS.size(); slot++) {
            String key = KEYS.get(slot);
            ItemStack stack = stack(storage, stand, slot);
            CompoundTag payload = original.getCompoundOrEmpty(key);
            if (active || slot >= 4) {
                ItemStack expected = decode(server, payload);
                if (slot == 0) {
                    expected.set(DataComponents.CUSTOM_NAME, RENAMED);
                }
                require(ItemStack.matches(stack, expected), "Native recovery changed " + key);
                if (slot < 4) {
                    require(stack.get(walletType()) == WALLET, "Recovery lost root-only wallet on " + key);
                }
            } else if (slot < 2) {
                verifyShell(server, stack, payload);
                if (slot == 0 && !stage().equals("absent")) {
                    require(stack.getHoverName().equals(RENAMED), "A later inactive load lost the passive rename");
                }
            } else {
                String archiveId = slot == 2 ? "mismatchedleggings:suspended_leggings" : "mismatchedboots:suspended_boots";
                require(encode(server, stack).getCompoundOrEmpty("components").contains(archiveId),
                        "The sibling wrapper did not park " + key);
            }
        }

        if (active) {
            require(MixedHelmetStructure.validData(stand.getItemBySlot(EquipmentSlot.HEAD)).isPresent(),
                    "The equipped helmet did not reactivate");
            verifyTurtleEffect(server, storage.getItem(0), true);
        }

        if (stage().equals("absent")) {
            var root = storage.getItem(0);
            verifyTurtleEffect(server, root, false);
            var renamed = renameAndCheckWorkstations(server, root);
            storage.setItem(0, renamed);
            storage.setChanged();

            var saved = new CompoundTag();
            for (int slot = 0; slot < 2; slot++) {
                saved.put(KEYS.get(slot), encode(server, stack(storage, stand, slot)));
            }
            NbtIo.writeCompressed(saved, report("suspended.nbt"));
        } else if (!active) {
            var saved = NbtIo.readCompressed(report("suspended.nbt"), NbtAccounter.unlimitedHeap());
            for (int slot = 0; slot < 2; slot++) {
                require(encode(server, stack(storage, stand, slot)).equals(saved.getCompoundOrEmpty(KEYS.get(slot))),
                        "A repeated or partial read changed the saved shell");
            }
        }
    }

    private static void verifyShell(MinecraftServer server, ItemStack stack, CompoundTag active) {
        var archive = HelmetsContent.suspendedHelmetData(stack).orElseThrow();
        var equipment = stack.get(DataComponents.EQUIPPABLE);
        require(MixedHelmetStructure.canEquip(stack) && MixedHelmetStructure.validData(stack).isEmpty()
                        && !archive.conflicted() && !archive.quarantined()
                        && equipment != null && !equipment.damageOnHurt() && equipment.slot() == EquipmentSlot.HEAD
                        && stack.getEnchantments().isEmpty() && !stack.isEnchantable(),
                "A suspended helmet lost its inert HEAD shell");
        var patch = active.getCompoundOrEmpty("components");
        for (String key : List.of(HelmetsContent.MIXED_HELMET_DATA_ID.toString(), WALLET_ID.toString(),
                "minecraft:attribute_modifiers", "minecraft:enchantments")) {
            require(patch.contains(key) && patch.get(key).equals(archive.original().get(key)),
                    "Protected data was lost for " + key);
        }

        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
        try {
            ItemStack.STREAM_CODEC.encode(buffer, stack);
            var wire = ItemStack.STREAM_CODEC.decode(buffer);
            require(ItemStack.matches(stack, wire) && MixedHelmetStructure.canEquip(wire),
                    "The suspended shell did not survive its native packet codec");
        } finally {
            buffer.release();
        }
    }

    @SuppressWarnings("deprecation")
    private static void verifyTurtleEffect(MinecraftServer server, ItemStack root, boolean active) {
        var player = RepairFixtures.player(server);
        player.setPos(0.5, 80, 0.5);
        player.setNoGravity(true);
        require(player.isEquippableInSlot(root, EquipmentSlot.HEAD), "History shell could not be put back on");
        player.setItemSlot(EquipmentSlot.HEAD, root);
        for (int tick = 0; tick < 3; tick++) {
            player.doTick();
        }
        require(player.hasEffect(MobEffects.WATER_BREATHING) == active && (player.getArmorValue() > 0) == active,
                "Source effects or armor did not match the recovery stage");
    }

    private static ItemStack renameAndCheckWorkstations(MinecraftServer server, ItemStack root) {
        var player = RepairFixtures.player(server);
        var access = ContainerLevelAccess.create(server.overworld(), STORAGE);
        var anvil = new AnvilMenu(1, player.getInventory(), access);
        anvil.getSlot(AnvilMenu.INPUT_SLOT).set(root.copy());
        anvil.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(new ItemStack(Items.TURTLE_HELMET));
        require(anvil.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(), "Anvil admitted a suspended repair");
        anvil.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(ItemStack.EMPTY);
        anvil.setItemName(RENAMED.getString());
        var renamed = anvil.getSlot(AnvilMenu.RESULT_SLOT).safeTake(1, 1, player);
        var expected = root.copy();
        expected.set(DataComponents.CUSTOM_NAME, RENAMED);
        require(ItemStack.matches(renamed, expected), "Passive rename changed fields outside the name");

        var grindstone = new GrindstoneMenu(2, player.getInventory(), access);
        grindstone.getSlot(0).set(renamed.copy());
        grindstone.getSlot(1).set(new ItemStack(Items.TURTLE_HELMET));
        require(grindstone.getSlot(2).getItem().isEmpty(), "Grindstone admitted a suspended repair");

        var smithing = new SmithingMenu(3, player.getInventory(), access);
        smithing.getSlot(SmithingMenu.TEMPLATE_SLOT).set(new ItemStack(Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE));
        smithing.getSlot(SmithingMenu.BASE_SLOT).set(renamed.copy());
        smithing.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(new ItemStack(Items.DIAMOND));
        require(smithing.getSlot(SmithingMenu.RESULT_SLOT).getItem().isEmpty(), "Smithing admitted an inactive root");

        var crafting = CraftingInput.of(2, 1, List.of(renamed.copy(), new ItemStack(Items.TURTLE_HELMET)));
        require(server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, crafting, server.overworld()).isEmpty(),
                "Crafting admitted an inactive root");
        return renamed;
    }

    private static void verifyTagRemoval(MinecraftServer server, CompoundTag payload) throws ReflectiveOperationException {
        var holder = BuiltInRegistries.ITEM.get(fixtureId("helmet")).orElseThrow();
        var originalTags = holder.tags().toList();
        var bind = Holder.Reference.class.getDeclaredMethod("bindTags", Collection.class);
        bind.setAccessible(true);
        bind.invoke(holder, originalTags.stream().filter(tag -> !tag.equals(ItemTags.HEAD_ARMOR)).toList());
        try {
            require(!HelmetHalf.isEligibleSource(source("helmet"))
                            && MixedHelmetStructure.validData(decode(server, payload)).isPresent(),
                    "Tag removal also suspended existing helmet history");
        } finally {
            bind.invoke(holder, originalTags);
        }
    }

    private static void quarantineAndBudget(MinecraftServer server) {
        var corrupt = new CompoundTag();
        corrupt.putString("id", HelmetsContent.MIXED_HELMET_ID.toString());
        var patch = new CompoundTag();
        patch.put(SuspendedHelmetItemCodec.ARCHIVE, new ByteArrayTag(new byte[]{1, 2, 3}));
        corrupt.put("components", patch);
        var first = decode(server, corrupt);
        var archive = HelmetsContent.suspendedHelmetData(first).orElseThrow();
        require(archive.quarantined() && !MixedHelmetStructure.canEquip(first)
                        && ItemStack.matches(first, decode(server, encode(server, first))),
                "Corrupt archive grew, lost its data or allowed equipment");

        patch.put(SuspendedHelmetItemCodec.ARCHIVE, new ByteArrayTag(new byte[SuspendedHelmetData.MAX_BYTES + 1]));
        try {
            decode(server, corrupt);
            throw new AssertionError("Oversized recovery archive was accepted");
        } catch (RecoveryRefusalException expected) {
            // Rejected at the native persistence boundary before building an archive.
        }
    }

    private static ItemStack decorate(MinecraftServer server, ItemStack root) {
        root.setDamageValue(27);
        root.set(DataComponents.CUSTOM_NAME, Component.literal("Name before suspension"));
        root.set(DataComponents.REPAIR_COST, 5);
        root.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PROTECTION), 3);
        root.set(walletType(), WALLET);
        return root;
    }

    private static WorkbenchResult pair(MinecraftServer server, ItemStack first, ItemStack second) {
        var input = new WorkbenchInput(first, second);
        var level = server.overworld();
        return server.getRecipeManager().getRecipeFor(MismatchedWorkbench.recipeType(), input, level)
                .orElseThrow().value().assemblePair(input, level.registryAccess());
    }

    private static ItemStack stack(BarrelBlockEntity storage, ArmorStand stand, int slot) {
        return slot == 1 ? stand.getItemBySlot(EquipmentSlot.HEAD) : storage.getItem(slot);
    }

    private static BarrelBlockEntity storage(MinecraftServer server) {
        var barrel = server.overworld().getBlockEntity(STORAGE);
        require(barrel instanceof BarrelBlockEntity, "Native world load lost the recovery barrel");
        return (BarrelBlockEntity) barrel;
    }

    private static Identifier fixtureId(String path) {
        return Identifier.fromNamespaceAndPath("helmets_recovery_fixture", path);
    }

    private static ItemStack source(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(fixtureId(path)).orElseThrow());
    }

    @SuppressWarnings("unchecked")
    private static DataComponentType<Long> walletType() {
        return (DataComponentType<Long>) BuiltInRegistries.DATA_COMPONENT_TYPE.getOptional(WALLET_ID).orElseThrow();
    }

    private static CompoundTag encode(MinecraftServer server, ItemStack stack) {
        var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        return (CompoundTag) ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
    }

    private static ItemStack decode(MinecraftServer server, CompoundTag data) {
        var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        return ItemStack.CODEC.parse(ops, data).getOrThrow();
    }

    private static String stage() {
        return System.getProperty("helmets.test.recoveryStage", "");
    }

    private static Path report(String file) {
        return Path.of(System.getProperty("helmets.test.recoveryReports"), file);
    }
}
