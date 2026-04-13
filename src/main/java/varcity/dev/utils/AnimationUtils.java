package varcity.dev.utils;

/**
 * Minimal AnimationUtils port from your {@code varcity2} client.
 * (Varcity2 chooses animation mode from a ClickGUI module; this version keeps it simple.)
 */
public final class AnimationUtils {
    private double value;
    private final double originalValue;
    private double endValue;

    public AnimationUtils(double value) {
        this.value = value;
        this.originalValue = value;
    }

    public double animate(double delta, double end) {
        this.endValue = end;
        // Smooth interpolation; delta is already scaled by caller.
        value = goodLerp(delta, value, end);
        return value;
    }

    public double getValue() {
        return value;
    }

    public double getOriginalValue() {
        return originalValue;
    }

    public double getEndValue() {
        return endValue;
    }

    public double getAnimationProgress() {
        return endValue == 0 ? 1.0 : (value / endValue);
    }

    public void reset(double delta) {
        value = goodLerp(delta, value, originalValue);
    }

    private static double goodLerp(double t, double start, double end) {
        // Clamp t but keep it responsive.
        double tt = Math.max(0.0, Math.min(1.0, t));
        return start + (end - start) * tt;
    }
}

