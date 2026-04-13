package varcity.dev.utils;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import varcity.dev.Varcity;

import static varcity.dev.utils.Imports.mc;

/**
 * Centralized GUI text rendering.
 * Prefers the MSDF font atlas when available, otherwise falls back to Minecraft's font.
 */
public final class TextRenderer {
    private TextRenderer() {}

    private static final float GUI_FONT_SIZE = 9f;

    public static void drawDashboardString(CharSequence string, DrawContext context, int x, int y, int color) {
        drawMinecraftText(string, context, x, y, color);
    }

    public static int getDashboardWidth(CharSequence string) {
        return getWidth(string);
    }

    public static int getWidth(CharSequence string) {
        if (string == null) return 0;
        final String s = string.toString();
        return mc.textRenderer.getWidth(s);
    }

    public static void drawMinecraftText(CharSequence string, DrawContext context, int x, int y, int color) {
        if (string == null) return;
        final String s = string.toString();
        // Shadow improves readability and looks less "vanilla" without requiring extra font assets.
        context.drawText(mc.textRenderer, s, x, y, color, true);
    }

    public static void drawCenteredDashboardString(CharSequence string, DrawContext context, int x, int y, int color) {
        if (string == null) return;
        int w = getDashboardWidth(string);
        drawDashboardString(string, context, x - (w / 2), y, color);
    }
}

