package varcity.dev.utils;

import java.awt.*;

/**
 * Minimal Utils port from your {@code varcity2} client.
 * Only includes what the ClickGUI needs.
 */
public final class Utils {
    private Utils() {}

    public static Color getMainColor(int alpha, int increment) {
        // Varcity2 uses a solid green theme.
        return new Color(85, 255, 85, Math.max(0, Math.min(255, alpha)));
    }
}

