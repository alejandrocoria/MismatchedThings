package games.alejandrocoria.helmetprobe;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static games.alejandrocoria.helmetprobe.Reports.require;

public final class ProbeServer {
    public static boolean bridgeEnabled = true;
    private static boolean finished;

    private ProbeServer() {}

    public static void tick(MinecraftServer server) {
        if (!server.isDedicatedServer() || finished || server.getTickCount() < 25) {
            return;
        }
        finished = true;
        try {
            admission(server);
            turtle(server);
            enchantments(server);
            server.saveEverything(false, true, true);
            Reports.finish("server", "admission.positiveAndNegative=true\nstructure.unboundTagsAndRebinding=true\n"
                    + "sources.persistentAndNetworkCodec=true\nturtle.nativeTimingAndBothOrders=true\n"
                    + "turtle.negativeBridgeControl=true\nenchantments.nativeRootEffects=true\n", null);
        } catch (Throwable failure) {
            Reports.finish("server", "", failure);
        } finally {
            bridgeEnabled = true;
            server.halt(false);
        }
    }

    private static void admission(MinecraftServer server) throws ReflectiveOperationException {
        for (var item : List.of(Items.LEATHER_HELMET, Items.COPPER_HELMET, Items.CHAINMAIL_HELMET,
                Items.GOLDEN_HELMET, Items.IRON_HELMET, Items.DIAMOND_HELMET, Items.NETHERITE_HELMET, Items.TURTLE_HELMET)) {
            require(ProbeData.accepts(new ItemStack(item)), "Native helmet rejected: " + item);
        }
        var arbitrary = new ItemStack(Items.STONE);
        arbitrary.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).build());
        for (var negative : List.of(new ItemStack(Items.CARVED_PUMPKIN), new ItemStack(Items.PLAYER_HEAD),
                new ItemStack(Items.ZOMBIE_HEAD), arbitrary, new ItemStack(Items.IRON_BOOTS))) {
            require(!ProbeData.accepts(negative), "Non-helmet admitted: " + negative);
        }
        var untagged = new ItemStack(BuiltInRegistries.ITEM.getValue(ProbeData.UNTAGGED_ID));
        require(ProbeData.structural(untagged) && !ProbeData.accepts(untagged), "Fixture must separate structure from category");
        var root = ProbeData.root(untagged, new ItemStack(Items.IRON_HELMET));
        var ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
        var saved = ItemStack.CODEC.encodeStart(ops, root).getOrThrow();
        var holder = (Holder.Reference<?>) untagged.getItem().builtInRegistryHolder();
        var tags = holder.tags().toList();
        var binding = Holder.Reference.class.getDeclaredMethod("bindTags", Collection.class);
        binding.setAccessible(true);
        try {
            // Components must already be bound to construct stacks. Simulate only the
            // earlier unbound-tag state on this private fixture holder, then restore it.
            var tagField = Holder.Reference.class.getDeclaredField("tags");
            tagField.setAccessible(true);
            tagField.set(holder, null);
            new ProbeData(untagged, new ItemStack(Items.IRON_HELMET));
            require(ItemStack.matches(root, ItemStack.CODEC.parse(ops, saved).getOrThrow()),
                    "Persistent reader queried unbound category tags");
            binding.invoke(holder, List.of(ItemTags.HEAD_ARMOR));
            require(ProbeData.accepts(untagged), "Admission did not follow added tag");
            binding.invoke(holder, List.of());
            require(!ProbeData.accepts(untagged), "Admission cached removed tag");
            var restored = ItemStack.CODEC.parse(ops, saved).getOrThrow();
            require(ItemStack.matches(root, restored), "Tag removal damaged saved sources");
            require(restored.get(ProbeData.TYPE).left().is(untagged.getItem()), "Lost untagged provenance");
        } finally {
            binding.invoke(holder, tags);
        }
        var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), server.registryAccess());
        try {
            ItemStack.STREAM_CODEC.encode(buffer, root);
            require(ItemStack.matches(root, ItemStack.STREAM_CODEC.decode(buffer)), "Network codec changed sources");
        } finally {
            buffer.release();
        }
        require(!ProbeData.accepts(root), "Fixture root can nest itself");
    }

    private static void turtle(MinecraftServer server) {
        var level = server.overworld();
        level.getChunk(0, 0);
        for (BlockPos pos : BlockPos.betweenClosed(0, 79, 0, 4, 84, 4)) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
        }
        for (boolean inverse : List.of(false, true)) {
            var turtle = new ItemStack(Items.TURTLE_HELMET);
            var iron = new ItemStack(Items.IRON_HELMET);
            var root = inverse ? ProbeData.root(iron, turtle) : ProbeData.root(turtle, iron);
            var nativePlayer = actor(server, turtle);
            var mixedPlayer = actor(server, root);
            ticks(nativePlayer, 3);
            ticks(mixedPlayer, 3);
            require(duration(nativePlayer) == 200 && duration(mixedPlayer) == 200, "Dry refresh differs from native");
            nativePlayer.setPos(2.5, 80, 2.5);
            mixedPlayer.setPos(2.5, 80, 2.5);
            ticks(nativePlayer, 25);
            ticks(mixedPlayer, 25);
            require(nativePlayer.isEyeInFluid(FluidTags.WATER) && mixedPlayer.isEyeInFluid(FluidTags.WATER), "Not actually submerged");
            require(duration(nativePlayer) > 0 && duration(nativePlayer) < 200
                    && duration(nativePlayer) == duration(mixedPlayer), "Underwater countdown differs from native");
            nativePlayer.setPos(8.5, 80, 8.5);
            mixedPlayer.setPos(8.5, 80, 8.5);
            ticks(nativePlayer, 3);
            ticks(mixedPlayer, 3);
            require(duration(nativePlayer) == 200 && duration(mixedPlayer) == 200, "Leaving water did not refresh");
            nativePlayer.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            mixedPlayer.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            ticks(nativePlayer, 205);
            ticks(mixedPlayer, 205);
            require(duration(nativePlayer) == 0 && duration(mixedPlayer) == 0, "Removing helmet kept refreshing effect");

            bridgeEnabled = false;
            var refused = actor(server, root);
            ticks(refused, 3);
            require(duration(refused) == 0, "Negative control unexpectedly inherited turtle identity");
            bridgeEnabled = true;
            ticks(refused, 2);
            require(duration(refused) == 200, "Bridge did not restore native effect");
        }
        var ordinary = actor(server, ProbeData.root(new ItemStack(Items.IRON_HELMET), new ItemStack(Items.GOLDEN_HELMET)));
        ticks(ordinary, 3);
        require(duration(ordinary) == 0, "Turtle effect leaked to an ordinary mixed helmet");
    }

    private static void enchantments(MinecraftServer server) {
        var normal = new ItemStack(Items.IRON_HELMET);
        var mixed = ProbeData.root(normal, new ItemStack(Items.GOLDEN_HELMET));
        var registry = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        for (var stack : List.of(normal, mixed)) {
            stack.enchant(registry.getOrThrow(Enchantments.RESPIRATION), 3);
            stack.enchant(registry.getOrThrow(Enchantments.AQUA_AFFINITY), 1);
        }
        var nativePlayer = actor(server, normal);
        var mixedPlayer = actor(server, mixed);
        ticks(nativePlayer, 3);
        ticks(mixedPlayer, 3);
        for (var attribute : List.of(Attributes.OXYGEN_BONUS, Attributes.SUBMERGED_MINING_SPEED)) {
            require(nativePlayer.getAttributeValue(attribute) == mixedPlayer.getAttributeValue(attribute),
                    "Native enchantment attribute differs on root: " + attribute);
        }
        require(mixedPlayer.getAttributeValue(Attributes.OXYGEN_BONUS) > 0, "Respiration positive control failed");
        require(mixedPlayer.getAttributeValue(Attributes.SUBMERGED_MINING_SPEED) > 0.2, "Aqua Affinity positive control failed");
    }

    @SuppressWarnings("deprecation")
    private static ServerPlayer actor(MinecraftServer server, ItemStack helmet) {
        var player = new ServerPlayer(server, server.overworld(), new GameProfile(UUID.randomUUID(), "helmet-probe"),
                ClientInformation.createDefault());
        new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false));
        player.setGameMode(GameType.SURVIVAL);
        player.setNoGravity(true);
        player.setPos(8.5, 80, 8.5);
        player.setItemSlot(EquipmentSlot.HEAD, helmet.copy());
        return player;
    }

    private static void ticks(ServerPlayer player, int count) {
        for (int tick = 0; tick < count; tick++) {
            player.setDeltaMovement(Vec3.ZERO);
            player.doTick();
        }
    }

    private static int duration(ServerPlayer player) {
        var effect = player.getEffect(MobEffects.WATER_BREATHING);
        return effect == null ? 0 : effect.getDuration();
    }
}
