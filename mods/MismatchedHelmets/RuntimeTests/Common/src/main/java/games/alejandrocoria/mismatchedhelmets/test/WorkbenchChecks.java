package games.alejandrocoria.mismatchedhelmets.test;

import com.mojang.authlib.GameProfile;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRules;
import games.alejandrocoria.mismatchedhelmets.recipe.MixedHelmetWorkbenchRecipe;
import games.alejandrocoria.mismatchedhelmets.test.mixin.RecipeManagerInvoker;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchContributors;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import net.minecraft.core.Holder;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class WorkbenchChecks {
    private WorkbenchChecks() {
    }

    static WorkbenchInput input() {
        var left = new ItemStack(Items.IRON_HELMET);
        left.setDamageValue(7);
        var right = new ItemStack(Items.DIAMOND_HELMET);
        right.setDamageValue(12);
        return new WorkbenchInput(left, right);
    }

    static void writeRules(Path directory, String armor, String durability) throws IOException {
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(CompositionRules.ATTRIBUTES_FILE), """
                [attributes]
                fallback = "separate"
                [attributes."minecraft:armor"]
                policy = "%s"
                """.formatted(armor));
        Files.writeString(directory.resolve(CompositionRules.COMPONENTS_FILE), """
                [durability]
                policy = "%s"
                [repair_cost]
                policy = "maximum"
                [components]
                """.formatted(durability));
    }

    static void verify(MinecraftServer server) throws ReflectiveOperationException {
        var level = server.overworld();
        var player = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "helmets-menu"),
                ClientInformation.createDefault());
        new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false));

        require(WorkbenchContributors.emptySlotIcons(input().left()).equals(List.of(InventoryMenu.EMPTY_ARMOR_SLOT_HELMET))
                        && WorkbenchContributors.emptySlotIcons(new ItemStack(Items.CARVED_PUMPKIN)).isEmpty(),
                "The helmet hint disagrees with input admission");
        for (var other : List.of(Items.IRON_BOOTS, Items.IRON_LEGGINGS, Items.CARVED_PUMPKIN)) {
            var input = new WorkbenchInput(input().left(), new ItemStack(other));
            require(level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input, level).isEmpty(),
                    "A cross-slot or non-armor head item matched the loaded helmet recipe");
        }

        var recipe = level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input(), level).orElseThrow().value();
        require(recipe instanceof MixedHelmetWorkbenchRecipe, "The loaded helmet recipe is missing");
        var expected = recipe.assemblePair(input());
        for (int first : List.of(2, 3)) {
            player.getInventory().clearContent();
            var menu = ready(player);
            require(ItemStack.matches(menu.getSlot(2).getItem(), expected.primary())
                            && ItemStack.matches(menu.getSlot(3).getItem(), expected.inverse()), "Menu previews have the wrong order");
            menu.clicked(first, 0, ContainerInput.PICKUP, player);
            require(menu.isCommitted() && !menu.getSlot(0).hasItem() && !menu.getSlot(1).hasItem(),
                    "First pickup did not consume both inputs exactly once");
            require(ItemStack.matches(menu.getCarried(), first == 2 ? expected.primary() : expected.inverse()),
                    "Pickup delivered a different stack from the preview");
            menu.setCarried(ItemStack.EMPTY);
            menu.removed(player);
            var returned = inventory(player);
            require(returned.size() == 1 && ItemStack.matches(returned.getFirst(), first == 2 ? expected.inverse() : expected.primary()),
                    "Close lost or duplicated the paid inverse");
        }

        player.getInventory().clearContent();
        var unpaid = ready(player);
        unpaid.removed(player);
        require(inventory(player).size() == 2 && has(player, input().left()) && has(player, input().right()),
                "Unpaid close did not return exactly the inputs");

        player.getInventory().clearContent();
        var shift = ready(player);
        require(!shift.quickMoveStack(player, 3).isEmpty() && !shift.quickMoveStack(player, 2).isEmpty()
                        && !shift.isCommitted() && inventory(player).size() == 2
                        && has(player, expected.primary()) && has(player, expected.inverse()),
                "Quick-move did not deliver both paid outputs");

        verifyTagChange(player);
        verifyRecipeChange(server, player);
    }

    private static void verifyTagChange(ServerPlayer player) throws ReflectiveOperationException {
        var stale = ready(player);
        var holder = (Holder.Reference<?>) Items.IRON_HELMET.builtInRegistryHolder();
        var tags = holder.tags().toList();
        var bindTags = Holder.Reference.class.getDeclaredMethod("bindTags", Collection.class);
        bindTags.setAccessible(true);
        try {
            bindTags.invoke(holder, tags.stream().filter(tag -> !tag.equals(ItemTags.HEAD_ARMOR)).toList());
            require(WorkbenchContributors.emptySlotIcons(input().left()).isEmpty(), "A removed tag kept the helmet hint");
            stale.clicked(2, 0, ContainerInput.PICKUP, player);
            require(stale.getCarried().isEmpty() && !stale.getSlot(2).hasItem() && stale.getSlot(0).hasItem(),
                    "A removed tag let the player take an unpaid preview");
        } finally {
            bindTags.invoke(holder, tags);
        }
        require(ready(player).getSlot(2).hasItem(), "Restoring the tag did not restore admission");
    }

    private static void verifyRecipeChange(MinecraftServer server, ServerPlayer player) {
        var manager = server.getRecipeManager();
        var original = List.copyOf(manager.getRecipes());
        var stale = ready(player);
        var paid = ready(player);
        paid.clicked(2, 0, ContainerInput.PICKUP, player);
        var retained = paid.getSlot(3).getItem().copy();
        try {
            applyRecipes(server, original.stream().filter(holder -> !(holder.value() instanceof MixedHelmetWorkbenchRecipe)).toList());
            require(stale.quickMoveStack(player, 3).isEmpty() && stale.getSlot(0).hasItem() && stale.getSlot(1).hasItem(),
                    "Removing the recipe let a stale quick-move consume the inputs");
            require(ItemStack.matches(paid.getSlot(3).safeTake(1, 1, player), retained),
                    "Removing the recipe invalidated a paid output");
        } finally {
            applyRecipes(server, original);
        }
    }

    private static void applyRecipes(MinecraftServer server, List<RecipeHolder<?>> recipes) {
        var manager = server.getRecipeManager();
        ((RecipeManagerInvoker) manager).helmets$apply(RecipeMap.create(recipes), server.getResourceManager(), Profiler.get());
        manager.finalizeRecipeLoading(server.overworld().enabledFeatures());
    }

    private static WorkbenchMenu ready(ServerPlayer player) {
        var menu = new WorkbenchMenu(1, player.getInventory());
        var input = input();
        menu.getSlot(0).set(input.left());
        menu.getSlot(1).set(input.right());
        return menu;
    }

    static List<ItemStack> inventory(Player player) {
        return player.getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty()).toList();
    }

    static boolean has(Player player, ItemStack stack) {
        return inventory(player).stream().anyMatch(candidate -> ItemStack.matches(candidate, stack));
    }
}
