package games.alejandrocoria.helmetprobe.client;

import games.alejandrocoria.helmetprobe.ProbeData;
import games.alejandrocoria.mismatchedboots.composition.MixedBootsFactory;
import games.alejandrocoria.mismatchedleggings.composition.MixedLeggingsFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.core.Rotations;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ProbeScene extends Screen {
    public int frames;
    private final HumanoidRenderState[] states = new HumanoidRenderState[8];
    private static final String[] LABELS = {"Iron / gold", "Gold / iron", "Dye / trim / foil", "Turtle / iron",
            "Crouch + turn", "Baby zombie", "Posed stand", "Small stand"};

    public ProbeScene() {
        super(Component.literal("Helmet head-local spike"));
        boolean family = Boolean.getBoolean("helmet.probe.family");
        for (int index = 0; index < states.length; index++) {
            HumanoidRenderState state;
            if (index == 4 || index == 5) {
                var zombie = new ZombieRenderState();
                zombie.entityType = EntityType.ZOMBIE;
                zombie.isBaby = index == 5;
                zombie.isCrouching = index == 4;
                zombie.yRot = 35;
                zombie.xRot = -20;
                state = zombie;
            } else {
                var stand = new ArmorStandRenderState();
                stand.entityType = EntityType.ARMOR_STAND;
                if (index >= 6) {
                    stand.headPose = new Rotations(20, 35, -8);
                    stand.bodyPose = new Rotations(-10, -15, 7);
                }
                stand.isSmall = index == 7;
                stand.isBaby = index == 7;
                state = stand;
            }
            state.boundingBoxHeight = 1.9F;
            state.boundingBoxWidth = 0.6F;
            var first = new ItemStack(Items.IRON_HELMET);
            var second = new ItemStack(Items.GOLDEN_HELMET);
            if (index == 1) {
                first = new ItemStack(Items.GOLDEN_HELMET);
                second = new ItemStack(Items.IRON_HELMET);
            }
            if (index == 2) {
                first = new ItemStack(Items.LEATHER_HELMET);
                first.set(DataComponents.DYED_COLOR, new DyedItemColor(0x3366CC));
                var registries = Minecraft.getInstance().level.registryAccess();
                first.set(DataComponents.TRIM, new ArmorTrim(registries.lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.IRON),
                        registries.lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.SENTRY)));
            }
            if (index == 3) { first = new ItemStack(Items.TURTLE_HELMET); }
            state.headEquipment = ProbeData.root(first, second);
            state.headEquipment.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, index == 2);
            if (family) {
                state.legsEquipment = MixedLeggingsFactory.createPair(
                        new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.LEATHER_LEGGINGS)).primary();
                state.feetEquipment = MixedBootsFactory.createPair(
                        new ItemStack(Items.NETHERITE_BOOTS), new ItemStack(Items.CHAINMAIL_BOOTS)).primary();
            }
            state.ageInTicks = 30;
            states[index] = state;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xFF20252C);
        int cellWidth = width / 4;
        int cellHeight = height / 2;
        for (int index = 0; index < states.length; index++) {
            int x = index % 4 * cellWidth;
            int y = index / 4 * cellHeight;
            graphics.text(font, LABELS[index], x + 5, y + 5, 0xFFFFFFFF, false);
            var rotation = new Quaternionf().rotateZ((float) Math.PI);
            graphics.entity(states[index], Math.min(65, (cellHeight - 30) / 2), new Vector3f(0, 1.1F, 0),
                    rotation, new Quaternionf(), x + 4, y + 18, x + cellWidth - 4, y + cellHeight - 4);
        }
        frames++;
    }
}
