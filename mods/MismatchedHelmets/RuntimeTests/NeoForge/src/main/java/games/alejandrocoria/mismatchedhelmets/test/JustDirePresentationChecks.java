package games.alejandrocoria.mismatchedhelmets.test;

import com.direwolf20.justdirethings.client.KeyBindings;
import com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents;
import com.direwolf20.justdirethings.common.items.interfaces.Ability;
import com.direwolf20.justdirethings.common.items.interfaces.AbilityMethods;
import com.direwolf20.justdirethings.common.items.interfaces.ToggleableTool;
import com.direwolf20.justdirethings.util.MagicHelpers;
import com.mojang.blaze3d.platform.InputConstants;
import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedthings.api.tooltip.TooltipSeparator;
import games.alejandrocoria.mismatchedthings.internal.WorkbenchMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static games.alejandrocoria.mismatchedhelmets.test.JustDireInputChecks.globallyEnabled;
import static games.alejandrocoria.mismatchedhelmets.test.JustDirePassivesChecks.setCharge;
import static games.alejandrocoria.mismatchedhelmets.test.JustDireSettingsChecks.HEAD;
import static games.alejandrocoria.mismatchedhelmets.test.JustDireSettingsChecks.enabled;
import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

public final class JustDirePresentationChecks {
    private static final int PASSIVE_KEY = GLFW.GLFW_KEY_G;
    private static final int GLOBAL_KEY = GLFW.GLFW_KEY_H;
    private static final int SHARED_CHARGE = 160_000;
    private static final Ability STEP = Ability.byName("stepheight");
    public static Boolean tooltipShift;
    private static int ticks;
    private static int stage;
    private static boolean finished;
    private static CompletableFuture<Void> pending;
    private static Mob stupefyTarget;
    private static Mob noAiTarget;

    private JustDirePresentationChecks() {
    }

    static void tick(Minecraft client) {
        if (finished) {
            return;
        }
        try {
            require(++ticks < 1800, "Timed out in JDT presentation stage " + stage);
            require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE
                    && client.options.getSoundSourceVolume(SoundSource.MASTER) == 0, "JDT presentation client is visible or audible");
            if (client.player == null || client.getOverlay() != null || client.screen != null) {
                return;
            }
            if (pending != null) {
                if (!pending.isDone()) {
                    return;
                }
                pending.join();
                pending = null;
            }
            var inventory = client.player.getInventory();
            switch (stage) {
                case 0 -> server(client, JustDirePresentationChecks::fixture);
                case 1 -> {
                    // A reused client world can still show the previous run's inventory until the fixture syncs.
                    if (charge(inventory.getItem(4)) != 88_680 || charge(inventory.getItem(5)) != 88_680
                            || !inventory.getItem(HEAD).getOrDefault(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.MINDFOG), false)) {
                        return;
                    }
                    KeyBindings.toggleTool.setKey(InputConstants.Type.KEYSYM.getOrCreate(GLOBAL_KEY));
                    KeyMapping.resetMapping();
                    presentation(client);
                    siblingBars(client, inventory.getItem(4), inventory.getItem(5));
                    JustDireHelmetCooldownHudChecks.verify(client, inventory.getItem(4), inventory.getItem(5));
                    key(PASSIVE_KEY);
                    stage++;
                }
                case 2 -> {
                    if (enabled(inventory.getItem(HEAD), Ability.MINDFOG) || enabled(inventory.getItem(2), Ability.NIGHTVISION)
                            || enabled(inventory.getItem(4), STEP) || enabled(inventory.getItem(5), Ability.WALKSPEED)) {
                        return;
                    }
                    require(enabled(inventory.getItem(0), Ability.MINDFOG), "Equipped-only binding reached the held helmet");
                    mouse(4);
                    stage++;
                }
                case 3 -> {
                    if (enabled(inventory.getItem(Inventory.SLOT_OFFHAND), Ability.WATERBREATHING)) {
                        return;
                    }
                    key(GLOBAL_KEY);
                    stage++;
                }
                case 4 -> {
                    if (globallyEnabled(inventory.getItem(0))) {
                        return;
                    }
                    require(globallyEnabled(inventory.getItem(Inventory.SLOT_OFFHAND)), "Global key toggled both held helmets");
                    KeyBindings.toggleTool.setKey(InputConstants.Type.MOUSE.getOrCreate(5));
                    KeyMapping.resetMapping();
                    mouse(5);
                    stage++;
                }
                case 5 -> {
                    if (!globallyEnabled(inventory.getItem(0))) {
                        return;
                    }
                    server(client, owner -> owner.getInventory().setItem(0, JustDireSettingsChecks.helmet()));
                }
                case 6 -> {
                    if (!inventory.getItem(0).is(JustDireSettingsChecks.helmet().getItem())) {
                        return;
                    }
                    KeyBindings.toggleTool.setKey(InputConstants.Type.KEYSYM.getOrCreate(GLOBAL_KEY));
                    KeyMapping.resetMapping();
                    key(GLOBAL_KEY);
                    KeyMapping.click(KeyBindings.toggleTool.getKey());
                    stage++;
                }
                case 7 -> {
                    if (globallyEnabled(inventory.getItem(0))) {
                        return;
                    }
                    require(globallyEnabled(inventory.getItem(Inventory.SLOT_OFFHAND)), "Helmets competed with native held toggle");
                    server(client, owner -> {
                        var items = owner.getInventory();
                        items.setItem(0, items.getItem(4));
                        items.setItem(4, ItemStack.EMPTY);
                    });
                }
                case 8 -> {
                    if (!inventory.getItem(4).isEmpty() || inventory.getItem(0).isEmpty()) {
                        return;
                    }
                    key(GLOBAL_KEY);
                    stage++;
                }
                case 9 -> {
                    if (globallyEnabled(inventory.getItem(Inventory.SLOT_OFFHAND)) || globallyEnabled(inventory.getItem(0))) {
                        return;
                    }
                    require(globallyEnabled(inventory.getItem(5)), "A stored sibling received the held toggle");
                    server(client, JustDirePresentationChecks::stupefyFixture);
                }
                case 10 -> {
                    if (charge(inventory.getItem(HEAD)) != 15_000 || charge(inventory.getItem(6)) != 15_000
                            || charge(inventory.getItem(2)) != 15_000) {
                        return;
                    }
                    key(GLFW.GLFW_KEY_J);
                    stage++;
                }
                case 11 -> {
                    var worn = inventory.getItem(HEAD);
                    if (!castArrived(worn)) {
                        return;
                    }
                    JustDireHelmetCooldownHudChecks.verifyLiveCast(client, Ability.STUPEFY);
                    require(charge(inventory.getItem(6)) == 15_000 && charge(inventory.getItem(2)) == 15_000,
                            "The equipped-only Stupefy key reached a stored root");
                    mouse(6);
                    stage++;
                }
                case 12 -> {
                    var stored = inventory.getItem(2);
                    if (!castArrived(stored)) {
                        return;
                    }
                    require(ToggleableTool.getCooldown(stored, Ability.STUPEFY, true) == 100,
                            "The mouse cast started an advancing clock on a stored root");
                    server(client, owner -> {
                        require(stupefyTarget.getTarget() == null && castArrived(owner.getInventory().getItem(HEAD))
                                        && castArrived(owner.getInventory().getItem(2)),
                                "The server did not receive both Stupefy inputs");
                        stupefyTarget.discard();
                        sharedCastFixture(owner);
                    });
                }
                case 13 -> {
                    if (charge(inventory.getItem(HEAD)) != SHARED_CHARGE || !client.player.hasEffect(MobEffects.WEAKNESS)) {
                        return;
                    }
                    key(GLFW.GLFW_KEY_K);
                    stage++;
                }
                case 14 -> {
                    if (!sharedCastArrived(inventory.getItem(HEAD)) || client.player.hasEffect(MobEffects.WEAKNESS)) {
                        return;
                    }
                    JustDireHelmetCooldownHudChecks.verifyLiveCast(client, Ability.DEBUFFREMOVER);
                    JustDireHelmetCooldownHudChecks.verifyLiveCast(client, Ability.NOAI);
                    require(charge(inventory.getItem(6)) == SHARED_CHARGE && charge(inventory.getItem(2)) == SHARED_CHARGE,
                            "The equipped-only shared key reached a stored helmet");
                    server(client, owner -> {
                        require(noAiTarget.isNoAi(), "The worn shared cast did not affect the native mob");
                        noAiTarget.discard();
                        noAiTarget = spawnNoAiTarget(owner);
                        owner.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 600));
                    });
                }
                case 15 -> {
                    if (!client.player.hasEffect(MobEffects.SLOWNESS)) {
                        return;
                    }
                    mouse(6);
                    stage++;
                }
                case 16 -> {
                    var stored = inventory.getItem(2);
                    if (!sharedCastArrived(stored) || client.player.hasEffect(MobEffects.SLOWNESS)) {
                        return;
                    }
                    require(ToggleableTool.getCooldown(stored, Ability.DEBUFFREMOVER, false) == 400
                                    && ToggleableTool.getCooldown(stored, Ability.NOAI, false) == 2400,
                            "A shared stored cast started a ticking cooldown");
                    server(client, owner -> {
                        require(charge(owner.getInventory().getItem(6)) == SHARED_CHARGE
                                        && sharedCastArrived(owner.getInventory().getItem(HEAD)) && sharedCastArrived(owner.getInventory().getItem(2))
                                        && !owner.hasEffect(MobEffects.SLOWNESS) && noAiTarget.isNoAi(), "The server did not receive both shared casts");
                        noAiTarget.discard();
                    });
                }
                case 17 -> {
                    Files.writeString(Path.of("presentation.ok"), "JDT inputs, active casts, HUD, tooltips and bars passed\n");
                    finished = true;
                    client.stop();
                }
                default -> throw new IllegalStateException("Unexpected JDT presentation stage " + stage);
            }
        } catch (Exception | AssertionError failure) {
            HelmetsContent.LOG.error("JDT presentation check failed at stage {}", stage, failure);
            finished = true;
            client.stop();
        }
    }

    private static void fixture(ServerPlayer player) {
        var inventory = player.getInventory();
        inventory.clearContent();
        inventory.setSelectedSlot(0);
        inventory.setItem(0, JustDireInputChecks.helmet(Ability.MINDFOG, PASSIVE_KEY, false, true));
        inventory.setItem(2, JustDireInputChecks.helmet(Ability.NIGHTVISION, PASSIVE_KEY, false, false));
        inventory.setItem(HEAD, JustDireInputChecks.helmet(Ability.MINDFOG, PASSIVE_KEY, false, true));
        inventory.setItem(Inventory.SLOT_OFFHAND, JustDireInputChecks.helmet(Ability.WATERBREATHING, 4, true, false));
        inventory.setItem(4, sibling(player, "eclipsealloy_boots", Items.IRON_BOOTS.getDefaultInstance(), STEP));
        inventory.setItem(5, sibling(player, "eclipsealloy_leggings", Items.IRON_LEGGINGS.getDefaultInstance(), Ability.WALKSPEED));
        player.inventoryMenu.broadcastChanges();
    }

    private static ItemStack sibling(ServerPlayer player, String id, ItemStack vanilla, Ability ability) {
        var input = JustDireSettingsChecks.nativeStack(id);
        input.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(ability), true);
        JustDireInputChecks.bind(input, ability, PASSIVE_KEY, false, false);
        var menu = new WorkbenchMenu(85, player.getInventory());
        menu.getSlot(0).set(input);
        menu.getSlot(1).set(vanilla);
        var root = menu.getSlot(2).getItem().copy();
        require(!root.isEmpty(), "Missing real mixed sibling for " + id);
        setCharge(root, 88_680);
        return root;
    }

    private static void stupefyFixture(ServerPlayer player) {
        var inventory = player.getInventory();
        var worn = JustDireInputChecks.helmet(Ability.STUPEFY, GLFW.GLFW_KEY_J, false, true);
        var stored = JustDireInputChecks.helmet(Ability.STUPEFY, 6, true, false);
        setCharge(worn, 15_000);
        setCharge(stored, 15_000);
        inventory.setItem(HEAD, worn);
        inventory.setItem(2, stored);
        inventory.setItem(6, worn.copy());
        stupefyTarget = JustDireStupefyChecks.spawnTarget(player);
        player.inventoryMenu.broadcastChanges();
    }

    private static int charge(ItemStack root) {
        return root.getOrDefault(JustDireDataComponents.FORGE_ENERGY, 0);
    }

    private static boolean castArrived(ItemStack root) {
        return charge(root) == 10_000
                && AbilityMethods.getStupefyTargets(root).equals(List.of(stupefyTarget.getStringUUID()));
    }

    private static void sharedCastFixture(ServerPlayer player) {
        var inventory = player.getInventory();
        var worn = sharedCastHelmet(GLFW.GLFW_KEY_K, false, true);
        var stored = sharedCastHelmet(6, true, false);
        inventory.setItem(HEAD, worn);
        inventory.setItem(2, stored);
        inventory.setItem(6, worn.copy());
        player.setNoGravity(true);
        player.teleportTo(player.getX(), 160, player.getZ());
        noAiTarget = spawnNoAiTarget(player);
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600));
        player.inventoryMenu.broadcastChanges();
    }

    private static ItemStack sharedCastHelmet(int key, boolean mouse, boolean equipped) {
        var root = JustDireInputChecks.helmet(Ability.DEBUFFREMOVER, key, mouse, equipped);
        root.set(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.NOAI), true);
        JustDireInputChecks.bind(root, Ability.NOAI, key, mouse, equipped);
        setCharge(root, SHARED_CHARGE);
        return root;
    }

    private static Mob spawnNoAiTarget(ServerPlayer player) {
        var mob = EntityType.PIG.create(player.level(), EntitySpawnReason.COMMAND);
        require(mob != null, "Could not construct No AI input target");
        mob.setPos(player.getX(), player.getY(), player.getZ() + 2);
        mob.setNoGravity(true);
        require(player.level().addFreshEntity(mob), "Could not add No AI input target");
        return mob;
    }

    private static boolean sharedCastArrived(ItemStack root) {
        return charge(root) == SHARED_CHARGE - 150_000 && ToggleableTool.getCooldown(root, Ability.DEBUFFREMOVER, false) > 0
                && ToggleableTool.getCooldown(root, Ability.NOAI, false) > 0;
    }

    private static void presentation(Minecraft client) {
        var source = JustDireSettingsChecks.helmet();
        source.remove(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.WATERBREATHING));
        source.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Preserved source lore"))));
        setCharge(source, 321_000);
        var blazegold = JustDireSettingsChecks.nativeStack("blazegold_helmet");
        String lavaKey = "justdirethings.ability.lavarepair";
        var lavaToggle = JustDireDataComponents.ABILITY_TOGGLES.get(Ability.LAVAREPAIR).get();
        only(tooltip(client, blazegold, true, TooltipFlag.NORMAL), lavaKey);
        var pair = MixedHelmetFactory.createPair(source, blazegold);
        for (var root : List.of(pair.primary(), pair.inverse())) {
            setCharge(root, 88_680);
            root.set(JustDireDataComponents.TOOL_ENABLED, false);
            ToggleableTool.setSetting(root, "nightvision", false);
            var before = root.copy();
            var compact = tooltip(client, root, false, TooltipFlag.ADVANCED);
            var energy = only(compact, "justdirethings.festored");
            require(compact.indexOf(energy) > compact.lastIndexOf(TooltipSeparator.INSTANCE)
                    && energy.getString().contains(MagicHelpers.tidyValue(88_680F)) && energy.getString().contains(MagicHelpers.tidyValue(500_000F)),
                    "Compact FE is stale or outside the root");
            var disabled = only(compact, "justdirethings.disabled");
            color(disabled, ChatFormatting.DARK_RED);
            require(has(disabled, "justdirethings.presshotkey") && disabled.getString().contains(KeyBindings.toggleTool.getKey().getDisplayName().getString()),
                    "Tooltip did not use the rebound native key");
            color(only(compact, "justdirethings.shiftmoreinfo"), ChatFormatting.GRAY);
            require(compact.stream().noneMatch(line -> has(line, lavaKey)), "Compact tooltip showed Lava Repair");
            require(compact.stream().anyMatch(line -> line.getString().equals("Preserved source lore")), "Source lore was lost");

            var detailed = tooltip(client, root, true, TooltipFlag.ADVANCED);
            require(only(detailed, "justdirethings.festored").getString().contains(MagicHelpers.formatted(88_680)), "Expanded FE is not native-formatted");
            require(detailed.stream().noneMatch(line -> has(line, "justdirethings.shiftmoreinfo")
                    || has(line, "justdirethings.enabled")), "History or a deferred ability leaked to the tooltip");
            var mindFog = only(detailed, "justdirethings.ability.mindfog");
            var stupefy = only(detailed, "justdirethings.ability.stupefy");
            var nightVision = only(detailed, "justdirethings.ability.nightvision");
            var debuff = only(detailed, "justdirethings.ability.debuffremover");
            var noAi = only(detailed, "justdirethings.ability.noai");
            color(mindFog, ChatFormatting.GREEN);
            color(stupefy, ChatFormatting.GREEN);
            color(nightVision, ChatFormatting.DARK_RED);
            color(debuff, ChatFormatting.GREEN);
            color(noAi, ChatFormatting.GREEN);
            require(detailed.indexOf(mindFog) < detailed.indexOf(stupefy) && detailed.indexOf(stupefy) < detailed.indexOf(nightVision),
                    "Stupefy is outside its native tooltip order");
            var missing = only(detailed, "justdirethings.ability.waterbreathing");
            color(missing, ChatFormatting.GRAY);
            require(has(missing, "justdirethings.missingupgrade"), "Missing upgrade is presented as installed");
            require(detailed.indexOf(missing) < detailed.indexOf(debuff) && detailed.indexOf(debuff) < detailed.indexOf(noAi),
                    "Debuff Remover or No AI is outside its native tooltip order");
            var lava = only(detailed, lavaKey);
            color(lava, ChatFormatting.GREEN);
            require(detailed.indexOf(lava) > detailed.indexOf(noAi) && !has(lava, "justdirethings.missingupgrade"),
                    "Lava Repair is out of order or displayed as an installable upgrade");
            require(ItemStack.matches(before, root), "Tooltip changed live state or source history");
            root.set(lavaToggle, false);
            color(only(tooltip(client, root, true, TooltipFlag.NORMAL), lavaKey), ChatFormatting.DARK_RED);
            ToggleableTool.setSetting(root, "stupefy", false);
            color(only(tooltip(client, root, true, TooltipFlag.NORMAL), "justdirethings.ability.stupefy"), ChatFormatting.DARK_RED);
            root.remove(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.STUPEFY));
            var missingStupefy = only(tooltip(client, root, true, TooltipFlag.NORMAL), "justdirethings.ability.stupefy");
            color(missingStupefy, ChatFormatting.GRAY);
            require(has(missingStupefy, "justdirethings.missingupgrade"), "Missing Stupefy is presented as installed");
            ToggleableTool.setSetting(root, "debuffremover", false);
            color(only(tooltip(client, root, true, TooltipFlag.NORMAL), "justdirethings.ability.debuffremover"), ChatFormatting.DARK_RED);
            root.remove(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.DEBUFFREMOVER));
            var missingDebuff = only(tooltip(client, root, true, TooltipFlag.NORMAL), "justdirethings.ability.debuffremover");
            color(missingDebuff, ChatFormatting.GRAY);
            require(has(missingDebuff, "justdirethings.missingupgrade"), "Missing Debuff Remover is presented as installed");
            ToggleableTool.setSetting(root, "noai", false);
            color(only(tooltip(client, root, true, TooltipFlag.NORMAL), "justdirethings.ability.noai"), ChatFormatting.DARK_RED);
            root.remove(JustDireDataComponents.ABILITY_UPGRADE_INSTALLS.get(Ability.NOAI));
            var missingNoAi = only(tooltip(client, root, true, TooltipFlag.NORMAL), "justdirethings.ability.noai");
            color(missingNoAi, ChatFormatting.GRAY);
            require(has(missingNoAi, "justdirethings.missingupgrade"), "Missing No AI is presented as installed");

            root.set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(JustDireDataComponents.FORGE_ENERGY.get(), true)
                    .withHidden(lavaToggle, true));
            require(tooltip(client, root, false, TooltipFlag.NORMAL).stream().noneMatch(line -> has(line, "justdirethings.festored")),
                    "A hidden root component still displays energy");
            require(tooltip(client, root, true, TooltipFlag.NORMAL).stream().noneMatch(line -> has(line, lavaKey)),
                    "A hidden Lava Repair row or source tooltip still displays Lava Repair");
            bars(client, root, 2, 33, 0);
            root.setDamageValue(root.getMaxDamage() / 2);
            bars(client, root, 2, 30, root.getBarWidth());
            setCharge(root, 500_000);
            bars(client, root, 0, -1, root.getBarWidth());
            root.setDamageValue(0);
            bars(client, root, 0, -1, 0);
            setCharge(root, 0);
            bars(client, root, 0, 33, 0);
        }
        only(tooltip(client, source, true, TooltipFlag.NORMAL), "justdirethings.festored");
        var ordinary = MixedHelmetFactory.createPair(new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.IRON_HELMET)).primary();
        require(tooltip(client, ordinary, true, TooltipFlag.NORMAL).stream().noneMatch(line -> has(line, "justdirethings.enabled")),
                "Ordinary mixed helmet displays JDT state");
        bars(client, ordinary, 0, -1, 0);
    }

    private static void siblingBars(Minecraft client, ItemStack boots, ItemStack leggings) {
        for (var root : List.of(boots, leggings)) {
            only(tooltip(client, root, false, TooltipFlag.NORMAL), "justdirethings.festored");
            bars(client, root, 2, 33, 0);
        }
    }

    private static void bars(Minecraft client, ItemStack root, int feWidth, int feRow, int durabilityWidth) {
        var state = new GuiRenderState();
        var before = root.copy();
        new GuiGraphicsExtractor(client, state, 0, 0).itemDecorations(client.font, root, 20, 20);
        var energy = new ArrayList<List<Integer>>();
        var backing = new ArrayList<List<Integer>>();
        var durability = new ArrayList<List<Integer>>();
        state.forEachElement(element -> {
            if (element instanceof ColoredRectangleRenderState rect) {
                var box = rect.bounds();
                var shape = List.of(box.left(), box.top(), box.width(), box.height());
                if (rect.col1() == 0xFF40CFFF) { energy.add(shape); }
                if (rect.col1() == 0xFF000000) { backing.add(shape); }
                if (durabilityWidth > 0 && rect.col1() == (0xFF000000 | root.getBarColor())) { durability.add(shape); }
            }
        }, GuiRenderState.TraverseRange.ALL);
        require(energy.equals(feWidth == 0 ? List.of() : List.of(List.of(22, feRow, feWidth, 1))), "Wrong FE bar rectangles: " + energy);
        require(durability.equals(durabilityWidth == 0 ? List.of() : List.of(List.of(22, 33, durabilityWidth, 1))), "Wrong durability row");
        var expectedBacking = new ArrayList<List<Integer>>();
        if (durabilityWidth > 0) { expectedBacking.add(List.of(22, 33, 13, 2)); }
        if (feRow >= 0) { expectedBacking.add(List.of(22, feRow, 13, 2)); }
        require(backing.size() == expectedBacking.size() && backing.containsAll(expectedBacking), "Wrong bar backing positions: " + backing);
        require(ItemStack.matches(before, root), "Bar drawing changed the item");
    }

    private static List<Component> tooltip(Minecraft client, ItemStack root, boolean shift, TooltipFlag flag) {
        tooltipShift = shift;
        try {
            return root.getTooltipLines(Item.TooltipContext.of(client.level), client.player, flag);
        } finally {
            tooltipShift = null;
        }
    }

    private static Component only(List<Component> tooltip, String key) {
        var matches = tooltip.stream().filter(line -> has(line, key)).toList();
        require(matches.size() == 1, "Expected one " + key + ", found " + matches.size());
        return matches.getFirst();
    }

    private static boolean has(Component line, String key) {
        return line.getContents() instanceof TranslatableContents text && text.getKey().equals(key)
                || line.getSiblings().stream().anyMatch(part -> has(part, key));
    }

    private static void color(Component line, ChatFormatting expected) {
        require(line.getStyle().getColor() != null && line.getStyle().getColor().getValue() == expected.getColor(),
                "Wrong tooltip color for " + line.getString());
    }

    private static void key(int key) {
        NeoForge.EVENT_BUS.post(new InputEvent.Key(new KeyEvent(key, 0, 0), GLFW.GLFW_PRESS));
    }

    private static void mouse(int button) {
        NeoForge.EVENT_BUS.post(new InputEvent.MouseButton.Post(new MouseButtonInfo(button, 0), GLFW.GLFW_PRESS));
    }

    private static void server(Minecraft client, Consumer<ServerPlayer> action) {
        var server = client.getSingleplayerServer();
        pending = server.submit(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
        stage++;
    }
}
