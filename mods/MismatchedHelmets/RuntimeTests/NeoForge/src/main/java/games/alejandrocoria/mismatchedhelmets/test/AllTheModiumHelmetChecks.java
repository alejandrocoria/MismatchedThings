package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class AllTheModiumHelmetChecks {
    private static int calls;
    private static ItemStack observed;

    private AllTheModiumHelmetChecks() {
    }

    public static void observe(ItemStack stack) {
        calls++;
        observed = stack;
    }

    static void verify(MinecraftServer server) {
        var level = server.overworld();
        level.getChunk(0, 0);
        for (BlockPos pos : BlockPos.betweenClosed(0, 79, 0, 4, 84, 4)) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
        }
        var iron = new ItemStack(Items.IRON_HELMET);
        ItemStack previous = new ItemStack(Items.NETHERITE_HELMET);
        for (String tier : List.of("allthemodium", "vibranium", "unobtainium")) {
            var head = item(tier + "_helmet");
            var roots = pair(server, head, iron);
            check(server, head, EquipmentSlot.HEAD, true, tier + " native");
            for (int side = 0; side < roots.size(); side++) {
                var root = roots.get(side);
                check(server, root, EquipmentSlot.HEAD, true, tier + " mixed " + side);
                require(!root.has(DataComponents.UNBREAKABLE) && root.canBeHurtBy(level.damageSources().lava()),
                        "Mixed component policies differed from same/intersection");
            }
            var doubleNative = pair(server, head, head).getFirst();
            require(doubleNative.has(DataComponents.UNBREAKABLE) && !doubleNative.canBeHurtBy(level.damageSources().lava()),
                    "Two qualifying heads lost their shared item properties");
            check(server, doubleNative, EquipmentSlot.HEAD, true, tier + " double source");
            check(server, roots.getFirst(), EquipmentSlot.MAINHAND, false, tier + " held");
            require(head.is(ItemTags.TRIMMABLE_ARMOR), "The native helmet is not trimmable: " + head);
            for (var root : pair(server, previous, iron)) {
                var upgraded = upgrade(server, root, tier);
                var data = MixedHelmetStructure.validData(upgraded).orElseThrow();
                require(data.left().source().is(head.getItem()) && data.right().source().is(iron.getItem())
                                || data.right().source().is(head.getItem()) && data.left().source().is(iron.getItem()),
                        "Paid smithing transformed the wrong source for " + tier);
            }
            previous = head;
        }
        check(server, iron, EquipmentSlot.HEAD, false, "ordinary iron");
        var invalid = pair(server, previous, iron).getFirst();
        invalid.remove(DataComponents.EQUIPPABLE);
        check(server, invalid, EquipmentSlot.HEAD, false, "malformed mixed root");
        verifySiblingDamage(server, iron);
    }

    @SuppressWarnings("deprecation")
    private static void check(MinecraftServer server, ItemStack stack, EquipmentSlot slot, boolean expected, String label) {
        var player = RepairFixtures.player(server);
        player.setNoGravity(true);
        player.setItemSlot(slot, stack);
        player.setPos(2.5, 80, 2.5);
        var before = stack.copy();
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100));
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100));
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100));
        for (int tick : List.of(19, 20)) {
            player.tickCount = tick;
            player.setAirSupply(100);
            player.setDeltaMovement(Vec3.ZERO);
            calls = 0;
            observed = null;
            player.doTick();
            require(player.isEyeInFluid(FluidTags.WATER), "Fixture not in water for " + label);
            require((player.getAirSupply() == player.getMaxAirSupply()) == expected, "Wrong air at tick " + tick + " for " + label);
            require(calls == (expected ? 1 : 0) && (!expected || observed == stack), "Wrong native call count or identity for " + label);
            boolean cleared = expected && tick == 20;
            require(player.hasEffect(MobEffects.BLINDNESS) != cleared && player.hasEffect(MobEffects.DARKNESS) != cleared
                            && player.hasEffect(MobEffects.SLOW_FALLING), "Wrong status effect cadence for " + label);
        }
        require(ItemStack.matches(stack, before), "Tick mutated the armor for " + label);
        require(PiglinAi.isWearingSafeArmor(player) == expected, "Wrong piglin result for " + label);
        var damage = player.damageSources();
        player.setAirSupply(40);
        require(NeoForge.EVENT_BUS.post(new EntityInvulnerabilityCheckEvent(player, damage.drown(), false)).isInvulnerable() == expected
                        && (player.getAirSupply() == player.getMaxAirSupply()) == expected, "Wrong drowning result for " + label);
        require(NeoForge.EVENT_BUS.post(new EntityInvulnerabilityCheckEvent(player, damage.flyIntoWall(), false)).isInvulnerable() == expected,
                "Wrong fly-into-wall result for " + label);
        require(!NeoForge.EVENT_BUS.post(new EntityInvulnerabilityCheckEvent(player, damage.lava(), false)).isInvulnerable(),
                "HEAD granted another slot's fire protection for " + label);
    }

    private static ItemStack upgrade(MinecraftServer server, ItemStack base, String tier) {
        var player = RepairFixtures.player(server);
        var menu = new SmithingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
        menu.getSlot(0).set(item(tier + "_upgrade_smithing_template").copyWithCount(2));
        menu.getSlot(1).set(base);
        menu.getSlot(2).set(item(tier + "_ingot").copyWithCount(2));
        menu.createResult();
        var result = menu.getSlot(3).safeTake(1, 1, player);
        require(!result.isEmpty() && menu.getSlot(1).getItem().isEmpty()
                        && menu.getSlot(0).getItem().getCount() == 1 && menu.getSlot(2).getItem().getCount() == 1,
                "Wrong payment for the native smithing upgrade to " + tier);
        return result;
    }

    private static void verifySiblingDamage(MinecraftServer server, ItemStack iron) {
        var player = RepairFixtures.player(server);
        player.setItemSlot(EquipmentSlot.HEAD, pair(server, item("allthemodium_helmet"), iron).getFirst());
        player.setItemSlot(EquipmentSlot.LEGS, pair(server, item("allthemodium_leggings"), new ItemStack(Items.IRON_LEGGINGS)).getLast());
        player.setItemSlot(EquipmentSlot.FEET, pair(server, item("allthemodium_boots"), new ItemStack(Items.IRON_BOOTS)).getLast());
        var damage = player.damageSources();
        player.setAirSupply(40);
        player.setRemainingFireTicks(80);
        require(NeoForge.EVENT_BUS.post(new EntityInvulnerabilityCheckEvent(player, damage.drown(), false)).isInvulnerable()
                        && player.getAirSupply() == player.getMaxAirSupply(), "HEAD lost drowning protection alongside siblings");
        require(NeoForge.EVENT_BUS.post(new EntityInvulnerabilityCheckEvent(player, damage.flyIntoWall(), false)).isInvulnerable(),
                "HEAD lost collision protection alongside siblings");
        require(NeoForge.EVENT_BUS.post(new EntityInvulnerabilityCheckEvent(player, damage.lava(), false)).isInvulnerable()
                        && player.getRemainingFireTicks() == 0, "FEET lost fire protection alongside Helmets");
        require(NeoForge.EVENT_BUS.post(new LivingFallEvent(player, 9, 1)).isCanceled(),
                "FEET lost fall protection alongside Helmets");

        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        require(!NeoForge.EVENT_BUS.post(new EntityInvulnerabilityCheckEvent(player, damage.drown(), false)).isInvulnerable(),
                "Sibling stacks supplied the helmet's protection");
        require(NeoForge.EVENT_BUS.post(new EntityInvulnerabilityCheckEvent(player, damage.lava(), false)).isInvulnerable(),
                "Boots depended on a mixed helmet");
    }

    private static List<ItemStack> pair(MinecraftServer server, ItemStack first, ItemStack second) {
        var level = server.overworld();
        var input = new WorkbenchInput(first, second);
        var recipe = level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input, level).orElseThrow();
        var pair = recipe.value().assemblePair(input, level.registryAccess());
        require(pair.isComplete(), "Incomplete workbench pair for " + first);
        return List.of(pair.primary(), pair.inverse());
    }

    static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("allthemodium", path)).orElseThrow());
    }
}
