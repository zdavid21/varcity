package varcity.dev.utils;

import java.awt.Color;

public class ColorUtils {

    /**
     * Smoothly transitions current alpha toward target alpha.
     * Ported behavior from varcity2 (used heavily in their ClickGUI).
     */
    public static Color smoothAlphaTransition(float speed, int targetAlpha, Color current) {
        if (current == null) current = new Color(0, 0, 0, 0);
        int a = current.getAlpha();
        int ta = Math.max(0, Math.min(255, targetAlpha));
        float s = Math.max(0f, Math.min(1f, speed));
        int na = (int) (a + (ta - a) * s);
        return new Color(current.getRed(), current.getGreen(), current.getBlue(), na);
    }
    
    /**
     * Creates a rainbow color that changes over time
     */
    public static int rainbow(int delay) {
        float hue = (System.currentTimeMillis() + delay) % 3000.0f / 3000.0f;
        return Color.HSBtoRGB(hue, 0.8f, 1.0f);
    }
    
    /**
     * Creates a rainbow color with custom saturation and brightness
     */
    public static int rainbow(int delay, float saturation, float brightness) {
        float hue = (System.currentTimeMillis() + delay) % 3000.0f / 3000.0f;
        return Color.HSBtoRGB(hue, saturation, brightness);
    }
    
    /**
     * Fades between two colors
     */
    public static int fade(int color1, int color2, float factor) {
        if (factor > 1.0f) factor = 1.0f;
        if (factor < 0.0f) factor = 0.0f;
        
        int r1 = (color1 >> 16) & 0xFF;
        int g1 = (color1 >> 8) & 0xFF;
        int b1 = color1 & 0xFF;
        int a1 = (color1 >> 24) & 0xFF;
        
        int r2 = (color2 >> 16) & 0xFF;
        int g2 = (color2 >> 8) & 0xFF;
        int b2 = color2 & 0xFF;
        int a2 = (color2 >> 24) & 0xFF;
        
        int r = (int) (r1 + (r2 - r1) * factor);
        int g = (int) (g1 + (g2 - g1) * factor);
        int b = (int) (b1 + (b2 - b1) * factor);
        int a = (int) (a1 + (a2 - a1) * factor);
        
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
    
    /**
     * Creates a color from RGBA values
     */
    public static int getColor(int r, int g, int b, int a) {
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
    
    /**
     * Creates a color from RGB values (alpha = 255)
     */
    public static int getColor(int r, int g, int b) {
        return getColor(r, g, b, 255);
    }
    
    /**
     * Gets red component from color
     */
    public static int getRed(int color) {
        return (color >> 16) & 0xFF;
    }
    
    /**
     * Gets green component from color
     */
    public static int getGreen(int color) {
        return (color >> 8) & 0xFF;
    }
    
    /**
     * Gets blue component from color
     */
    public static int getBlue(int color) {
        return color & 0xFF;
    }
    
    /**
     * Gets alpha component from color
     */
    public static int getAlpha(int color) {
        return (color >> 24) & 0xFF;
    }
    
    /**
     * Sets alpha component of color
     */
    public static int setAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }
    
    /**
     * Creates a health-based color (green to red)
     */
    public static int getHealthColor(float health, float maxHealth) {
        float percentage = health / maxHealth;
        
        if (percentage > 0.5f) {
            // Green to yellow
            float factor = (percentage - 0.5f) * 2.0f;
            return fade(getColor(255, 255, 0), getColor(0, 255, 0), factor);
        } else {
            // Yellow to red
            float factor = percentage * 2.0f;
            return fade(getColor(255, 0, 0), getColor(255, 255, 0), factor);
        }
    }
    
    /**
     * Creates a distance-based color (close = bright, far = dim)
     */
    public static int getDistanceColor(double distance, double maxDistance) {
        float factor = (float) (1.0 - (distance / maxDistance));
        if (factor < 0.0f) factor = 0.0f;
        if (factor > 1.0f) factor = 1.0f;
        
        int baseColor = getColor(255, 255, 255);
        int dimColor = getColor(100, 100, 100);
        
        return fade(dimColor, baseColor, factor);
    }
} 