package com.korng.client;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.client.input.MouseButtonEvent;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Properties;

public final class KorngClient implements ClientModInitializer {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static final Path CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("korng-client.properties");

    private static KeyMapping toggleHudKey;
    private static KeyMapping settingsKey;
    private static boolean hudEnabled = true;
    private static boolean previousLeft;
    private static boolean previousRight;
    private static int hudX = 8;
    private static int hudY = 8;
    private static boolean showFps = true;
    private static boolean showCps = true;
    private static boolean showPing = true;
    private static boolean showCoords = true;
    private static boolean showArmor = true;
    private static boolean showKeys = true;
    private static boolean showSprint = true;
    private static boolean showHeldItem = true;
    private static boolean showCustomCrosshair = true;

    @Override
    public void onInitializeClient() {
        loadConfig();
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("korngclient", "main"));
        toggleHudKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.korngclient.toggle_hud", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        settingsKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.korngclient.settings", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_CONTROL, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleHudKey.consumeClick()) {
                hudEnabled = !hudEnabled;
                saveConfig();
            }
            while (settingsKey.consumeClick()) client.setScreen(new KorngSettingsScreen());

            if (client.player == null || client.level == null || client.getWindow() == null) {
                previousLeft = false;
                previousRight = false;
                return;
            }
            long window = client.getWindow().handle();
            boolean left = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            boolean right = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
            long now = System.currentTimeMillis();
            if (left && !previousLeft) LEFT_CLICKS.addLast(now);
            if (right && !previousRight) RIGHT_CLICKS.addLast(now);
            previousLeft = left;
            previousRight = right;
            trimClicks(now);
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("korngclient", "pvp_hud"),
                (graphics, deltaTracker) -> {
                    renderHud(graphics, false);
                    renderCustomCrosshair(graphics);
                });
    }

    private static void trimClicks(long now) {
        while (!LEFT_CLICKS.isEmpty() && now - LEFT_CLICKS.peekFirst() > 1000) LEFT_CLICKS.removeFirst();
        while (!RIGHT_CLICKS.isEmpty() && now - RIGHT_CLICKS.peekFirst() > 1000) RIGHT_CLICKS.removeFirst();
    }

    private static int hudHeight() {
        int rows = 1 + (showFps ? 1 : 0) + (showCps ? 1 : 0) + (showPing ? 1 : 0)
                + (showCoords ? 1 : 0) + (showArmor ? 1 : 0) + (showKeys ? 1 : 0) + (showSprint ? 1 : 0);
        return rows * 14 + 8;
    }

    private static void renderHud(GuiGraphics graphics, boolean editorPreview) {
        if ((!editorPreview && (!hudEnabled || MC.player == null || MC.level == null || MC.options.hideGui))) return;
        int width = 174;
        int height = hudHeight();
        int x = hudX;
        int y = hudY;
        graphics.fill(x, y, x + width, y + height, 0xC8101420);
        graphics.fill(x, y, x + 3, y + height, 0xFFFFD34E);
        graphics.fill(x + 3, y, x + width, y + 1, 0x66FFFFFF);

        int tx = x + 10;
        int ty = y + 5;
        draw(graphics, "KORNG CLIENT", tx, ty, 0xFFFFD34E);
        ty += 14;

        if (showFps) {
            draw(graphics, "FPS", tx, ty, 0xFF9AA7BD);
            drawRight(graphics, Integer.toString(MC.getFps()), x + width - 9, ty, 0xFFFFFFFF);
            ty += 14;
        }
        if (showCps) {
            draw(graphics, "CPS  L / R", tx, ty, 0xFF9AA7BD);
            drawRight(graphics, LEFT_CLICKS.size() + " / " + RIGHT_CLICKS.size(), x + width - 9, ty, 0xFFFFFFFF);
            ty += 14;
        }
        if (showPing) {
            draw(graphics, "PING", tx, ty, 0xFF9AA7BD);
            int ping = 0;
            if (MC.player != null && MC.getConnection() != null && MC.getConnection().getPlayerInfo(MC.player.getUUID()) != null)
                ping = MC.getConnection().getPlayerInfo(MC.player.getUUID()).getLatency();
            drawRight(graphics, MC.player == null ? "--" : ping + " ms", x + width - 9, ty, 0xFFFFFFFF);
            ty += 14;
        }
        if (showCoords) {
            draw(graphics, "XYZ", tx, ty, 0xFF9AA7BD);
            String coords = MC.player == null ? "-- -- --" : MC.player.blockPosition().getX() + " "
                    + MC.player.blockPosition().getY() + " " + MC.player.blockPosition().getZ();
            drawRight(graphics, coords, x + width - 9, ty, 0xFFFFFFFF);
            ty += 14;
        }
        if (showArmor) {
    draw(graphics, "ARMOR", tx, ty, 0xFF9AA7BD);
    int armor = 0;

    if (MC.player != null) {
    EquipmentSlot[] slots = {
        EquipmentSlot.HEAD,
        EquipmentSlot.CHEST,
        EquipmentSlot.LEGS,
        EquipmentSlot.FEET
    };

    for (EquipmentSlot slot : slots) {
        if (!MC.player.getItemBySlot(slot).isEmpty()) {
            armor++;
        }
    }
}

    drawRight(graphics, MC.player == null ? "-- / 4" : armor + " / 4",
            x + width - 9, ty, 0xFFFFFFFF);
    ty += 14;
} 
        if (showKeys) {
            draw(graphics, "KEYS", tx, ty, 0xFF9AA7BD);
            String keys = (MC.options.keyUp.isDown() ? "W" : "·") + " "
                    + (MC.options.keyLeft.isDown() ? "A" : "·") + " "
                    + (MC.options.keyDown.isDown() ? "S" : "·") + " "
                    + (MC.options.keyRight.isDown() ? "D" : "·");
            drawRight(graphics, keys, x + width - 9, ty, 0xFFFFFFFF);
            ty += 14;
        }
        if (showSprint) {
            draw(graphics, "SPRINT", tx, ty, 0xFF9AA7BD);
            boolean sprinting = MC.player != null && MC.player.isSprinting();
            drawRight(graphics, MC.player == null ? "--" : sprinting ? "ON" : "OFF", x + width - 9, ty,
                    sprinting ? 0xFF55E6A5 : 0xFFFF7777);
            ty += 14;
        }
        if (showHeldItem) {
            draw(graphics, "HELD ITEM", tx, ty, 0xFF9AA7BD);
            String held = "Empty";
            if (MC.player != null) {
                var stack = MC.player.getMainHandItem();
                if (!stack.isEmpty()) {
                    held = stack.getHoverName().getString();
                    if (stack.isDamageableItem()) {
                        int remaining = Math.max(0, 100 * (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage());
                        held += " " + remaining + "%";
                    }
                }
            }
            if (held.length() > 20) held = held.substring(0, 19) + "…";
            drawRight(graphics, held, x + width - 9, ty, 0xFFFFFFFF);
        }
    }

    private static void renderCustomCrosshair(GuiGraphics graphics) {
        if (!showCustomCrosshair || !hudEnabled || MC.player == null || MC.options.hideGui
                || MC.options.getCameraType().isFirstPerson() == false) return;
        int cx = MC.getWindow().getGuiScaledWidth() / 2;
        int cy = MC.getWindow().getGuiScaledHeight() / 2;
        int color = 0xFFFFD34E;
        // Small, clean four-part crosshair with a one-pixel dark outline.
        graphics.fill(cx - 1, cy - 5, cx + 2, cy - 2, 0xCC101420);
        graphics.fill(cx - 1, cy + 2, cx + 2, cy + 5, 0xCC101420);
        graphics.fill(cx - 5, cy - 1, cx - 2, cy + 2, 0xCC101420);
        graphics.fill(cx + 2, cy - 1, cx + 5, cy + 2, 0xCC101420);
        graphics.fill(cx, cy - 4, cx + 1, cy - 2, color);
        graphics.fill(cx, cy + 2, cx + 1, cy + 4, color);
        graphics.fill(cx - 4, cy, cx - 2, cy + 1, color);
        graphics.fill(cx + 2, cy, cx + 4, cy + 1, color);
    }

    private static void draw(GuiGraphics graphics, String text, int x, int y, int color) {
        graphics.drawString(MC.font, text, x, y, color, true);
    }

    private static void drawRight(GuiGraphics graphics, String text, int right, int y, int color) {
        graphics.drawString(MC.font, text, right - MC.font.width(text), y, color, true);
    }

    private static void loadConfig() {
        if (!Files.exists(CONFIG_FILE)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(CONFIG_FILE)) {
            p.load(in);
            hudEnabled = Boolean.parseBoolean(p.getProperty("hud.enabled", "true"));
            hudX = Integer.parseInt(p.getProperty("hud.x", "8"));
            hudY = Integer.parseInt(p.getProperty("hud.y", "8"));
            showFps = Boolean.parseBoolean(p.getProperty("feature.fps", "true"));
            showCps = Boolean.parseBoolean(p.getProperty("feature.cps", "true"));
            showPing = Boolean.parseBoolean(p.getProperty("feature.ping", "true"));
            showCoords = Boolean.parseBoolean(p.getProperty("feature.coords", "true"));
            showArmor = Boolean.parseBoolean(p.getProperty("feature.armor", "true"));
            showKeys = Boolean.parseBoolean(p.getProperty("feature.keys", "true"));
            showSprint = Boolean.parseBoolean(p.getProperty("feature.sprint", "true"));
            showHeldItem = Boolean.parseBoolean(p.getProperty("feature.held_item", "true"));
            showCustomCrosshair = Boolean.parseBoolean(p.getProperty("feature.crosshair", "true"));
        } catch (IOException | NumberFormatException ignored) {
            System.err.println("[KORNG CLIENT] Could not read config; using defaults.");
        }
    }

    private static void saveConfig() {
        Properties p = new Properties();
        p.setProperty("hud.enabled", Boolean.toString(hudEnabled));
        p.setProperty("hud.x", Integer.toString(hudX));
        p.setProperty("hud.y", Integer.toString(hudY));
        p.setProperty("feature.fps", Boolean.toString(showFps));
        p.setProperty("feature.cps", Boolean.toString(showCps));
        p.setProperty("feature.ping", Boolean.toString(showPing));
        p.setProperty("feature.coords", Boolean.toString(showCoords));
        p.setProperty("feature.armor", Boolean.toString(showArmor));
        p.setProperty("feature.keys", Boolean.toString(showKeys));
        p.setProperty("feature.sprint", Boolean.toString(showSprint));
        p.setProperty("feature.held_item", Boolean.toString(showHeldItem));
        p.setProperty("feature.crosshair", Boolean.toString(showCustomCrosshair));
        try {
            Files.createDirectories(CONFIG_FILE.getParent());
            try (OutputStream out = Files.newOutputStream(CONFIG_FILE)) {
                p.store(out, "KORNG CLIENT settings");
            }
        } catch (IOException e) {
            System.err.println("[KORNG CLIENT] Could not save config: " + e.getMessage());
        }
    }

    private static final class KorngSettingsScreen extends Screen {
        private boolean dragging;
        private double dragOffsetX;
        private double dragOffsetY;

        private KorngSettingsScreen() {
            super(Component.literal("KORNG CLIENT Settings"));
        }

        @Override
        protected void init() {
            int buttonWidth = 150;
            int gap = 8;
            int left = (width - (buttonWidth * 2 + gap)) / 2;
            int top = height - 128;
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(featureLabel("FPS", showFps), b -> toggle(0))
                    .bounds(left, top, buttonWidth, 20).build());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(featureLabel("CPS", showCps), b -> toggle(1))
                    .bounds(left + buttonWidth + gap, top, buttonWidth, 20).build());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(featureLabel("PING", showPing), b -> toggle(2))
                    .bounds(left, top + 24, buttonWidth, 20).build());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(featureLabel("COORDINATES", showCoords), b -> toggle(3))
                    .bounds(left + buttonWidth + gap, top + 24, buttonWidth, 20).build());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(featureLabel("ARMOR", showArmor), b -> toggle(4))
                    .bounds(left, top + 48, buttonWidth, 20).build());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(featureLabel("KEYSTROKES", showKeys), b -> toggle(5))
                    .bounds(left + buttonWidth + gap, top + 48, buttonWidth, 20).build());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(featureLabel("SPRINT", showSprint), b -> toggle(6))
                    .bounds(left, top + 72, buttonWidth, 20).build());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(featureLabel("HELD ITEM", showHeldItem), b -> toggle(7))
                    .bounds(left + buttonWidth + gap, top + 72, buttonWidth, 20).build());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(featureLabel("CROSSHAIR", showCustomCrosshair), b -> toggle(8))
                    .bounds(left, top + 96, buttonWidth, 20).build());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(
                    Component.literal(hudEnabled ? "HUD: ON" : "HUD: OFF"), b -> {
                        hudEnabled = !hudEnabled;
                        b.setMessage(Component.literal(hudEnabled ? "HUD: ON" : "HUD: OFF"));
                        saveConfig();
                    }).bounds(left + buttonWidth + gap, top + 96, buttonWidth, 20).build());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal("DONE"), b -> onClose())
                    .bounds((width - 120) / 2, height - 27, 120, 20).build());
        }

        private Component featureLabel(String name, boolean enabled) {
            return Component.literal(name + ": " + (enabled ? "ON" : "OFF"));
        }

        private void toggle(int feature) {
            switch (feature) {
                case 0 -> showFps = !showFps;
                case 1 -> showCps = !showCps;
                case 2 -> showPing = !showPing;
                case 3 -> showCoords = !showCoords;
                case 4 -> showArmor = !showArmor;
                case 5 -> showKeys = !showKeys;
                case 6 -> showSprint = !showSprint;
                case 7 -> showHeldItem = !showHeldItem;
                case 8 -> showCustomCrosshair = !showCustomCrosshair;
            }
            saveConfig();
            clearWidgets();
            init();
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            renderBackground(graphics, mouseX, mouseY, delta);
            graphics.drawCenteredString(font, "KORNG CLIENT  •  HUD EDITOR", width / 2, 18, 0xFFFFD34E);
            graphics.drawCenteredString(font, "Drag the HUD panel to move it. Changes save automatically.", width / 2, 34, 0xFFE1E7F0);
            renderHud(graphics, true);
            graphics.drawString(font, "FEATURES", (width - 308) / 2, height - 143, 0xFFFFD34E);
            super.render(graphics, mouseX, mouseY, delta);
        }

                @Override
public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    double mouseX = event.x();
    double mouseY = event.y();
    int button = event.button();

    if (button == 0 && mouseX >= hudX && mouseX <= hudX + 174
            && mouseY >= hudY && mouseY <= hudY + 100) {
        dragging = true;
        dragOffsetX = mouseX - hudX;
        dragOffsetY = mouseY - hudY;
        return true;
    }

    return super.mouseClicked(event, doubleClick);
}

@Override
public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
    double mouseX = event.x();
    double mouseY = event.y();

    if (dragging && event.button() == 0) {
        hudX = Math.max(0, Math.min(width - 174, (int) (mouseX - dragOffsetX)));
        hudY = Math.max(48, Math.min(height - 100, (int) (mouseY - dragOffsetY)));
        return true;
    }

    return super.mouseDragged(event, dragX, dragY);
}

@Override
public boolean mouseReleased(MouseButtonEvent event) {
    if (event.button() == 0 && dragging) {
        dragging = false;
        saveConfig();
        return true;
    }

    return super.mouseReleased(event);
}
    }
}
