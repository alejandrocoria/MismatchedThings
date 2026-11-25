package games.alejandrocoria.mismatchedhelmets.test;

import com.mojang.authlib.GameProfile;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRules;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedhelmets.test.mixin.ArmorWearInvoker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class VanillaHelmetChecks {
    private VanillaHelmetChecks() {
    }

    static void verify(MinecraftServer server) {
        var iron = new ItemStack(Items.IRON_HELMET);
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        var leather = new ItemStack(Items.LEATHER_HELMET);
        var turtle = new ItemStack(Items.TURTLE_HELMET);
        for (ItemStack root : mix(iron, gold)) {
            var player = actor(server, root);
            require(PiglinAi.isWearingSafeArmor(player) && player.canFreeze(),
                    "Either gold source should make the helmet piglin-safe");
            require(!root.is(ItemTags.PIGLIN_LOVED), "Gold's barter/admiration tag leaked into the root");
            enchantments(server, iron.copy(), root, player);
        }
        for (ItemStack root : mix(iron, leather)) {
            var player = actor(server, root);
            require(!player.canFreeze() && !PiglinAi.isWearingSafeArmor(player),
                    "Either leather source should protect from freezing");
        }

        var ordinary = actor(server, mix(iron, iron).getFirst());
        ticks(ordinary, 3);
        require(ordinary.canFreeze() && !PiglinAi.isWearingSafeArmor(ordinary) && duration(ordinary) == 0,
                "An ordinary mixed helmet acquired a source-specific behavior");
        turtle(server, turtle, mix(turtle, iron));
    }

    private static void enchantments(MinecraftServer server, ItemStack nativeHelmet, ItemStack root,
                                     ServerPlayer player) {
        var enchantments = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        require(root.isEnchantable() && !root.is(ItemTags.HEAD_ARMOR) && !root.is(ItemTags.TRIMMABLE_ARMOR),
                "The root should take helmet enchantments without being advertised as a native trim input");
        enchantments.listElements().forEach(holder -> {
            var enchantment = holder.value();
            require(enchantment.canEnchant(root) == enchantment.canEnchant(nativeHelmet)
                            && enchantment.isPrimaryItem(root) == enchantment.isPrimaryItem(nativeHelmet),
                    "Native helmet enchantment classification differs: " + holder.key().identifier());
        });

        var sourceData = MixedHelmetStructure.validData(root).orElseThrow();
        var nativePlayer = actor(server, nativeHelmet);
        var protection = enchantments.getOrThrow(Enchantments.PROTECTION);
        for (ItemStack stack : List.of(nativeHelmet, root)) {
            stack.enchant(protection, 4);
            stack.enchant(enchantments.getOrThrow(Enchantments.RESPIRATION), 3);
            stack.enchant(enchantments.getOrThrow(Enchantments.AQUA_AFFINITY), 1);
        }
        ticks(nativePlayer, 3);
        ticks(player, 3);

        var genericDamage = player.damageSources().generic();
        float protectionValue = EnchantmentHelper.getDamageProtection(server.overworld(), player, genericDamage);
        require(protectionValue > 0 && protectionValue == EnchantmentHelper.getDamageProtection(
                server.overworld(), nativePlayer, genericDamage), "Root Protection did not use native damage reduction");
        require(player.getAttributeValue(Attributes.OXYGEN_BONUS) > 0
                        && player.getAttributeValue(Attributes.OXYGEN_BONUS) == nativePlayer.getAttributeValue(Attributes.OXYGEN_BONUS),
                "Root Respiration did not use the native oxygen bonus");
        require(player.getAttributeValue(Attributes.SUBMERGED_MINING_SPEED) > 0.2
                        && player.getAttributeValue(Attributes.SUBMERGED_MINING_SPEED)
                        == nativePlayer.getAttributeValue(Attributes.SUBMERGED_MINING_SPEED),
                "Root Aqua Affinity did not use the native submerged mining modifier");

        ((ArmorWearInvoker) player).helmets$hurtArmor(genericDamage, 8);
        require(root.getDamageValue() == 2, "Native combat wear did not reach the root");
        var unbreaking = enchantments.getOrThrow(Enchantments.UNBREAKING);
        for (var wearer : List.of(nativePlayer, player)) {
            var stack = wearer.getItemBySlot(EquipmentSlot.HEAD);
            stack.enchant(unbreaking, 3);
            stack.setDamageValue(0);
            server.overworld().getRandom().setSeed(123456);
            stack.hurtAndBreak(25, wearer, EquipmentSlot.HEAD);
        }
        require(root.getDamageValue() < 25 && root.getDamageValue() == nativeHelmet.getDamageValue(),
                "Root Unbreaking did not use the native armor rules");

        root.enchant(enchantments.getOrThrow(Enchantments.MENDING), 1);
        root.setDamageValue(20);
        new ExperienceOrb(server.overworld(), 8.5, 80, 8.5, 5).playerTouch(player);
        require(root.getDamageValue() == 10 && MixedHelmetStructure.validData(root).orElseThrow().equals(sourceData),
                "Native Mending did not repair only the live root");
    }

    private static void turtle(MinecraftServer server, ItemStack turtle, List<ItemStack> roots) {
        var level = server.overworld();
        level.getChunk(0, 0);
        for (BlockPos pos : BlockPos.betweenClosed(0, 79, 0, 4, 84, 4)) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
        }

        for (ItemStack root : roots) {
            var nativePlayer = actor(server, turtle.copy());
            var mixedPlayer = actor(server, root);
            for (var wearer : List.of(nativePlayer, mixedPlayer)) {
                ticks(wearer, 3);
                require(duration(wearer) == 200, "Turtle dry refresh differs from native");
                wearer.setPos(2.5, 80, 2.5);
                ticks(wearer, 25);
                require(wearer.isEyeInFluid(FluidTags.WATER), "Turtle timing fixture was not submerged");
            }
            require(duration(mixedPlayer) == duration(nativePlayer) && duration(mixedPlayer) > 0 && duration(mixedPlayer) < 200,
                    "Turtle underwater countdown differs from native");

            for (var wearer : List.of(nativePlayer, mixedPlayer)) {
                wearer.setPos(8.5, 80, 8.5);
                ticks(wearer, 3);
                require(duration(wearer) == 200, "Surfacing did not refresh turtle breathing");
                wearer.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                ticks(wearer, 205);
                require(duration(wearer) == 0, "The effect did not expire after removing the helmet");
            }

            mixedPlayer.setItemSlot(EquipmentSlot.MAINHAND, root);
            ticks(mixedPlayer, 3);
            require(duration(mixedPlayer) == 0, "A mixed turtle helmet refreshed breathing from the hand");
        }
    }

    private static List<ItemStack> mix(ItemStack first, ItemStack second) {
        var pair = MixedHelmetFactory.createPair(first, second, CompositionRules.defaults());
        return List.of(pair.primary(), pair.inverse());
    }

    private static ServerPlayer actor(MinecraftServer server, ItemStack helmet) {
        var player = new ServerPlayer(server, server.overworld(), new GameProfile(UUID.randomUUID(), "HelmetCheck"),
                ClientInformation.createDefault());
        new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false));
        player.setGameMode(GameType.SURVIVAL);
        player.setNoGravity(true);
        player.setPos(8.5, 80, 8.5);
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        return player;
    }

    @SuppressWarnings("deprecation")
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
