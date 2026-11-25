package games.alejandrocoria.mismatchedhelmets.test;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

final class ItemScene extends Screen {
    private final List<Sample> samples;
    private final ArmorStandRenderState stand = new ArmorStandRenderState();
    private final ItemEntityRenderState drop = new ItemEntityRenderState();
    private final ItemFrameRenderState frame = new ItemFrameRenderState();
    private int frames;

    ItemScene(Minecraft client, ItemStack cube) {
        super(Component.literal("Mixed helmet item models"));
        var iron = new ItemStack(Items.IRON_HELMET);
        var gold = new ItemStack(Items.GOLDEN_HELMET);
        var styled = EquippedScene.mix(EquippedScene.dyedLeather(client), gold);
        styled.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        samples = List.of(new Sample("Iron / gold", EquippedScene.mix(iron, gold)),
                new Sample("Gold / iron", EquippedScene.mix(gold, iron)),
                new Sample("Dye / trim / foil", styled), new Sample("Cuboid", cube),
                new Sample("Special / gold", EquippedScene.mix(ItemChecks.special(), gold)),
                new Sample("Gold / special", EquippedScene.mix(gold, ItemChecks.special())),
                new Sample("Empty source", EquippedScene.mix(ItemChecks.model("empty"), gold)),
                new Sample("Bare", ItemChecks.bare()));

        stand.entityType = EntityType.ARMOR_STAND;
        stand.showArms = true;
        stand.boundingBoxHeight = 1.9F;
        stand.boundingBoxWidth = 0.6F;
        stand.rightHandItemStack = cube;
        stand.leftHandItemStack = cube;
        resolve(stand.rightHandItemState, cube, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, client);
        resolve(stand.leftHandItemState, cube, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, client);
        drop.entityType = EntityType.ITEM;
        drop.count = 1;
        drop.ageInTicks = 30;
        resolve(drop.item, cube, ItemDisplayContext.GROUND, client);
        frame.entityType = EntityType.ITEM_FRAME;
        resolve(frame.item, cube, ItemDisplayContext.FIXED, client);
    }

    int frames() {
        return frames;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        graphics.fill(0, 0, width, height, 0xFF20252C);
        int cellWidth = width / 4;
        for (int index = 0; index < samples.size(); index++) {
            var sample = samples.get(index);
            int x = index % 4 * cellWidth;
            int y = index / 4 * 61;
            graphics.text(font, sample.label(), x + 8, y + 7, 0xFFFFFFFF, false);
            graphics.pose().pushMatrix();
            graphics.pose().translate(x + 10, y + 20).scale(2);
            graphics.item(sample.stack(), 0, 0);
            graphics.pose().popMatrix();
        }

        int entityWidth = width / 3;
        var rotation = new Quaternionf().rotateZ((float) Math.PI);
        graphics.entity(stand, 39, new Vector3f(0, 1, 0), rotation, new Quaternionf(),
                4, 135, entityWidth - 4, height - 4);
        graphics.entity(drop, 75, new Vector3f(), rotation, new Quaternionf(),
                entityWidth + 4, 135, entityWidth * 2 - 4, height - 4);
        graphics.entity(frame, 75, new Vector3f(), rotation, new Quaternionf(),
                entityWidth * 2 + 4, 135, width - 4, height - 4);
        frames++;
    }

    private static void resolve(ItemStackRenderState output, ItemStack stack, ItemDisplayContext context, Minecraft client) {
        client.getItemModelResolver().updateForTopItem(output, stack, context, client.level, client.player, 0);
    }

    private record Sample(String label, ItemStack stack) {
    }
}
