package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.client.overlays.AbilityCooldownOverlay;
import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.common.items.interfaces.ToolRecords.AbilityCooldown;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.JustDirePassivesChecks.installed;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class JustDireStupefyHudChecks {
    private static List<Draw> capture;

    private JustDireStupefyHudChecks() {
    }

    static void verify(Minecraft client, ItemStack boots, ItemStack leggings) {
        var player = client.player;
        var oldHead = player.getItemBySlot(EquipmentSlot.HEAD);
        var oldFeet = player.getItemBySlot(EquipmentSlot.FEET);
        var oldLegs = player.getItemBySlot(EquipmentSlot.LEGS);
        var stomp = boots.copy();
        var decoy = leggings.copy();
        clocks(stomp, List.of(new AbilityCooldown("groundstomp", 10, false)));
        clocks(decoy, List.of(new AbilityCooldown("decoy", 10, true)));
        try {
            player.setItemSlot(EquipmentSlot.FEET, stomp);
            player.setItemSlot(EquipmentSlot.LEGS, decoy);
            for (String tier : List.of("blazegold", "eclipsealloy")) {
                var nativeHelmet = installed(tier, Ability.STUPEFY);
                var pair = MixedHelmetFactory.createPair(nativeHelmet, new ItemStack(Items.IRON_HELMET));
                var params = ((ToggleableTool) nativeHelmet.getItem()).getAbilityParams(Ability.STUPEFY);
                for (var root : List.of(pair.primary(), pair.inverse())) {
                    var active = new AbilityCooldown("stupefy", params.activeCooldown / 2, true);
                    var inactive = new AbilityCooldown("stupefy", params.cooldown / 2, false);
                    compare(client, root, nativeHelmet, List.of(active), List.of(active));
                    compare(client, root, nativeHelmet, List.of(inactive), List.of(inactive));
                    compare(client, root, nativeHelmet, List.of(), List.of());
                }
                var foreign = new AbilityCooldown("noai", 12, false);
                var expired = new AbilityCooldown("stupefy", 0, false);
                var full = new AbilityCooldown("stupefy", params.cooldown, false);
                compare(client, pair.primary(), nativeHelmet, List.of(foreign, expired), List.of());
                compare(client, pair.primary(), nativeHelmet, List.of(new AbilityCooldown("stupefy", Integer.MAX_VALUE, false), full), List.of());
                pair.primary().set(JustDireDataComponents.TOOL_ENABLED, false);
                compare(client, pair.primary(), nativeHelmet, List.of(foreign, new AbilityCooldown("stupefy", Integer.MAX_VALUE, false)),
                        List.of(full));
            }
        } finally {
            player.setItemSlot(EquipmentSlot.HEAD, oldHead);
            player.setItemSlot(EquipmentSlot.FEET, oldFeet);
            player.setItemSlot(EquipmentSlot.LEGS, oldLegs);
        }
    }

    static void verifyLiveCast(Minecraft client) {
        require(count(extract(client), "stupefy") == 2, "A live Stupefy cast did not reach the native overlay");
    }

    private static void compare(Minecraft client, ItemStack root, ItemStack nativeHelmet, List<AbilityCooldown> supplied,
                                List<AbilityCooldown> expected) {
        clocks(root, supplied);
        clocks(nativeHelmet, expected);
        var before = root.copy();
        client.player.setItemSlot(EquipmentSlot.HEAD, root);
        var actual = extract(client);
        client.player.setItemSlot(EquipmentSlot.HEAD, nativeHelmet);
        var nativeDraws = extract(client);
        require(actual.equals(nativeDraws) && ItemStack.matches(root, before)
                        && count(actual, "stupefy") == (expected.isEmpty() ? 0 : 2),
                "Stupefy HUD differs from the native draw commands: " + actual + " vs " + nativeDraws);
        require(count(actual, "groundstomp") == 2 && count(actual, "decoy") == 2,
                "Stupefy HUD displaced a sibling overlay");
    }

    private static long count(List<Draw> draws, String ability) {
        return draws.stream().filter(draw -> draw.texture.getPath().contains(ability)).count();
    }

    private static void clocks(ItemStack stack, List<AbilityCooldown> records) {
        if (records.isEmpty()) {
            stack.remove(JustDireDataComponents.ABILITY_COOLDOWNS);
        } else {
            stack.set(JustDireDataComponents.ABILITY_COOLDOWNS, records);
        }
    }

    private static List<Draw> extract(Minecraft client) {
        capture = new ArrayList<>();
        try {
            AbilityCooldownOverlay.INSTANCE.render(new GuiGraphicsExtractor(client, new GuiRenderState(), 0, 0), client.getDeltaTracker());
            return List.copyOf(capture);
        } finally {
            capture = null;
        }
    }

    public static void draw(Identifier texture, int x, int y, float u, float v, int width, int height,
                            int sourceWidth, int sourceHeight, int color) {
        if (capture != null) {
            capture.add(new Draw(texture, x, y, u, v, width, height, sourceWidth, sourceHeight, color));
        }
    }

    private record Draw(Identifier texture, int x, int y, float u, float v, int width, int height,
                        int sourceWidth, int sourceHeight, int color) {
    }
}
