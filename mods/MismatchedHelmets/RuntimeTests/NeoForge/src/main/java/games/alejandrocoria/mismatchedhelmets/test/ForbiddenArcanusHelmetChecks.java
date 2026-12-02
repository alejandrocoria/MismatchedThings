package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import games.alejandrocoria.mismatchedthings.api.WorkbenchResult;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.function.Supplier;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class ForbiddenArcanusHelmetChecks {
    static final Identifier AUREAL = id("generic.aureal_regeneration");

    private ForbiddenArcanusHelmetChecks() {
    }

    static void verify(MinecraftServer server) throws ReflectiveOperationException {
        var draco = item("draco_arcanus_helmet");
        var tyr = item("tyr_helmet");
        var iron = new ItemStack(Items.IRON_HELMET);
        var dracoAndIron = pair(server, draco, iron);
        var tyrAndIron = pair(server, tyr, iron);
        var both = pair(server, draco, tyr);
        for (var sample : new ItemStack[]{draco, tyr}) {
            checkWornAureal(server, sample, sample.is(draco.getItem()) ? 1 : 2);
        }
        checkMixedAureal(server, dracoAndIron.primary(), 1);
        checkMixedAureal(server, dracoAndIron.inverse(), 0);
        checkMixedAureal(server, tyrAndIron.primary(), 2);
        checkMixedAureal(server, tyrAndIron.inverse(), 0);
        checkMixedAureal(server, both.primary(), 1);
        checkMixedAureal(server, both.inverse(), 2);

        var leggings = pair(server, item("draco_arcanus_leggings"), new ItemStack(Items.IRON_LEGGINGS)).primary();
        var boots = pair(server, item("draco_arcanus_boots"), new ItemStack(Items.IRON_BOOTS)).primary();
        checkWornAureal(server, both.inverse(), 4, leggings, boots);
    }

    private static void checkMixedAureal(MinecraftServer server, ItemStack root, int rate) throws ReflectiveOperationException {
        var attribute = BuiltInRegistries.ATTRIBUTE.get(AUREAL).orElseThrow();
        double stored = root.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().stream()
                .filter(entry -> entry.attribute().is(AUREAL))
                .mapToDouble(entry -> {
                    require(entry.attribute() == attribute, "Expected a canonical Aureal holder in " + root);
                    return entry.modifier().amount();
                }).sum();
        require(stored == rate, "Unexpected stored Aureal amount for " + root);
        checkWornAureal(server, root, rate);
    }

    private static void checkWornAureal(MinecraftServer server, ItemStack helmet, int rate, ItemStack... siblings)
            throws ReflectiveOperationException {
        var player = RepairFixtures.player(server);
        var level = player.level();
        var attribute = BuiltInRegistries.ATTRIBUTE.get(AUREAL).orElseThrow();
        var update = LivingEntity.class.getDeclaredMethod("detectEquipmentUpdates");
        update.setAccessible(true);
        long originalTime = level.getGameTime();
        var worldData = server.getWorldData().overworldData();
        // Native attachment sync reads channel state even for a disconnected fixture player.
        var channel = new EmbeddedChannel(player.connection.getConnection());
        try {
            player.setItemSlot(EquipmentSlot.HEAD, helmet.copy());
            for (var sibling : siblings) {
                player.setItemSlot(sibling.get(DataComponents.EQUIPPABLE).slot(), sibling.copy());
            }
            update.invoke(player);
            require(player.getAttributeValue(attribute) == rate, "Unexpected equipped Aureal amount for " + helmet);
            // Disconnected fixture players are outside the server's tick list.
            worldData.setGameTime(100);
            int before = aureal(player);
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Pre(player));
            require(aureal(player) == before + rate, "Native Aureal tick did not use the equipped attribute");
        } finally {
            worldData.setGameTime(originalTime);
            channel.finishAndReleaseAll();
        }
    }

    @SuppressWarnings("unchecked")
    private static int aureal(ServerPlayer player) throws ReflectiveOperationException {
        var type = (Supplier<AttachmentType<Object>>) Class.forName(
                "com.stal111.forbidden_arcanus.core.init.other.ModAttachmentTypes").getField("AUREAL").get(null);
        var storage = player.getData(type.get());
        return (int) storage.getClass().getMethod("amount").invoke(storage);
    }

    static WorkbenchResult pair(MinecraftServer server, ItemStack left, ItemStack right) {
        var level = server.overworld();
        var input = new WorkbenchInput(left, right);
        var recipe = level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input, level).orElseThrow();
        var pair = recipe.value().assemblePair(input, level.registryAccess());
        require(pair.isComplete(), "Workbench declined Forbidden Arcanus equipment: " + left + " and " + right);
        return pair;
    }

    static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(id(path)).orElseThrow());
    }

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("forbidden_arcanus", path);
    }
}
