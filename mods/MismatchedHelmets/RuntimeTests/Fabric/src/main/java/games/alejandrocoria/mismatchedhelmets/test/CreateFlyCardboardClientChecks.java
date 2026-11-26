package games.alejandrocoria.mismatchedhelmets.test;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.content.equipment.armor.CardboardArmorHandlerClient;
import com.zurrtum.create.client.content.equipment.armor.CardboardArmorStealthOverlay;
import com.zurrtum.create.client.content.equipment.armor.CardboardRenderState;
import com.zurrtum.create.client.foundation.item.TooltipModifier;
import com.zurrtum.create.client.infrastructure.config.AllConfigs;
import games.alejandrocoria.mismatchedthings.api.tooltip.TooltipSeparator;
import net.minecraft.ChatFormatting;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class CreateFlyCardboardClientChecks {
    private static final Identifier PACKAGE_BLUR = Identifier.parse("create:textures/misc/package_blur.png");
    public static Boolean shiftDown;
    private static List<CameraOverlay> recordedOverlays;

    private CreateFlyCardboardClientChecks() {
    }

    static void verify(Minecraft client) {
        var nativeStack = EquippedScene.trimmedCardboard(client);
        var iron = new ItemStack(Items.IRON_HELMET);
        var roots = List.of(EquippedScene.mix(nativeStack, iron), EquippedScene.mix(iron, nativeStack));
        presentation(client, nativeStack, roots);
        tooltips(client, nativeStack, iron, roots);
        cameraOverlay(client, nativeStack, roots);
    }

    private static void tooltips(Minecraft client, ItemStack nativeStack, ItemStack iron, List<ItemStack> roots) {
        var config = AllConfigs.client().tooltips;
        boolean priorConfig = config.get();
        try {
            config.set(true);
            shiftDown = false;
            var collapsed = nativeDescription(client, nativeStack);
            shiftDown = true;
            var expanded = nativeDescription(client, nativeStack);
            require(!collapsed.equals(expanded), "Create's Cardboard tooltip did not respond to Shift");
            for (boolean shifted : List.of(false, true)) {
                shiftDown = shifted;
                var expected = shifted ? expanded : collapsed;
                for (boolean enabled : List.of(true, false, true)) {
                    config.set(enabled);
                    require((Collections.indexOfSubList(tooltip(client, nativeStack, TooltipFlag.NORMAL), expected) >= 0) == enabled,
                            "The native reference did not follow the tooltip config");
                    for (int side = 0; side < roots.size(); side++) {
                        for (var flag : List.of(TooltipFlag.NORMAL, TooltipFlag.ADVANCED)) {
                            verifyDescription(tooltip(client, roots.get(side), flag), expected, side, flag.isAdvanced(), enabled);
                        }
                    }
                }
            }
            var hidden = nativeStack.copy();
            hidden.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, TooltipDisplay.DEFAULT.hiddenComponents()));
            require(Collections.indexOfSubList(tooltip(client, EquippedScene.mix(hidden, iron), TooltipFlag.NORMAL), expanded) < 0,
                    "A hidden Cardboard source leaked the native description");
        } finally {
            config.set(priorConfig);
            shiftDown = null;
        }
    }

    private static void verifyDescription(List<Component> lines, List<Component> expected, int side, boolean advanced,
                                          boolean enabled) {
        int start = Collections.indexOfSubList(lines, expected);
        if (!enabled) {
            require(start == -1, "A mixed helmet ignored Create's disabled tooltip option");
            return;
        }
        int firstDivider = lines.indexOf(TooltipSeparator.INSTANCE);
        int secondDivider = lines.lastIndexOf(TooltipSeparator.INSTANCE);
        require(start > 0 && firstDivider >= 0 && secondDivider > firstDivider
                        && (side == 0 ? start + expected.size() <= firstDivider
                                      : start > firstDivider && start + expected.size() <= secondDivider)
                        && start == Collections.lastIndexOfSubList(lines, expected),
                "The native description was duplicated or moved outside the Cardboard source");
        if (advanced) {
            var id = Component.literal("create:cardboard_helmet").withStyle(ChatFormatting.DARK_GRAY);
            require(lines.get(start - 1).equals(id), "The source ID no longer precedes the Create description");
        }
    }

    private static List<Component> nativeDescription(Minecraft client, ItemStack stack) {
        var modifier = TooltipModifier.REGISTRY.get(stack.getItem());
        require(modifier != null, "Native Cardboard did not register a tooltip modifier");
        List<Component> lines = new ArrayList<>();
        lines.add(Component.empty());
        modifier.modify(lines, client.player);
        require(lines.size() > 1, "Native Cardboard provided no tooltip lines");
        return List.copyOf(lines.subList(1, lines.size()));
    }

    private static List<Component> tooltip(Minecraft client, ItemStack stack, TooltipFlag flag) {
        return stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, flag);
    }

    private static void presentation(Minecraft client, ItemStack nativeStack, List<ItemStack> roots) {
        try {
            var renderer = EquippedChecks.equipmentRenderer(client);
            var rig = new HumanoidModel<HumanoidRenderState>(client.getEntityModels().bakeLayer(ModelLayers.PLAYER_ARMOR.head()));
            var reference = EquippedChecks.nativeDraws(renderer, rig, nativeStack).nodes;
            require(reference.size() == 2 && reference.getLast().sprite() != null, "Native Cardboard trim control is missing");
            for (int side = 0; side < roots.size(); side++) {
                var root = roots.get(side);
                var passes = EquippedChecks.render(renderer, rig, rig, new HumanoidRenderState(), new PoseStack(), root).nodes;
                require(passes.size() == 3 && passes.get(side).type() == reference.getFirst().type()
                                && passes.get(side + 1).sprite() == reference.getLast().sprite(),
                        "Mixed Cardboard lost its native material or trim");
                verifyBox(client, root);
            }
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not verify the Create Fly presentation", failure);
        }
    }

    public static void recordCameraOverlay(Identifier texture, float opacity) {
        if (recordedOverlays != null) {
            recordedOverlays.add(new CameraOverlay(texture, opacity));
        }
    }

    private static void cameraOverlay(Minecraft client, ItemStack nativeStack, List<ItemStack> roots) {
        var player = client.player;
        var slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND);
        var previousEquipment = slots.stream().map(player::getItemBySlot).toList();
        var camera = client.options.getCameraType();
        var pose = player.getPose();
        try {
            var extract = Gui.class.getDeclaredMethod("extractCameraOverlays", GuiGraphicsExtractor.class, DeltaTracker.class);
            extract.setAccessible(true);
            client.options.setCameraType(CameraType.FIRST_PERSON);
            player.setPose(Pose.STANDING);
            player.setItemSlot(EquipmentSlot.HEAD, nativeStack);
            advanceCardboardFade(client, 32);
            float idleOpacity = extractCardboardOpacity(client, extract);
            require(idleOpacity < 0.01F, "The native Cardboard overlay stayed visible while standing");

            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AllItems.CARDBOARD_CHESTPLATE));
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(AllItems.CARDBOARD_LEGGINGS));
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(AllItems.CARDBOARD_BOOTS));
            player.setPose(Pose.CROUCHING);
            advanceCardboardFade(client, 6);
            float nativeOpacity = extractCardboardOpacity(client, extract);
            require(nativeOpacity > idleOpacity && nativeOpacity < 1, "The native disguise did not fade in");

            var doubleCardboard = EquippedScene.mix(nativeStack, nativeStack);
            for (var root : List.of(roots.getFirst(), roots.getLast(), doubleCardboard)) {
                var original = root.copy();
                require(root.get(DataComponents.EQUIPPABLE).cameraOverlay().isEmpty(), "Mixed helmet saved a camera overlay");
                player.setItemSlot(EquipmentSlot.HEAD, root);
                require(extractCardboardOpacity(client, extract) == nativeOpacity,
                        "The mixed helmet changed the opacity of the native Cardboard overlay");
                require(ItemStack.matches(root, original), "The camera overlay changed the equipped stack");
            }

            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            advanceCardboardFade(client, 6);
            float faded = extractCardboardOpacity(client, extract);
            require(faded < nativeOpacity && faded > idleOpacity, "The mixed Cardboard overlay did not fade out");

            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            require(cardboardOverlays(client, extract).isEmpty(), "Cardboard drew an overlay in third person");
            client.options.setCameraType(CameraType.FIRST_PERSON);
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.MAINHAND, roots.getFirst());
            require(cardboardOverlays(client, extract).isEmpty(), "A held helmet drew the Cardboard overlay");

            var malformed = roots.getFirst().copy();
            malformed.set(DataComponents.ITEM_MODEL, Identifier.withDefaultNamespace("iron_helmet"));
            player.setItemSlot(EquipmentSlot.HEAD, malformed);
            require(cardboardOverlays(client, extract).isEmpty(), "A malformed helmet drew the Cardboard overlay");

            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CARVED_PUMPKIN));
            var pumpkin = new CameraOverlay(Identifier.withDefaultNamespace("textures/misc/pumpkinblur.png"), 1);
            var pumpkinOverlays = extractCameraOverlays(client, extract);
            require(pumpkinOverlays.contains(pumpkin) && pumpkinOverlays.stream().noneMatch(overlay -> overlay.texture().equals(PACKAGE_BLUR)),
                    "The vanilla pumpkin overlay changed");
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not verify the Create Fly camera overlay", failure);
        } finally {
            for (int index = 0; index < slots.size(); index++) {
                player.setItemSlot(slots.get(index), previousEquipment.get(index));
            }
            player.setPose(pose);
            client.options.setCameraType(camera);
        }
    }

    private static void advanceCardboardFade(Minecraft client, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            CardboardArmorStealthOverlay.clientTick(client);
        }
    }

    private static float extractCardboardOpacity(Minecraft client, Method extract) throws ReflectiveOperationException {
        var overlays = cardboardOverlays(client, extract);
        require(overlays.size() == 1, "Expected one Cardboard overlay draw but got " + overlays);
        return overlays.getFirst().opacity();
    }

    private static List<CameraOverlay> cardboardOverlays(Minecraft client, Method extract) throws ReflectiveOperationException {
        return extractCameraOverlays(client, extract).stream().filter(overlay -> overlay.texture().equals(PACKAGE_BLUR)).toList();
    }

    private static List<CameraOverlay> extractCameraOverlays(Minecraft client, Method extract) throws ReflectiveOperationException {
        var graphics = new GuiGraphicsExtractor(client, new GuiRenderState(), 0, 0);
        recordedOverlays = new ArrayList<>();
        try {
            extract.invoke(client.gui, graphics, DeltaTracker.ZERO);
            return List.copyOf(recordedOverlays);
        } finally {
            recordedOverlays = null;
        }
    }

    private record CameraOverlay(Identifier texture, float opacity) {
    }

    private static void verifyBox(Minecraft client, ItemStack root) {
        var state = new AvatarRenderState();
        state.entityType = EntityType.PLAYER;
        state.id = client.player.getId();
        state.pose = Pose.CROUCHING;
        state.isCrouching = true;
        state.scale = 1;
        state.headEquipment = root;
        state.chestEquipment = new ItemStack(AllItems.CARDBOARD_CHESTPLATE);
        state.legsEquipment = new ItemStack(AllItems.CARDBOARD_LEGGINGS);
        state.feetEquipment = new ItemStack(AllItems.CARDBOARD_BOOTS);
        var camera = client.options.getCameraType();
        try {
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            var cardboard = (CardboardRenderState) (Object) state;
            cardboard.create$update(client.player, 0);
            require(!cardboard.create$isSkip(), "The native first-person gate skipped the box render");
            var renderer = (AvatarRenderer<?>) (Object) client.getEntityRenderDispatcher().getRenderer(state);
            require(CardboardArmorHandlerClient.playerRendersAsBoxWhenSneaking(renderer, state, new PoseStack(), new SubmitNodeStorage()),
                    "The native box renderer rejected the mixed helmet");
            state.chestEquipment = ItemStack.EMPTY;
            require(!CardboardArmorHandlerClient.playerRendersAsBoxWhenSneaking(renderer, state, new PoseStack(), new SubmitNodeStorage()),
                    "The native box renderer accepted an incomplete set");
        } finally {
            client.options.setCameraType(camera);
        }
    }
}
