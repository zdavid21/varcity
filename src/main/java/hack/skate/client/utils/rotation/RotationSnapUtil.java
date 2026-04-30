package hack.skate.client.utils.rotation;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;

public final class RotationSnapUtil {
    private RotationSnapUtil() {
    }

    public static float applyGCD(float intendedYaw, float currentYaw) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.options == null) {
            return intendedYaw;
        }

        float sensitivity = getMouseSensitivityValue(mc);
        float f = sensitivity * 0.6F + 0.2F;
        float gcd = f * f * f * 1.2F;
        if (gcd <= 0.0F) {
            return intendedYaw;
        }

        float delta = MathHelper.wrapDegrees(intendedYaw - currentYaw);
        delta -= delta % gcd;
        return currentYaw + delta;
    }

    private static float getMouseSensitivityValue(MinecraftClient mc) {
        try {
            return ((Double) mc.options.getMouseSensitivity().getValue()).floatValue();
        } catch (Throwable ignored) {
            return 0.5F;
        }
    }
}
