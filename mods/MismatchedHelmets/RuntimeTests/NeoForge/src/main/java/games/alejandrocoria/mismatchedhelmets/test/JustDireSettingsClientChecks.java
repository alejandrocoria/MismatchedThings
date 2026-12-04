package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.client.screens.ToolSettingScreen;
import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords;
import com.direwolf20.justdirethings.common.network.data.ToolSettingsGUIPayload;
import games.alejandrocoria.mismatchedhelmets.client.compatibility.justdirethings.JustDireSettingsScreenAccess;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static games.alejandrocoria.mismatchedhelmets.test.JustDireSettingsChecks.HEAD;
import static games.alejandrocoria.mismatchedhelmets.test.JustDireSettingsChecks.enabled;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

/** Uses the native open payload and the production screen and edit packets. */
final class JustDireSettingsClientChecks {
    private static final boolean SIBLINGS = Boolean.getBoolean("helmets.test.jdtSettingsSiblings");
    private static int stage;
    private static int ticks;
    private static int menu;
    private static boolean finished;
    private static CompletableFuture<Void> pending;

    private JustDireSettingsClientChecks() {
    }

    static void tick(Minecraft client) {
        if (finished) {
            return;
        }
        try {
            require(++ticks < 2400, "Timed out in JDT settings client stage " + stage);
            require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE
                    && client.options.getSoundSourceVolume(SoundSource.MASTER) == 0, "The JDT settings client is visible or audible");
            if (client.player == null || client.getOverlay() != null) {
                return;
            }
            if (pending != null) {
                if (!pending.isDone()) {
                    return;
                }
                pending.join();
                pending = null;
            }
            if (stage == 0 && client.screen == null) {
                server(client, JustDireSettingsClientChecks::fixtures);
                stage++;
                return;
            }
            var inventory = client.player.getInventory();
            if (stage == 1 && !inventory.getItem(2).isEmpty()) {
                require(inventory.getSelectedItem().isEmpty(), "The native open positive must start empty-handed");
                ClientPacketDistributor.sendToServer(ToolSettingsGUIPayload.INSTANCE);
                stage++;
                return;
            }
            if (!(client.screen instanceof ToolSettingScreen screen)) {
                return;
            }
            switch (stage) {
                case 2 -> {
                    menu = screen.getMenu().containerId;
                    select(screen, 2);
                    helmetWidgets(screen);
                    screen.toggleSetting("mindfog");
                    capture(screen, Ability.MINDFOG, true);
                    screen.keyPressed(new KeyEvent(GLFW.GLFW_KEY_G, 0, 0));
                    capture(screen, Ability.NIGHTVISION, false);
                    screen.mouseClicked(mouse(4), false);
                    require(!field(screen, "bindingEnabled").getBoolean(screen), "Native mouse capture stayed active");
                    toggleParticles(screen, Ability.STUPEFY);
                    capture(screen, Ability.STUPEFY, false);
                    screen.keyPressed(new KeyEvent(GLFW.GLFW_KEY_J, 0, 0));
                    screen.toggleSetting("stupefy");
                    capture(screen, Ability.DEBUFFREMOVER, false);
                    screen.mouseClicked(mouse(6), false);
                    screen.toggleSetting("debuffremover");
                    toggleParticles(screen, Ability.NOAI);
                    capture(screen, Ability.NOAI, false);
                    screen.mouseClicked(mouse(5), false);
                    click(icon(screen, Ability.LAVAREPAIR));
                    capture(screen, Ability.LAVAREPAIR, false);
                    screen.mouseClicked(mouse(7), false);
                    stage++;
                }
                case 3 -> {
                    var root = inventory.getItem(2);
                    if (!binds(root, "mindfog", GLFW.GLFW_KEY_G, false, true) || !binds(root, "nightvision", 4, true, false)
                            || !binds(root, "stupefy", GLFW.GLFW_KEY_J, false, false)
                            || ToggleableTool.getCustomSetting(root, "stupefy") != 1 || enabled(root, Ability.STUPEFY)
                            || !binds(root, "debuffremover", 6, true, false) || enabled(root, Ability.DEBUFFREMOVER)
                            || !binds(root, "noai", 5, true, false) || ToggleableTool.getCustomSetting(root, "noai") != 1
                            || enabled(root, Ability.LAVAREPAIR) || !binds(root, "lavarepair", 7, true, false)) {
                        return;
                    }
                    require(!enabled(root, Ability.MINDFOG) && enabled(inventory.getItem(3), Ability.MINDFOG), "Client mirror changed the inverse root");
                    server(client, player -> {
                        var live = player.getInventory().getItem(2);
                        require(!enabled(live, Ability.MINDFOG) && binds(live, "nightvision", 4, true, false), "The server never received the edits");
                        var source = live.get(HelmetsContent.mixedHelmetDataType()).left().source();
                        require(enabled(source, Ability.MINDFOG) && source.getOrDefault(JustDireDataComponents.ABILITY_BINDINGS, List.of()).isEmpty(),
                                "Editing the root edited a source snapshot");
                        require(binds(live, "stupefy", GLFW.GLFW_KEY_J, false, false) && !enabled(live, Ability.STUPEFY)
                                        && ToggleableTool.getCustomSetting(live, "stupefy") == 1
                                        && ToggleableTool.getCustomSetting(source, "stupefy") == 0
                                        && enabled(player.getInventory().getItem(3), Ability.STUPEFY),
                                "Native Stupefy controls did not edit only the selected root");
                        require(binds(live, "debuffremover", 6, true, false) && !enabled(live, Ability.DEBUFFREMOVER)
                                        && enabled(source, Ability.DEBUFFREMOVER) && enabled(player.getInventory().getItem(3), Ability.DEBUFFREMOVER),
                                "Native Debuff Remover controls did not edit only the selected root");
                        require(binds(live, "noai", 5, true, false) && ToggleableTool.getCustomSetting(live, "noai") == 1
                                        && ToggleableTool.getCustomSetting(source, "noai") == 0
                                        && ToggleableTool.getCustomSetting(player.getInventory().getItem(3), "noai") == 0,
                                "Native No AI controls did not edit only the selected root");
                        require(!enabled(live, Ability.LAVAREPAIR) && binds(live, "lavarepair", 7, true, false)
                                && enabled(live.get(HelmetsContent.mixedHelmetDataType()).right().source(), Ability.LAVAREPAIR)
                                && enabled(player.getInventory().getItem(3), Ability.LAVAREPAIR),
                                "Native Lava Repair toggle or mouse capture changed a source or the other root");
                        JustDireSettingsChecks.charge(player, 2, 888);
                        player.inventoryMenu.broadcastChanges();
                    });
                    stage++;
                }
                case 4 -> {
                    if (inventory.getItem(2).getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0) != 888) {
                        return;
                    }
                    screen.toggleSetting("waterbreathing");
                    stage++;
                }
                case 5 -> {
                    if (enabled(inventory.getItem(2), Ability.WATERBREATHING)) {
                        return;
                    }
                    capture(screen, Ability.MINDFOG, true);
                    select(screen, 1);
                    require(!field(screen, "bindingEnabled").getBoolean(screen) && buttons(screen).containsValue(Ability.MINDFOG)
                            && !buttons(screen).containsValue(Ability.NIGHTVISION), "Ordinary switching during capture or native helmet controls broke");
                    screen.toggleSetting("mindfog");
                    stage++;
                }
                case 6 -> {
                    if (enabled(inventory.getItem(1), Ability.MINDFOG)) {
                        return;
                    }
                    select(screen, 3);
                    helmetWidgets(screen);
                    require(enabled(inventory.getItem(3), Ability.MINDFOG), "Switch or charge changed the inverse");
                    click(icon(screen, Ability.LAVAREPAIR));
                    capture(screen, Ability.LAVAREPAIR, true);
                    screen.keyPressed(new KeyEvent(GLFW.GLFW_KEY_L, 0, 0));
                    stage++;
                }
                case 7 -> {
                    if (enabled(inventory.getItem(3), Ability.LAVAREPAIR)
                            || !binds(inventory.getItem(3), "lavarepair", GLFW.GLFW_KEY_L, false, true)) {
                        return;
                    }
                    select(screen, HEAD);
                    helmetWidgets(screen);
                    screen.toggleSetting("mindfog");
                    stage++;
                }
                case 8 -> {
                    if (enabled(inventory.getItem(HEAD), Ability.MINDFOG)) {
                        return;
                    }
                    select(screen, Inventory.SLOT_OFFHAND);
                    helmetWidgets(screen);
                    screen.toggleSetting("nightvision");
                    stage++;
                }
                case 9 -> {
                    if (enabled(inventory.getItem(Inventory.SLOT_OFFHAND), Ability.NIGHTVISION)) {
                        return;
                    }
                    if (SIBLINGS) {
                        sibling(screen, 4, "mismatchedboots$jdtReady", Ability.JUMPBOOST);
                    }
                    stage++;
                }
                case 10 -> {
                    if (SIBLINGS) {
                        if (enabled(inventory.getItem(4), Ability.JUMPBOOST)) {
                            return;
                        }
                        sibling(screen, 5, "mismatchedleggings$jdtReady", Ability.WALKSPEED);
                    }
                    stage++;
                }
                case 11 -> {
                    if (SIBLINGS && enabled(inventory.getItem(5), Ability.WALKSPEED)) {
                        return;
                    }
                    client.player.closeContainer();
                    ClientPacketDistributor.sendToServer(ToolSettingsGUIPayload.INSTANCE);
                    stage++;
                }
                case 12 -> {
                    if (screen.getMenu().containerId == menu) {
                        return;
                    }
                    select(screen, 2);
                    helmetWidgets(screen);
                    require(!enabled(inventory.getItem(2), Ability.MINDFOG), "Reopening reset a setting");
                    require(!enabled(inventory.getItem(2), Ability.LAVAREPAIR) && binds(inventory.getItem(2), "lavarepair", 7, true, false),
                            "Reopening reset the Lava Repair switch or binding");
                    screen.toggleSetting("mindfog");
                    stage++;
                }
                case 13 -> {
                    if (!enabled(inventory.getItem(2), Ability.MINDFOG)) {
                        return;
                    }
                    Files.writeString(Path.of("settings.ok"), "Native settings, empty hand, live charge, controls and coexistence passed\n");
                    finished = true;
                    client.stop();
                }
                default -> {
                }
            }
        } catch (Exception | AssertionError failure) {
            HelmetsContent.LOG.error("JDT settings client failed at stage {}", stage, failure);
            finished = true;
            client.stop();
        }
    }

    private static void server(Minecraft client, Consumer<ServerPlayer> action) {
        var server = client.getSingleplayerServer();
        pending = server.submit(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void fixtures(ServerPlayer player) {
        var inventory = player.getInventory();
        inventory.clearContent();
        inventory.setSelectedSlot(0);
        var nativeHelmet = JustDireSettingsChecks.nativeStack("ferricore_helmet");
        nativeHelmet.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.MINDFOG), true);
        inventory.setItem(1, nativeHelmet);
        var helmets = MixedHelmetFactory.createPair(JustDireSettingsChecks.helmet(), JustDireSettingsChecks.nativeStack("blazegold_helmet"));
        inventory.setItem(2, helmets.primary());
        inventory.setItem(3, helmets.inverse());
        inventory.setItem(HEAD, helmets.primary().copy());
        inventory.setItem(Inventory.SLOT_OFFHAND, helmets.primary().copy());
        if (SIBLINGS) {
            inventory.setItem(4, siblingRoot(player, "eclipsealloy_boots", Items.IRON_BOOTS.getDefaultInstance(), Ability.JUMPBOOST));
            inventory.setItem(5, siblingRoot(player, "eclipsealloy_leggings", Items.IRON_LEGGINGS.getDefaultInstance(), Ability.WALKSPEED));
        }
        player.inventoryMenu.broadcastChanges();
    }

    private static ItemStack siblingRoot(ServerPlayer player, String nativeId, ItemStack ordinary, Ability ability) {
        var donor = JustDireSettingsChecks.nativeStack(nativeId);
        donor.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(ability), true);
        var menu = new WorkbenchMenu(90, player.getInventory());
        menu.getSlot(0).set(donor);
        menu.getSlot(1).set(ordinary);
        return menu.getSlot(2).getItem().copy();
    }

    private static void sibling(ToolSettingScreen screen, int slot, String readiness, Ability ability) throws ReflectiveOperationException {
        select(screen, slot);
        require(Boolean.TRUE.equals(screen.getClass().getMethod(readiness).invoke(screen))
                && buttons(screen).containsValue(ability) && !buttons(screen).containsValue(Ability.NIGHTVISION)
                && !buttons(screen).containsValue(Ability.LAVAREPAIR),
                "A sibling shape guard or its widgets changed: " + ability);
        screen.toggleSetting(ability.getName());
    }

    private static void helmetWidgets(ToolSettingScreen screen) throws ReflectiveOperationException {
        var access = (JustDireSettingsScreenAccess) screen;
        require(access.mismatchedhelmets$jdtReady(), "Helmets' transformed screen guard did not publish");
        require(buttons(screen).values().containsAll(List.of(Ability.MINDFOG, Ability.STUPEFY, Ability.NIGHTVISION, Ability.WATERBREATHING,
                        Ability.DEBUFFREMOVER, Ability.NOAI, Ability.LAVAREPAIR))
                && ((Map<?, ?>) field(screen, "sliders").get(screen)).isEmpty()
                && !((Map<?, ?>) field(screen, "customSettingsButtons").get(screen)).containsKey(icon(screen, Ability.DEBUFFREMOVER)),
                "Unexpected native controls for a mixed helmet: " + buttons(screen).values());
    }

    private static void toggleParticles(ToolSettingScreen screen, Ability ability) throws ReflectiveOperationException {
        var abilityButton = icon(screen, ability);
        field(screen, "hoveredSlot").set(screen, null);
        screen.mouseClicked(new MouseButtonEvent(abilityButton.getX() + 4, abilityButton.getY() + 4,
                new MouseButtonInfo(1, 0)), false);
        var particles = (Button) ((Map<?, ?>) field(screen, "customSettingsButtons").get(screen)).get(abilityButton);
        require(field(screen, "shownAbilityButton").get(screen) == abilityButton && particles != null && particles.visible,
                "Native particle control is missing for " + ability);
        click(particles);
    }

    private static boolean binds(ItemStack root, String name, int key, boolean mouse, boolean equipped) {
        return root.getOrDefault(JustDireDataComponents.ABILITY_BINDINGS, List.of()).contains(new ToolRecords.AbilityBinding(name, key, mouse, equipped));
    }

    static void capture(ToolSettingScreen screen, Ability ability, boolean equipped) throws ReflectiveOperationException {
        field(screen, "shownAbilityButton").set(screen, icon(screen, ability));
        field(screen, "requireEquipped").setBoolean(screen, equipped);
        field(screen, "bindingEnabled").setBoolean(screen, true);
    }

    private static Button icon(ToolSettingScreen screen, Ability ability) throws ReflectiveOperationException {
        return buttons(screen).entrySet().stream().filter(entry -> entry.getValue() == ability).findFirst().orElseThrow().getKey();
    }

    private static void click(Button button) {
        require(button != null && button.mouseClicked(new MouseButtonEvent(button.getX() + 4, button.getY() + 4,
                new MouseButtonInfo(0, 0)), false), "Native particle button ignored click");
    }

    static void select(ToolSettingScreen screen, int index) throws ReflectiveOperationException {
        var inventory = Minecraft.getInstance().player.getInventory();
        var slot = screen.getMenu().slots.stream().filter(candidate -> candidate.container == inventory && candidate.getSlotIndex() == index).findFirst().orElseThrow();
        field(screen, "hoveredSlot").set(screen, slot);
        screen.mouseClicked(mouse(0), false);
        require(((JustDireSettingsScreenAccess) screen).mismatchedhelmets$jdtSlot() == index, "Native selection chose the wrong slot: " + index);
    }

    private static MouseButtonEvent mouse(int button) {
        return new MouseButtonEvent(0, 0, new MouseButtonInfo(button, 0));
    }

    @SuppressWarnings("unchecked")
    private static Map<Button, Ability> buttons(ToolSettingScreen screen) throws ReflectiveOperationException {
        return (Map<Button, Ability>) field(screen, "buttonToAbilityMap").get(screen);
    }

    private static Field field(ToolSettingScreen screen, String name) throws NoSuchFieldException {
        for (Class<?> owner = screen.getClass(); owner != null; owner = owner.getSuperclass()) {
            try {
                var field = owner.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException missing) {
                // Native selection uses fields declared on both the screen and its superclass.
            }
        }
        throw new NoSuchFieldException(name);
    }
}
