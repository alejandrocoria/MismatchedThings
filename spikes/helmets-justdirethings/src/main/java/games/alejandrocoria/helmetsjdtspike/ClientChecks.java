package games.alejandrocoria.helmetsjdtspike;

import com.direwolf20.justdirethings.client.screens.ToolSettingScreen;
import com.direwolf20.justdirethings.common.containers.ToolSettingContainer;
import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import games.alejandrocoria.helmetsjdtspike.mixin.ScreenAccess;
import games.alejandrocoria.mismatchedboots.client.compatibility.justdirethings.JustDireSettingsScreenAccess;
import games.alejandrocoria.mismatchedboots.composition.MixedBootsFactory;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedleggings.composition.MixedLeggingsFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static games.alejandrocoria.helmetsjdtspike.HelmetsJdtSpike.nativeStack;
import static games.alejandrocoria.helmetsjdtspike.HelmetsJdtSpike.require;

final class ClientChecks {
    private int ticks;
    private boolean finished;
    private CompletableFuture<Void> opening;

    static void setup(FMLClientSetupEvent event) {
        var checks = new ClientChecks();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> checks.tick(Minecraft.getInstance()));
    }

    private void tick(Minecraft client) {
        if (finished) {
            return;
        }
        try {
            require(++ticks < 1800, "Timed out waiting for the native settings screen");
            require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE,
                    "Client window became visible");
            if (client.player == null || client.getOverlay() != null) {
                return;
            }
            if (opening == null) {
                if (client.screen == null) {
                    HelmetsJdtSpike.verifyGraph();
                    var server = client.getSingleplayerServer();
                    opening = server.submit(() -> open(server.getPlayerList().getPlayers().getFirst()));
                }
                return;
            }
            if (!opening.isDone()) {
                return;
            }
            opening.join();
            if (!(client.screen instanceof ToolSettingScreen screen) || client.player.getInventory().getItem(2).isEmpty()) {
                return;
            }
            verify(screen);
            client.player.closeContainer();
            HelmetsJdtSpike.result("Native ToolSettingScreen, mixed selection, widgets and local edit isolation passed\n", null);
            finished = true;
            client.stop();
        } catch (Throwable failure) {
            HelmetsJdtSpike.result(null, failure);
            finished = true;
            client.stop();
        }
    }

    private static void open(ServerPlayer player) {
        var inventory = player.getInventory();
        inventory.clearContent();
        inventory.setSelectedSlot(0);
        var nativeHelmet = nativeStack("eclipsealloy_helmet");
        for (var ability : List.of(Ability.MINDFOG, Ability.NIGHTVISION, Ability.STUPEFY)) {
            nativeHelmet.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(ability), true);
        }
        var pair = MixedHelmetFactory.createPair(nativeHelmet, new ItemStack(Items.IRON_HELMET));
        inventory.setItem(0, pair.primary());
        var ferricore = nativeStack("ferricore_helmet");
        ferricore.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.MINDFOG), true);
        inventory.setItem(1, ferricore);
        inventory.setItem(2, pair.inverse());
        inventory.setItem(5, nativeHelmet);
        if (HelmetsJdtSpike.withSiblings()) {
            var boot = nativeStack("eclipsealloy_boots");
            boot.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.JUMPBOOST), true);
            inventory.setItem(3, MixedBootsFactory.createPair(boot, new ItemStack(Items.DIAMOND_BOOTS)).primary());
            var leggings = nativeStack("eclipsealloy_leggings");
            leggings.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.WALKSPEED), true);
            inventory.setItem(4, MixedLeggingsFactory.createPair(leggings, new ItemStack(Items.DIAMOND_LEGGINGS)).primary());
        }
        player.inventoryMenu.broadcastChanges();
        player.openMenu(new SimpleMenuProvider((id, slots, owner) -> new ToolSettingContainer(id, slots, owner),
                Component.literal("JDT Helmets spike")));
    }

    private static void verify(ToolSettingScreen screen) throws ReflectiveOperationException {
        var view = (ScreenAccess) screen;
        require(view.helmetsSpike$slot() == 0, "Wrong initial slot for native menu");
        helmetWidgets(view);
        var mixedSliders = sliders(view);
        var initial = view.helmetsSpike$tool().copy();
        boolean before = ToggleableTool.getSetting(initial, Ability.MINDFOG.getName());
        screen.toggleSetting(Ability.MINDFOG.getName());
        var expected = initial.copy();
        ToggleableTool.setSetting(expected, Ability.MINDFOG.getName(), !before);
        require(ItemStack.matches(view.helmetsSpike$tool(), expected), "Local toggle changed something besides selected root setting");
        select(screen, 1);
        require(view.helmetsSpike$tool().is(nativeStack("ferricore_helmet").getItem())
                && view.helmetsSpike$buttons().containsValue(Ability.MINDFOG)
                && !view.helmetsSpike$buttons().containsValue(Ability.NIGHTVISION), "Native Ferricore controls changed");
        select(screen, 2);
        helmetWidgets(view);
        require(ToggleableTool.getSetting(view.helmetsSpike$tool(), Ability.MINDFOG.getName()) == before,
                "Toggling the first root changed the inverse");
        select(screen, 5);
        helmetAbilities(view);
        require(sliders(view).equals(mixedSliders),
                "Mixed sliders differ from the native Eclipse Alloy controls. Mixed: " + mixedSliders + ", native: " + sliders(view));
        if (HelmetsJdtSpike.withSiblings()) {
            require(((JustDireSettingsScreenAccess) screen).mismatchedboots$jdtReady()
                    && ((games.alejandrocoria.mismatchedleggings.client.compatibility.justdirethings.JustDireSettingsScreenAccess) screen)
                    .mismatchedleggings$jdtReady(), "A sibling screen guard did not publish readiness");
            select(screen, 3);
            require(view.helmetsSpike$buttons().containsValue(Ability.JUMPBOOST)
                    && !view.helmetsSpike$buttons().containsValue(Ability.MINDFOG), "Boots selection has the wrong controls");
            select(screen, 4);
            require(view.helmetsSpike$buttons().containsValue(Ability.WALKSPEED)
                    && !view.helmetsSpike$buttons().containsValue(Ability.MINDFOG), "Leggings selection has the wrong controls");
            select(screen, 0);
            helmetWidgets(view);
        }
    }

    private static void helmetWidgets(ScreenAccess view) {
        require(Candidate.metadata(view.helmetsSpike$tool()).isPresent(), "Screen is not showing a mixed helmet");
        helmetAbilities(view);
    }

    private static void helmetAbilities(ScreenAccess view) {
        require(view.helmetsSpike$buttons().values().containsAll(List.of(Ability.MINDFOG, Ability.NIGHTVISION, Ability.STUPEFY)),
                "Missing native helmet buttons. Found: " + view.helmetsSpike$buttons().values());
    }

    private static Set<Ability> sliders(ScreenAccess view) {
        return view.helmetsSpike$sliders().keySet().stream().map(view.helmetsSpike$buttons()::get).collect(Collectors.toSet());
    }

    private static void select(ToolSettingScreen screen, int index) throws ReflectiveOperationException {
        var inventory = Minecraft.getInstance().player.getInventory();
        var slot = screen.getMenu().slots.stream().filter(candidate -> candidate.container == inventory
                && candidate.getSlotIndex() == index).findFirst().orElseThrow();
        var hovered = AbstractContainerScreen.class.getDeclaredField("hoveredSlot");
        hovered.setAccessible(true);
        hovered.set(screen, slot);
        screen.mouseClicked(new MouseButtonEvent(0, 0, new MouseButtonInfo(0, 0)), false);
        require(((ScreenAccess) screen).helmetsSpike$slot() == index, "Native selection chose the wrong slot: " + index);
    }
}
