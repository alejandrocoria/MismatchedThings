package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.data.SuspendedHelmetData;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class BetterNetherHelmetChecks {
    private BetterNetherHelmetChecks() {
    }

    static void verify(MinecraftServer server) {
        try {
            verifyLiveOption(server);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not exercise Better Nether's live piglin option", failure);
        }
    }

    private static void verifyLiveOption(MinecraftServer server) throws ReflectiveOperationException {
        var player = RepairFixtures.player(server);
        var configs = Class.forName("org.betterx.betternether.config.Configs");
        var rules = configs.getField("GAME_RULES").get(null);
        var option = rules.getClass().getField("piglinIgnoreNetherArmor").get(rules);
        var original = option.getClass().getMethod("get").invoke(option);
        var set = option.getClass().getMethod("set", Object.class);
        var ruby = nativeStack(server, "nether_ruby_helmet");
        var iron = new ItemStack(Items.IRON_HELMET);
        var rubyRoots = pair(server, ruby, iron);

        try {
            for (String tier : List.of("cincinnasite", "nether_ruby", "flaming_ruby")) {
                var nativeHelmet = nativeStack(server, tier + "_helmet");
                var roots = pair(server, nativeHelmet, iron);
                // Reuse the crafted pair across the config changes to exercise live reads.
                for (boolean enabled : List.of(true, false, true)) {
                    set.invoke(option, enabled);
                    verifyArmor(player, nativeHelmet, EquipmentSlot.HEAD, enabled, "native " + tier);
                    verifyArmor(player, roots.getFirst(), EquipmentSlot.HEAD, enabled, tier + " on left");
                    verifyArmor(player, roots.getLast(), EquipmentSlot.HEAD, enabled, tier + " on right");
                }
            }

            verifyNonQualifyingStacks(player, rubyRoots.getFirst(), iron);
            var loader = FabricLoader.getInstance();
            var boots = loader.isModLoaded("mismatchedboots")
                        ? pair(server, nativeStack(server, "nether_ruby_boots"), new ItemStack(Items.IRON_BOOTS)) : List.<ItemStack>of();
            var leggings = loader.isModLoaded("mismatchedleggings")
                           ? pair(server, nativeStack(server, "nether_ruby_leggings"), new ItemStack(Items.IRON_LEGGINGS)) : List.<ItemStack>of();
            for (boolean enabled : List.of(true, false, true)) {
                set.invoke(option, enabled);
                boots.forEach(stack -> verifyArmor(player, stack, EquipmentSlot.FEET, enabled, "mixed boots alone"));
                leggings.forEach(stack -> verifyArmor(player, stack, EquipmentSlot.LEGS, enabled, "mixed leggings alone"));
                if (!boots.isEmpty() && !leggings.isEmpty()) {
                    clearArmor(player);
                    player.setItemSlot(EquipmentSlot.FEET, boots.getLast());
                    player.setItemSlot(EquipmentSlot.LEGS, leggings.getFirst());
                    player.setItemSlot(EquipmentSlot.HEAD, rubyRoots.getLast());
                    require(PiglinAi.isWearingSafeArmor(player) == enabled, "Mixed siblings require original Better Nether armor");
                }
            }

            set.invoke(option, false);
            verifyArmor(player, rubyRoots.getFirst(), EquipmentSlot.HEAD, false, "mixed helmet with option off");
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
            require(PiglinAi.isWearingSafeArmor(player), "Disabled Better Nether option suppressed vanilla gold");
        } finally {
            set.invoke(option, original);
        }
    }

    private static void verifyNonQualifyingStacks(ServerPlayer player, ItemStack valid, ItemStack iron) {
        var bare = new ItemStack(valid.getItem());
        var malformed = valid.copy();
        malformed.remove(DataComponents.EQUIPPABLE);
        var suspended = valid.copy();
        suspended.set(HelmetsContent.createSuspendedDataType(),
                SuspendedHelmetData.of(new CompoundTag(), new CompoundTag(), new CompoundTag()));
        var unrelated = iron.copy();
        unrelated.set(HelmetsContent.mixedHelmetDataType(), MixedHelmetStructure.validData(valid).orElseThrow());
        for (var stack : List.of(bare, malformed, suspended, unrelated, iron)) {
            verifyArmor(player, stack, EquipmentSlot.HEAD, false, "nonqualifying head stack");
        }
        verifyArmor(player, valid, EquipmentSlot.FEET, false, "mixed helmet in the wrong slot");
        clearArmor(player);
        require(player.getInventory().add(valid.copy()), "Could not add the mixed helmet to inventory");
        require(!PiglinAi.isWearingSafeArmor(player), "Inventory-only mixed helmet granted piglin recognition");
    }

    private static void verifyArmor(ServerPlayer player, ItemStack stack, EquipmentSlot slot, boolean expected, String label) {
        clearArmor(player);
        var before = stack.copy();
        player.setItemSlot(slot, stack);
        require(PiglinAi.isWearingSafeArmor(player) == expected, "Wrong piglin recognition for " + label + ": " + stack);
        require(ItemStack.matches(stack, before), "Piglin recognition mutated " + label);
    }

    private static void clearArmor(ServerPlayer player) {
        for (var slot : EquipmentSlotGroup.ARMOR) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
    }

    private static ItemStack nativeStack(MinecraftServer server, String name) throws ReflectiveOperationException {
        var id = Identifier.fromNamespaceAndPath("betternether", name);
        var item = BuiltInRegistries.ITEM.getOptional(id).orElseThrow();
        var stack = item.getDefaultInstance();
        item.getClass().getMethod("setupItemStack", ItemStack.class, HolderLookup.Provider.class)
                .invoke(item, stack, server.registryAccess());
        return stack;
    }

    private static List<ItemStack> pair(MinecraftServer server, ItemStack nativeStack, ItemStack iron) {
        var level = server.overworld();
        var input = new WorkbenchInput(nativeStack, iron);
        var recipe = level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input, level).orElseThrow();
        var pair = recipe.value().assemblePair(input, level.registryAccess());
        require(pair.isComplete(), "Workbench produced an incomplete pair for " + nativeStack);
        return List.of(pair.primary(), pair.inverse());
    }
}
