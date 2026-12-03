package games.alejandrocoria.helmetstupefyspike;

import com.direwolf20.justdirethings.client.overlays.AbilityCooldownOverlay;
import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords.AbilityCooldown;
import games.alejandrocoria.mismatchedboots.composition.MixedBootsFactory;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedleggings.composition.MixedLeggingsFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

import static games.alejandrocoria.helmetstupefyspike.Candidate.ABILITY;
import static games.alejandrocoria.helmetstupefyspike.StupefySpike.nativeStack;
import static games.alejandrocoria.helmetstupefyspike.StupefySpike.require;

public final class HudChecks {
    private static final List<Draw> DRAWS = new ArrayList<>();
    private static boolean capture;
    private static boolean complete;

    private HudChecks() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
    }

    private static void tick(Minecraft client) {
        if (complete || client.player == null || client.screen != null || client.getOverlay() != null) {
            return;
        }
        complete = true;
        require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE
                        && client.options.getSoundSourceVolume(SoundSource.MASTER) == 0,
                "The Stupefy spike client became visible or audible");
        StupefySpike.verifyGraph();
        if (StupefySpike.siblings()) {
            equipSiblings(client);
        }
        var nativeHelmet = nativeStack("eclipsealloy_helmet", ABILITY);
        var pair = MixedHelmetFactory.createPair(nativeHelmet, new ItemStack(Items.IRON_HELMET));
        var params = ((ToggleableTool) nativeHelmet.getItem()).getAbilityParams(ABILITY);
        for (var root : List.of(pair.primary(), pair.inverse())) {
            compare(client, root, nativeHelmet, new AbilityCooldown("stupefy", params.activeCooldown / 2, true));
            compare(client, root, nativeHelmet, new AbilityCooldown("stupefy", params.cooldown / 2, false));
        }
        StupefySpike.write("Native-equivalent Stupefy blits for both phases and orientations"
                + (StupefySpike.siblings() ? ", with mixed Ground Stomp and Decoy still drawing" : "") + ".\n");
        client.stop();
    }

    private static void compare(Minecraft client, ItemStack mixed, ItemStack nativeHelmet, AbilityCooldown clock) {
        mixed.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(clock));
        nativeHelmet.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(clock));
        var before = mixed.copy();
        client.player.setItemSlot(EquipmentSlot.HEAD, mixed);
        var candidate = extract(client);
        client.player.setItemSlot(EquipmentSlot.HEAD, nativeHelmet);
        var control = extract(client);
        require(candidate.equals(control) && ItemStack.matches(before, mixed) && count(candidate, "stupefy") == 2,
                "Mixed HEAD HUD differs from native: " + candidate + " vs " + control);
        if (StupefySpike.siblings()) {
            require(count(candidate, "groundstomp") == 2 && count(candidate, "decoy") == 2,
                    "The new wrapper broke an existing mixed HUD: " + candidate);
        }
    }

    private static void equipSiblings(Minecraft client) {
        var nativeFeet = nativeStack("eclipsealloy_boots", Ability.GROUNDSTOMP);
        var boots = MixedBootsFactory.createPair(nativeFeet, new ItemStack(Items.IRON_BOOTS)).primary();
        boots.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new AbilityCooldown("groundstomp", 10, false)));
        client.player.setItemSlot(EquipmentSlot.FEET, boots);
        var nativeLegs = nativeStack("eclipsealloy_leggings", Ability.DECOY);
        var leggings = MixedLeggingsFactory.createPair(nativeLegs, new ItemStack(Items.IRON_LEGGINGS)).inverse();
        leggings.set(JustDireDataComponents.ABILITY_COOLDOWNS, List.of(new AbilityCooldown("decoy", 10, true)));
        client.player.setItemSlot(EquipmentSlot.LEGS, leggings);
    }

    private static long count(List<Draw> draws, String ability) {
        return draws.stream().filter(draw -> draw.texture.getPath().contains(ability)).count();
    }

    private static List<Draw> extract(Minecraft client) {
        DRAWS.clear();
        capture = true;
        try {
            AbilityCooldownOverlay.INSTANCE.render(new GuiGraphicsExtractor(client, new GuiRenderState(), 0, 0), client.getDeltaTracker());
            return List.copyOf(DRAWS);
        } finally {
            capture = false;
        }
    }

    public static void record(Identifier texture, int x, int y, float u, float v, int width, int height, int color) {
        if (capture) {
            DRAWS.add(new Draw(texture, x, y, u, v, width, height, color));
        }
    }

    private record Draw(Identifier texture, int x, int y, float u, float v, int width, int height, int color) {
    }
}
