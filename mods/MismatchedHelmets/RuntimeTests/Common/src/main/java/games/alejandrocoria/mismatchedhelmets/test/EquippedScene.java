package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRules;
import games.alejandrocoria.mismatchedthings.api.MismatchedWorkbench;
import games.alejandrocoria.mismatchedthings.api.WorkbenchInput;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.core.Rotations;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

final class EquippedScene extends Screen {
    private final boolean advancedNetherite = Boolean.getBoolean("helmets.test.advancednetherite");
    private final boolean betterEnd = Boolean.getBoolean("helmets.test.betterend");
    private final boolean createFly = Boolean.getBoolean("helmets.test.createfly");
    private final boolean rootsClassic = Boolean.getBoolean("helmets.test.rootsClassic");
    private final boolean oritech = Boolean.getBoolean("helmets.test.oritech");
    private final List<Example> examples;
    private int frames;

    EquippedScene(Minecraft client, SiblingEquipment siblings) {
        super(Component.literal("Equipped mixed helmets"));
        if (oritech) {
            examples = oritechExamples(client);
        } else if (rootsClassic) {
            examples = rootsExamples(client);
        } else if (betterEnd) {
            examples = crystaliteExamples(client);
        } else if (createFly) {
            var cardboard = trimmedCardboard(client);
            var iron = new ItemStack(Items.IRON_HELMET);
            examples = List.of(
                    new Example("Native Cardboard with trim", player(client, cardboard)),
                    new Example("Cardboard / Iron", player(client, mix(cardboard, iron))),
                    new Example("Iron / Cardboard", player(client, mix(iron, cardboard))));
        } else {
            examples = advancedNetherite ? advancedNetheriteExamples(client) : standardExamples(client);
        }
        for (var example : examples) {
            var state = example.state();
            state.legsEquipment = siblings.leggings();
            state.feetEquipment = siblings.boots();
        }
    }

    private static List<Example> oritechExamples(Minecraft client) {
        var exo = exoHelmet();
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        var stand = new ArmorStand(EntityType.ARMOR_STAND, client.level);
        stand.setHeadPose(new Rotations(16, 33, -6));
        stand.setItemSlot(EquipmentSlot.HEAD, mix(exo, exo));
        var otherWearer = (HumanoidRenderState) client.getEntityRenderDispatcher().extractEntity(stand, 1);

        return List.of(
                new Example("Native Exo", oritechPlayer(client, exo, 0, 0)),
                new Example("Exo / Gold", oritechPlayer(client, mix(exo, gold), 0, 0)),
                new Example("Gold / Exo (turned)", oritechPlayer(client, mix(gold, exo), 28, -17)),
                new Example("Exo / Exo (stand)", otherWearer),
                new Example("Complete Exo fallback", oritechPlayer(client, mix(exo, withoutAsset()), 0, 0)),
                new Example("Neutral fallback", oritechPlayer(client, mix(withoutAsset(), exo), 0, 0)));
    }

    static ItemStack exoHelmet() {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.parse("oritech:exo_helmet")).orElseThrow());
    }

    static HumanoidRenderState oritechPlayer(Minecraft client, ItemStack stack, float yaw, float pitch) {
        var player = client.player;
        var head = player.getItemBySlot(EquipmentSlot.HEAD);
        float oldHeadYaw = player.yHeadRotO;
        float headYaw = player.yHeadRot;
        float oldBodyYaw = player.yBodyRotO;
        float bodyYaw = player.yBodyRot;
        float oldPitch = player.xRotO;
        float currentPitch = player.getXRot();
        try {
            player.setItemSlot(EquipmentSlot.HEAD, stack);
            player.yBodyRot = player.yBodyRotO = 0;
            player.yHeadRot = player.yHeadRotO = yaw;
            player.xRotO = pitch;
            player.setXRot(pitch);
            return (HumanoidRenderState) client.getEntityRenderDispatcher().extractEntity(player, 1);
        } finally {
            player.setItemSlot(EquipmentSlot.HEAD, head);
            player.yHeadRotO = oldHeadYaw;
            player.yHeadRot = headYaw;
            player.yBodyRotO = oldBodyYaw;
            player.yBodyRot = bodyYaw;
            player.xRotO = oldPitch;
            player.setXRot(currentPitch);
        }
    }

    private static List<Example> rootsExamples(Minecraft client) {
        var hood = rootsHelmet("sylvan_hood");
        var mask = rootsHelmet("wildwood_mask");
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        hood.set(DataComponents.TRIM, dyedLeather(client).get(DataComponents.TRIM));
        var turned = player(client, mix(mask, hood));
        turned.yRot = -36;
        turned.xRot = 18;
        turned.headEquipment.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return List.of(
                new Example("Native Sylvan Hood", player(client, hood)),
                new Example("Sylvan / Gold", player(client, mix(hood, gold))),
                new Example("Gold / Sylvan", player(client, mix(gold, hood))),
                new Example("Native Wildwood Mask", player(client, mask)),
                new Example("Sylvan / Wildwood", player(client, mix(hood, mask))),
                new Example("Wildwood / Sylvan (turned)", turned));
    }

    private static ItemStack rootsHelmet(String path) {
        var id = Identifier.fromNamespaceAndPath("rootsclassic", path);
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(id).orElseThrow());
    }

    private static List<Example> standardExamples(Minecraft client) {
        var iron = new ItemStack(Items.IRON_HELMET);
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        var missing = withoutAsset();
        var dyed = mix(dyedLeather(client), gold);
        dyed.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);

        var swimming = player(client, mix(new ItemStack(Items.TURTLE_HELMET), iron));
        swimming.swimAmount = 1;
        swimming.isVisuallySwimming = true;
        swimming.xRot = -22;
        swimming.yRot = 30;
        var crouching = player(client, mix(gold, iron));
        crouching.isCrouching = true;
        crouching.yRot = -36;
        crouching.xRot = 18;
        var baby = new ZombieRenderState();
        baby.entityType = EntityType.ZOMBIE;
        baby.isBaby = true;
        baby.yRot = 30;
        baby.headEquipment = mix(iron, gold);

        return List.of(
                new Example("Iron / gold", player(client, mix(iron, gold))),
                new Example("Gold / iron", player(client, mix(gold, iron))),
                new Example("Dye / trim / foil", player(client, dyed)),
                new Example("Crouch + turn", crouching),
                new Example("Swimming", swimming),
                new Example("Baby zombie", baby),
                new Example("Small stand", stand(mix(iron, gold), true)),
                new Example("Left owner", stand(mix(gold, missing), false)),
                new Example("Neutral", stand(mix(missing, gold), false)));
    }

    private static List<Example> advancedNetheriteExamples(Minecraft client) {
        var diamond = trimmedAdvancedNetherite(client);
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        return List.of(
                new Example("Native Advanced Netherite", player(client, diamond)),
                new Example("Advanced Netherite / Gold", player(client, mix(diamond, gold))),
                new Example("Gold / Advanced Netherite", player(client, mix(gold, diamond))));
    }

    private static List<Example> crystaliteExamples(Minecraft client) {
        var crystalite = BetterEndChecks.item("crystalite_helmet");
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        var left = mix(crystalite, gold);
        var right = mix(gold, crystalite);
        var crouching = player(client, right);
        crouching.isCrouching = true;
        crouching.yRot = -38;
        crouching.xRot = 18;
        var swimming = player(client, left);
        swimming.swimAmount = 1;
        swimming.isVisuallySwimming = true;
        swimming.yRot = 24;
        swimming.xRot = -25;
        var decorated = mix(crystalite, dyedLeather(client));
        decorated.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return List.of(
                new Example("Native Crystalite", player(client, crystalite)),
                new Example("Crystalite / Gold", player(client, left)),
                new Example("Gold / Crystalite (crouch)", crouching),
                new Example("Crystalite / Gold (swim)", swimming),
                new Example("Double Crystalite (small stand)", stand(mix(crystalite, crystalite), true)),
                new Example("Crystalite / Dyed leather (trim + foil)", player(client, decorated)));
    }

    static ItemStack trimmedAdvancedNetherite(Minecraft client) {
        var diamond = AdvancedNetheriteChecks.helmet("diamond");
        var registries = client.level.registryAccess();
        diamond.set(DataComponents.TRIM, new ArmorTrim(
                registries.lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.AMETHYST),
                registries.lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.SENTRY)));
        return diamond;
    }

    static ItemStack trimmedCardboard(Minecraft client) {
        var id = Identifier.parse("create:cardboard_helmet");
        var cardboard = new ItemStack(BuiltInRegistries.ITEM.getOptional(id).orElseThrow());
        var registries = client.level.registryAccess();
        cardboard.set(DataComponents.TRIM, new ArmorTrim(
                registries.lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.AMETHYST),
                registries.lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.SENTRY)));
        return cardboard;
    }

    private static AvatarRenderState player(Minecraft client, ItemStack helmet) {
        var player = client.player;
        var original = player.getItemBySlot(EquipmentSlot.HEAD);
        var dispatcher = client.getEntityRenderDispatcher();
        try {
            player.setItemSlot(EquipmentSlot.HEAD, helmet);
            var state = (AvatarRenderState) dispatcher.extractEntity(player, 1);
            state.bodyRot = 0;
            state.yRot = 0;
            state.xRot = 0;
            return state;
        } finally {
            player.setItemSlot(EquipmentSlot.HEAD, original);
        }
    }

    private static ArmorStandRenderState stand(ItemStack helmet, boolean small) {
        var state = new ArmorStandRenderState();
        state.entityType = EntityType.ARMOR_STAND;
        state.headEquipment = helmet;
        state.headPose = new Rotations(16, 33, -6);
        state.bodyPose = new Rotations(-10, -13, 6);
        state.isSmall = small;
        state.isBaby = small;
        return state;
    }

    static ItemStack withoutAsset() {
        var stack = new ItemStack(Items.IRON_HELMET);
        stack.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).build());
        return stack;
    }

    static ItemStack dyedLeather(Minecraft client) {
        var leather = new ItemStack(Items.LEATHER_HELMET);
        leather.set(DataComponents.DYED_COLOR, new DyedItemColor(0x3366CC));
        var registries = client.level.registryAccess();
        leather.set(DataComponents.TRIM, new ArmorTrim(
                registries.lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.IRON),
                registries.lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.SENTRY)));
        return leather;
    }

    static ItemStack mix(ItemStack left, ItemStack right) {
        return MixedHelmetFactory.createPair(left, right, CompositionRules.defaults()).primary();
    }

    static SiblingEquipment siblings(MinecraftServer server) {
        return new SiblingEquipment(assemble(server, Items.DIAMOND_LEGGINGS, Items.LEATHER_LEGGINGS),
                assemble(server, Items.NETHERITE_BOOTS, Items.CHAINMAIL_BOOTS));
    }

    private static ItemStack assemble(MinecraftServer server, Item first, Item second) {
        var level = server.overworld();
        var input = new WorkbenchInput(new ItemStack(first), new ItemStack(second));
        var pair = level.recipeAccess().getRecipeFor(MismatchedWorkbench.recipeType(), input, level)
                .orElseThrow().value().assemblePair(input, level.registryAccess());
        StructureChecks.require(pair.isComplete(), "Sibling armor workbench recipe did not produce a pair");
        return pair.primary();
    }

    int frames() {
        return frames;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xFF20252C);
        int cellWidth = width / 3;
        boolean singleRow = advancedNetherite || createFly;
        int cellHeight = height / (betterEnd || rootsClassic || oritech ? 2 : singleRow ? 1 : 3);
        for (int index = 0; index < examples.size(); index++) {
            int x = index % 3 * cellWidth;
            int y = index / 3 * cellHeight;
            var example = examples.get(index);
            graphics.text(font, example.label(), x + 5, y + 5, 0xFFFFFFFF, false);
            if (singleRow || betterEnd || rootsClassic || oritech) {
                graphics.item(example.state().headEquipment, x + 6, y + 18);
            }
            graphics.entity(example.state(), Math.min(singleRow ? 85 : 55, (cellHeight - 14) / 2), new Vector3f(0, 1.1F, 0),
                    new Quaternionf().rotateZ((float) Math.PI), new Quaternionf(),
                    x + 4, y + 15, x + cellWidth - 4, y + cellHeight - 4);
        }
        frames++;
    }

    record SiblingEquipment(ItemStack leggings, ItemStack boots) {
    }

    private record Example(String label, HumanoidRenderState state) {
    }
}
