package varcity.dev.utils;

public final class MathUtils {
    private MathUtils() {}

    public static double goodLerp(float t, double start, double end) {
        float tt = Math.max(0f, Math.min(1f, t));
        return start + (end - start) * tt;
    }

    public static double roundToDecimal(double value, double increment) {
        if (increment <= 0) return value;
        return Math.round(value / increment) * increment;
    }
}

