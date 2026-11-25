package games.alejandrocoria.mismatchedhelmets.test;

import games.alejandrocoria.mismatchedhelmets.composition.MixedHelmetFactory;
import games.alejandrocoria.mismatchedhelmets.config.CompositionRules;
import games.alejandrocoria.mismatchedhelmets.content.HelmetsContent;
import games.alejandrocoria.mismatchedhelmets.content.MixedHelmetStructure;
import games.alejandrocoria.mismatchedthings.api.tooltip.TooltipSeparator;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static games.alejandrocoria.mismatchedhelmets.test.StructureChecks.require;

final class TooltipClient {
    private enum Stage { WORLD, PANEL, CAPTURE, DONE }

    private static final String KEY = "tooltip.mismatchedhelmets.mixed_helmet.";
    private static Stage stage = Stage.WORLD;
    private static int ticks;
    private static TooltipScene scene;
    private static volatile boolean captured;
    private static volatile Exception captureFailure;

    private TooltipClient() {
    }

    static void tick(Minecraft client) {
        if (stage == Stage.DONE) {
            return;
        }
        try {
            require(++ticks < 1_200, "Helmet tooltip fixture timed out at " + stage);
            require(GLFW.glfwGetWindowAttrib(client.getWindow().handle(), GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE
                            && client.options.getSoundSourceVolume(SoundSource.MASTER) == 0,
                    "The tooltip test client became visible or audible");
            if (captureFailure != null) {
                throw new AssertionError("Helmet tooltip capture failed", captureFailure);
            }

            switch (stage) {
                case WORLD -> {
                    if (client.level != null && client.player != null && client.screen == null && client.getOverlay() == null) {
                        scene = new TooltipScene(verify(client));
                        client.setScreen(scene);
                        stage = Stage.PANEL;
                    }
                }
                case PANEL -> {
                    if (scene.frames >= 12) {
                        Screenshot.takeScreenshot(client.getMainRenderTarget(), image -> {
                            try (image) {
                                image.writeToFile(Path.of("tooltips.png"));
                                captured = true;
                            } catch (Exception failure) {
                                captureFailure = failure;
                            }
                        });
                        stage = Stage.CAPTURE;
                    }
                }
                case CAPTURE -> {
                    if (captured) {
                        Files.writeString(Path.of("tooltips.ok"), "Normal and advanced helmet tooltips passed\n");
                        stage = Stage.DONE;
                        client.stop();
                    }
                }
                case DONE -> {
                }
            }
        } catch (Exception | AssertionError failure) {
            failure.printStackTrace();
            stage = Stage.DONE;
            client.stop();
        }
    }

    private static ItemStack verify(Minecraft client) {
        var registries = client.level.registryAccess();
        var context = Item.TooltipContext.of(client.level);
        var respiration = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.RESPIRATION);
        var turtle = new ItemStack(Items.TURTLE_HELMET);
        turtle.enchant(respiration, 3);
        var iron = new ItemStack(Items.IRON_HELMET);
        iron.set(DataComponents.CUSTOM_NAME, Component.literal("Trail helmet"));
        iron.set(DataComponents.TRIM, new ArmorTrim(
                registries.lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.GOLD),
                registries.lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.SENTRY)));
        var trimLines = new ArrayList<Component>();
        iron.addToTooltip(DataComponents.TRIM, context, TooltipDisplay.DEFAULT, trimLines::add, TooltipFlag.NORMAL);
        require(!trimLines.isEmpty(), "The native trim tooltip fixture has no description");

        var pair = MixedHelmetFactory.createPair(turtle, iron, CompositionRules.defaults());
        for (var root : List.of(pair.primary(), pair.inverse())) {
            root.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            root.enchant(respiration, 2);
            root.setDamageValue(17);
            var original = root.copy();
            var data = MixedHelmetStructure.validData(root).orElseThrow();
            for (var flag : List.of(TooltipFlag.NORMAL, TooltipFlag.ADVANCED)) {
                client.options.advancedItemTooltips = flag.isAdvanced();
                var lines = Screen.getTooltipFromItem(client, root);
                int left = index(lines, KEY + "left");
                int right = index(lines, KEY + "right");
                int firstSeparator = lines.indexOf(TooltipSeparator.INSTANCE);
                int lastSeparator = lines.lastIndexOf(TooltipSeparator.INSTANCE);
                require(left == 1 && left < firstSeparator && firstSeparator < right && right < lastSeparator
                                && lines.stream().filter(TooltipSeparator.class::isInstance).count() == 2,
                        "Helmet source sections are not ordered");
                require(lines.get(left).getString().contains(data.left().source().getItemName().getString())
                                && lines.get(right).getString().contains(data.right().source().getItemName().getString()),
                        "Natural source identities were lost");
                require(lines.containsAll(trimLines), "Source lost its native trim presentation");
                require(lines.indexOf(Enchantment.getFullname(respiration, 2)) > lastSeparator
                                && !lines.contains(Enchantment.getFullname(respiration, 3)),
                        "Historical source enchantment leaked or replaced live root");
                require(index(lines, "item.modifiers.head") > lastSeparator, "Armor modifiers left the native root section");

                if (flag.isAdvanced()) {
                    requireSourceId(lines, left + 1, data.left().source());
                    requireSourceId(lines, right + 1, data.right().source());
                    require(count(lines, "item.components") == 1 && count(lines, "item.durability") == 1,
                            "Source diagnostics duplicated the root diagnostics");
                } else {
                    require(lines.stream().noneMatch(line -> line.getString().equals("minecraft:turtle_helmet")
                            || line.getString().equals("minecraft:iron_helmet")), "Source IDs appeared without F3+H");
                }
            }
            require(ItemStack.matches(root, original), "Tooltip generation mutated the helmet");
        }

        client.options.advancedItemTooltips = false;
        var bare = new ItemStack(BuiltInRegistries.ITEM.getValue(HelmetsContent.MIXED_HELMET_ID));
        var lines = Screen.getTooltipFromItem(client, bare);
        require(index(lines, KEY + "invalid") >= 0 && index(lines, KEY + "bare_hint") >= 0,
                "A bare helmet lost its diagnostic workbench hint");
        var malformed = pair.primary().copy();
        malformed.remove(DataComponents.EQUIPPABLE);
        lines = Screen.getTooltipFromItem(client, malformed);
        require(index(lines, KEY + "invalid") >= 0 && index(lines, KEY + "bare_hint") < 0 && index(lines, KEY + "left") < 0,
                "A malformed helmet appeared usable in its tooltip");
        return pair.primary();
    }

    private static void requireSourceId(List<Component> lines, int position, ItemStack source) {
        String id = BuiltInRegistries.ITEM.getKey(source.getItem()).toString();
        require(lines.get(position).getString().equals(id)
                        && TextColor.fromLegacyFormat(ChatFormatting.DARK_GRAY).equals(lines.get(position).getStyle().getColor())
                        && lines.stream().filter(line -> line.getString().equals(id)).count() == 1,
                "Advanced source ID placement/color changed: " + id);
    }

    private static long count(List<Component> lines, String key) {
        return lines.stream().filter(line -> hasKey(line, key)).count();
    }

    private static int index(List<Component> lines, String key) {
        for (int index = 0; index < lines.size(); index++) {
            if (hasKey(lines.get(index), key)
                    || lines.get(index).getSiblings().stream().anyMatch(sibling -> hasKey(sibling, key))) {
                return index;
            }
        }
        return -1;
    }

    private static boolean hasKey(Component line, String key) {
        return line.getContents() instanceof TranslatableContents text && text.getKey().equals(key);
    }

    private static final class TooltipScene extends Screen {
        private final ItemStack root;
        private int frames;

        private TooltipScene(ItemStack root) {
            super(Component.literal("Mixed helmet tooltip"));
            this.root = root;
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            Minecraft.getInstance().options.advancedItemTooltips = frames >= 6;
            graphics.fill(0, 0, width, height, 0xFF20252C);
            graphics.item(root, 20, 24);
            graphics.setTooltipForNextFrame(font, root, 40, 28);
            frames++;
        }
    }
}
