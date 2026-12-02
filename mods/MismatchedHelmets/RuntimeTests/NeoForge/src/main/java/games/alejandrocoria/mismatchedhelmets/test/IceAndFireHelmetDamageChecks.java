package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class IceAndFireHelmetDamageChecks {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static LivingEntity observed;
    private static float before;
    private static float after;
    private static int hits;

    private IceAndFireHelmetDamageChecks() {
    }

    static void verify(MinecraftServer server) {
        try {
            checkDamage(server);
            Files.writeString(Path.of("ice-and-fire-helmet-damage.txt"), "Ice and Fire native damage cases passed: " + hits + "\n");
        } catch (Exception error) {
            throw new IllegalStateException("Ice and Fire helmet damage checks failed", error);
        }
    }

    private static void checkDamage(MinecraftServer server) throws ReflectiveOperationException {
        boolean family = ModList.get().isLoaded("mismatchedboots") && ModList.get().isLoaded("mismatchedleggings");
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LivingDamageEvent.Pre event) -> {
            if (event.getEntity() == observed) { before = event.getNewDamage(); }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDamageEvent.Pre event) -> {
            if (event.getEntity() == observed) { after = event.getNewDamage(); }
        });
        for (String element : List.of("dragon_fire", "dragon_ice", "dragon_lightning")) {
            var source = damage(server, element);
            hit(server, source, .9F, item("armor_red_helmet"));
            for (var root : pair(server, item("armor_red_helmet"), item("dragonsteel_ice_helmet"))) {
                hit(server, source, .9F, root);
            }
            if (family) {
                var legs = mixed(server, "armor_red_leggings", new ItemStack(Items.IRON_LEGGINGS));
                var feet = mixed(server, "dragonsteel_fire_boots", new ItemStack(Items.IRON_BOOTS));
                var head = mixed(server, "armor_red_helmet", new ItemStack(Items.IRON_HELMET));
                hit(server, source, .6F, head, ItemStack.EMPTY, legs, feet);
                hit(server, source, .6F, item("armor_red_helmet"), ItemStack.EMPTY, legs, feet);
                hit(server, source, .7F, ItemStack.EMPTY, ItemStack.EMPTY, legs, feet);
            }
        }
        var arrow = new DamageSource(server.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.ARROW));
        for (var head : pair(server, item("forest_troll_leather_helmet"), item("armor_red_helmet"))) {
            hit(server, arrow, .9F, head);
            if (family) {
                hit(server, arrow, .6F, head, ItemStack.EMPTY,
                        mixed(server, "frost_troll_leather_leggings", new ItemStack(Items.IRON_LEGGINGS)),
                        mixed(server, "mountain_troll_leather_boots", new ItemStack(Items.IRON_BOOTS)));
            }
        }
        var lightning = server.overworld().damageSources().lightningBolt();
        var legs = family ? mixed(server, "dragonsteel_lightning_leggings", new ItemStack(Items.IRON_LEGGINGS))
                : item("dragonsteel_lightning_leggings");
        var feet = family ? mixed(server, "dragonsteel_lightning_boots", new ItemStack(Items.IRON_BOOTS))
                : item("dragonsteel_lightning_boots");
        var chest = item("dragonsteel_lightning_chestplate");
        hit(server, lightning, 0, item("dragonsteel_lightning_helmet"), chest, legs, feet);
        for (var head : pair(server, item("dragonsteel_lightning_helmet"), new ItemStack(Items.IRON_HELMET))) {
            hit(server, lightning, 0, head, chest, legs, feet);
            hit(server, lightning, 1, head, ItemStack.EMPTY, legs, feet);
            hit(server, lightning, 1, head);
        }
        hit(server, lightning, 1, mixed(server, "dragonsteel_ice_helmet", new ItemStack(Items.IRON_HELMET)), chest, legs, feet);

        var dragon = damage(server, "dragon_fire");
        var scale = option("dragonScaleBreathReduction");
        var steel = option("dragonSteelBreathReduction");
        var troll = option("trollProjectileReduction");
        var read = scale.getClass().getMethod("getValue");
        var write = scale.getClass().getMethod("setValue", Object.class);
        Object priorScale = read.invoke(scale);
        Object priorSteel = read.invoke(steel);
        Object priorTroll = read.invoke(troll);
        var hybrid = mixed(server, "armor_red_helmet", item("dragonsteel_ice_helmet"));
        var scaleOnly = mixed(server, "armor_red_helmet", new ItemStack(Items.IRON_HELMET));
        var steelOnly = mixed(server, "dragonsteel_ice_helmet", new ItemStack(Items.IRON_HELMET));
        try {
            for (int bits = 0; bits < 4; bits++) {
                boolean scaleEnabled = (bits & 1) != 0;
                boolean steelEnabled = (bits & 2) != 0;
                write.invoke(scale, scaleEnabled);
                write.invoke(steel, steelEnabled);
                hit(server, dragon, scaleEnabled || steelEnabled ? .9F : 1F, hybrid);
                hit(server, dragon, scaleEnabled ? .9F : 1F, scaleOnly);
                hit(server, dragon, steelEnabled ? .9F : 1F, steelOnly);
            }
            write.invoke(troll, false);
            hit(server, arrow, 1F, mixed(server, "forest_troll_leather_helmet", new ItemStack(Items.IRON_HELMET)));
        } finally {
            write.invoke(scale, priorScale);
            write.invoke(steel, priorSteel);
            write.invoke(troll, priorTroll);
        }
        var invalid = hybrid.copy();
        invalid.remove(DataComponents.EQUIPPABLE);
        hit(server, dragon, 1F, invalid);
    }

    private static void hit(MinecraftServer server, DamageSource source, float expected, ItemStack... armor) {
        var level = server.overworld();
        observed = EntityType.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        require(observed != null, "Missing damage subject");
        for (int index = 0; index < armor.length; index++) { observed.setItemSlot(SLOTS[index], armor[index].copy()); }
        before = after = -1;
        float health = observed.getHealth();
        try {
            observed.hurtServer(level, source, 10);
            require(before > 0 && Math.abs(after - before * expected) < .0001F
                            && Math.abs(health - observed.getHealth() - after) < .0001F,
                    "Damage mismatch for " + source + ", expected=" + expected + ", before=" + before + ", after=" + after);
        } finally { observed = null; }
        hits++;
    }

    private static DamageSource damage(MinecraftServer server, String path) {
        return new DamageSource(server.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE)
                .getOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.parse("iceandfire:" + path))));
    }

    private static Object option(String field) throws ReflectiveOperationException {
        var type = Class.forName("com.iafenvoy.iceandfire.config.IafCommonConfig");
        var armors = type.getField("armors").get(type.getField("INSTANCE").get(null));
        return armors.getClass().getField(field).get(armors);
    }

    private static ItemStack mixed(MinecraftServer server, String first, ItemStack partner) {
        return pair(server, item(first), partner).getFirst();
    }

    private static List<ItemStack> pair(MinecraftServer server, ItemStack first, ItemStack second) {
        var input = new WorkbenchInput(first, second);
        var level = server.overworld();
        var recipe = level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input, level).orElseThrow();
        var pair = recipe.value().assemblePair(input, level.registryAccess());
        require(pair.isComplete(), "Workbench refused " + first + "/" + second);
        return List.of(pair.primary(), pair.inverse());
    }

    private static ItemStack item(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.parse("iceandfire:" + name)).orElseThrow());
    }
}
