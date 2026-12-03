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

public final class JustDireHelmetCooldownHudChecks {
    private static List<Draw> capture;

    private JustDireHelmetCooldownHudChecks() {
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
                boolean eclipse = tier.equals("eclipsealloy");
                if (eclipse) {
                    nativeHelmet.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.DEBUFFREMOVER), true);
                    nativeHelmet.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.NOAI), true);
                }
                var pair = MixedHelmetFactory.createPair(nativeHelmet, new ItemStack(Items.IRON_HELMET));
                var params = ((ToggleableTool) nativeHelmet.getItem()).getAbilityParams(Ability.STUPEFY);
                for (var root : List.of(pair.primary(), pair.inverse())) {
                    var active = new AbilityCooldown("stupefy", params.activeCooldown / 2, true);
                    var inactive = new AbilityCooldown("stupefy", params.cooldown / 2, false);
                    compare(client, root, nativeHelmet, List.of(active), List.of(active));
                    compare(client, root, nativeHelmet, List.of(inactive), List.of(inactive));
                    compare(client, root, nativeHelmet, List.of(), List.of());
                    if (eclipse) {
                        debuffRemover(client, root, nativeHelmet, active);
                        noAi(client, root, nativeHelmet, active);
                    }
                }
                var foreign = new AbilityCooldown("groundstomp", 12, false);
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

    private static void noAi(Minecraft client, ItemStack mixed, ItemStack nativeHelmet, AbilityCooldown stupefy) {
        int duration = ((ToggleableTool) nativeHelmet.getItem()).getAbilityParams(Ability.NOAI).cooldown;
        var full = new AbilityCooldown("noai", duration, false);
        var partial = new AbilityCooldown("noai", duration / 2, false);
        var debuff = new AbilityCooldown("debuffremover", 200, false);
        var all = List.of(partial, stupefy, debuff);
        compare(client, mixed, nativeHelmet, List.of(full), List.of(full));
        compare(client, mixed, nativeHelmet, all, all);
        compare(client, mixed, nativeHelmet, List.of(full, stupefy, partial, debuff), List.of(stupefy, debuff));
        compare(client, mixed, nativeHelmet, List.of(new AbilityCooldown("noai", duration / 2, true), debuff), List.of(debuff));
    }

    private static void debuffRemover(Minecraft client, ItemStack mixed, ItemStack nativeHelmet, AbilityCooldown stupefy) {
        int duration = ((ToggleableTool) nativeHelmet.getItem()).getAbilityParams(Ability.DEBUFFREMOVER).cooldown;
        var full = new AbilityCooldown("debuffremover", duration, false);
        var partial = new AbilityCooldown("debuffremover", duration / 2, false);
        var expired = new AbilityCooldown("debuffremover", 0, false);
        var invalidPhase = new AbilityCooldown("debuffremover", duration / 2, true);
        compare(client, mixed, nativeHelmet, List.of(full), List.of(full));
        compare(client, mixed, nativeHelmet, List.of(partial, stupefy), List.of(partial, stupefy));
        compare(client, mixed, nativeHelmet, List.of(stupefy, full), List.of(stupefy, full));
        compare(client, mixed, nativeHelmet, List.of(expired, stupefy), List.of(stupefy));
        compare(client, mixed, nativeHelmet, List.of(partial, stupefy, full), List.of(stupefy));
        compare(client, mixed, nativeHelmet, List.of(invalidPhase, stupefy), List.of(stupefy));
        compare(client, mixed, nativeHelmet, List.of(stupefy, partial, stupefy), List.of(partial));
        compare(client, mixed, nativeHelmet, List.of(new AbilityCooldown("debuffremover", Integer.MAX_VALUE, false)), List.of(full));
    }

    static void verifyLiveCast(Minecraft client, Ability ability) {
        require(count(extract(client), ability.getName()) == 2, "A live " + ability.getName() + " cast did not reach the native overlay");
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
        require(actual.equals(nativeDraws) && ItemStack.matches(root, before),
                "Helmet HUD differs from the native draw commands: " + actual + " vs " + nativeDraws);
        for (var ability : List.of(Ability.STUPEFY, Ability.DEBUFFREMOVER, Ability.NOAI)) {
            boolean visible = expected.stream().anyMatch(clock -> clock.abilityName().equals(ability.getName()));
            require(count(actual, ability.getName()) == (visible ? 2 : 0), "Unexpected helmet cooldown icon for " + ability.getName());
        }
        require(count(actual, "groundstomp") == 2 && count(actual, "decoy") == 2,
                "Helmet HUD displaced a sibling overlay");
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
