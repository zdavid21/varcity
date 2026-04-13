package varcity.dev.screens.gui.components.settings;

import varcity.dev.features.settings.Setting;
import varcity.dev.features.settings.impl.RangeSetting;
import varcity.dev.screens.gui.components.ModuleButton;
import varcity.dev.utils.ColorUtils;
import varcity.dev.utils.MathUtils;
import varcity.dev.utils.RenderUtils;
import varcity.dev.utils.TextRenderer;
import varcity.dev.utils.Utils;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.awt.*;
import java.util.Locale;

public final class MinMaxSlider extends RenderableSetting {
    public boolean draggingMin;
    public boolean draggingMax;

    public double offsetMinX;
    public double offsetMaxX;

    public double lerpedOffsetMinX = parentX();
    public double lerpedOffsetMaxX = parentX() + parentWidth();

    public RangeSetting setting;

    public Color currentColor1;
    public Color currentColor2;
    private Color currentAlpha;

    public MinMaxSlider(ModuleButton parent, Setting setting, int offset) {
        super(parent, setting, offset);
        this.setting = (RangeSetting) setting;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        MatrixStack matrices = context.getMatrices();

        offsetMinX = setting.getMinPercentage() * parentWidth();
        offsetMaxX = setting.getMaxPercentage() * parentWidth();

        lerpedOffsetMinX = MathUtils.goodLerp((float) (0.5 * delta), lerpedOffsetMinX, offsetMinX);
        lerpedOffsetMaxX = MathUtils.goodLerp((float) (0.5 * delta), lerpedOffsetMaxX, offsetMaxX);

        String minV = formatFloat(setting.getMinValue(), setting.getIncrement());
        String maxV = formatFloat(setting.getMaxValue(), setting.getIncrement());
        CharSequence str = setting.getName() + ": " + (setting.getMinValue() == setting.getMaxValue() ? minV : minV + " - " + maxV);

        // Track + range fill
        int barLeft = parentX() + 6;
        int barRight = parentX() + parentWidth() - 6;
        int barTop = parentY() + offset + parentOffset() + 20;
        int barBottom = parentY() + offset + parentOffset() + parentHeight() - 6;

        int minX = (int) Math.round(barLeft + (lerpedOffsetMinX * ((barRight - barLeft) / (double) parentWidth())));
        int maxX = (int) Math.round(barLeft + (lerpedOffsetMaxX * ((barRight - barLeft) / (double) parentWidth())));
        minX = Math.max(barLeft, Math.min(minX, barRight));
        maxX = Math.max(barLeft, Math.min(maxX, barRight));
        if (maxX < minX) { int t = maxX; maxX = minX; minX = t; }

        RenderUtils.renderRoundedQuad(
                context.getMatrices(),
                new Color(0, 0, 0, 110),
                barLeft,
                barTop,
                barRight,
                barBottom,
                5,
                40
        );
        context.fillGradient(minX, barTop, maxX, barBottom, currentColor1.getRGB(), currentColor2.getRGB());

        float scalable = 0.8F;
        matrices.push();
        matrices.scale(scalable, scalable, 1);
        TextRenderer.drawDashboardString(str, context, (int) ((parentX() + 5) / scalable), (int) (((parentY() + parentOffset() + offset) + 9) / scalable), new Color(245, 245, 245, 255).getRGB());
        matrices.scale(1, 1, 1);
        matrices.pop();

        if (!parent.parent.dragging) {
            int toHoverAlpha = isHovered(mouseX, mouseY) ? 15 : 0;

            if (currentAlpha == null)
                currentAlpha = new Color(255, 255, 255, toHoverAlpha);
            else currentAlpha = new Color(255, 255, 255, currentAlpha.getAlpha());

            if (currentAlpha.getAlpha() != toHoverAlpha)
                currentAlpha = ColorUtils.smoothAlphaTransition(0.05F, toHoverAlpha, currentAlpha);

            RenderUtils.renderRoundedQuad(
                    context.getMatrices(),
                    currentAlpha,
                    parentX(),
                    parentY() + parentOffset() + offset,
                    parentX() + parentWidth(),
                    parentY() + parentOffset() + offset + parentHeight(),
                    8,
                    60
            );
        }
    }

    @Override
    public void mouseClicked(double mouseX, double mouseY, int button) {
        if(button == 0) {
            if (isHoveredMin(mouseX, mouseY) || isMouseInMin(mouseX, mouseY)) {
                draggingMin = true;
                slideMin(mouseX);
            } else if(isHoveredMax(mouseX, mouseY) || isMouseInMax(mouseX, mouseY)) {
                draggingMax = true;
                slideMax(mouseX);
            }
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void keyPressed(int keyCode, int scanCode, int modifiers) {
        if(mouseOver && keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            // Reset not supported by this setting implementation.
        }

        super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean isHoveredMin(double mouseX, double mouseY) {
        return isHovered(mouseX, mouseY)
                && mouseX > parentX() + offsetMinX - 4
                && mouseX < parentX() + offsetMinX + 4;
    }

    public boolean isHoveredMax(double mouseX, double mouseY) {
        return isHovered(mouseX, mouseY)
                && mouseX > parentX() + offsetMaxX - 4
                && mouseX < parentX() + offsetMaxX + 4;
    }

    public double getLength() {
        return lerpedOffsetMaxX - lerpedOffsetMinX;
    }

    public boolean isMouseInMin(double mouseX, double mouseY) {
        return isHovered(mouseX, mouseY)
                && (mouseX <= parentX() + offsetMinX
                || mouseX < parentX() + offsetMinX + (getLength() / 2));
    }

    public boolean isMouseInMax(double mouseX, double mouseY) {
        return isHovered(mouseX, mouseY)
                && (mouseX > parentX() + offsetMaxX
                || mouseX > parentX() + offsetMinX + (getLength() / 2));
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY, int button) {
        if(button == 0) {
            if (draggingMin)
                draggingMin = false;

            if(draggingMax)
                draggingMax = false;
        }
        super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if(draggingMin)
            slideMin(mouseX);

        if(draggingMax && !draggingMin)
            slideMax(mouseX);
        super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public void onGuiClose() {
        this.currentColor1 = null;
        this.currentColor2 = null;
        super.onGuiClose();
    }

    private void slideMin(double mouseX) {
        double a = mouseX - parentX();
        double b = MathHelper.clamp(a / parentWidth(), 0, 1);
        float target = (float) (b * (setting.getUpperBound() - setting.getLowerBound()) + setting.getLowerBound());
        setting.setMinValue(Math.max(setting.getLowerBound(), Math.min(setting.getMaxValue(), target)));
    }

    private void slideMax(double mouseX) {
        double a = mouseX - parentX();
        double b = MathHelper.clamp(a / parentWidth(), 0, 1);
        float target = (float) (b * (setting.getUpperBound() - setting.getLowerBound()) + setting.getLowerBound());
        setting.setMaxValue(Math.min(setting.getUpperBound(), Math.max(setting.getMinValue(), target)));
    }

    @Override
    public void onUpdate() {
        Color clr = Utils.getMainColor(255, parent.settings.indexOf(this));
        Color clr2 = Utils.getMainColor(255, parent.settings.indexOf(this) + 1);
        if (currentColor1 == null)
            currentColor1 = new Color(clr.getRed(), clr.getGreen(), clr.getBlue(), 0);
        else currentColor1 = new Color(clr.getRed(), clr.getGreen(), clr.getBlue(), currentColor1.getAlpha());

        if (currentColor2 == null)
            currentColor2 = new Color(clr2.getRed(), clr2.getGreen(), clr2.getBlue(), 0);
        else currentColor2 = new Color(clr2.getRed(), clr2.getGreen(), clr2.getBlue(), currentColor2.getAlpha());

        int toAlpha = 255;

        if (currentColor1.getAlpha() != toAlpha)
            currentColor1 = ColorUtils.smoothAlphaTransition(0.05F, toAlpha, currentColor1);

        if (currentColor2.getAlpha() != toAlpha)
            currentColor2 = ColorUtils.smoothAlphaTransition(0.05F, toAlpha, currentColor2);

        if(draggingMin)
            draggingMax = false;

        if(setting.getMinValue() > setting.getMaxValue()) setting.setMaxValue(setting.getMinValue());
        if(setting.getMaxValue() < setting.getMinValue()) setting.setMinValue(setting.getMaxValue());

        super.onUpdate();
    }

    private static String formatFloat(float value, float increment) {
        float inc = increment;
        float rounded = inc > 0 ? Math.round(value / inc) * inc : value;
        int decimals = decimalsForIncrement(inc);
        return String.format(Locale.US, "%." + decimals + "f", rounded);
    }

    private static int decimalsForIncrement(float increment) {
        if (increment <= 0) return 2;
        float inc = increment;
        int decimals = 0;
        while (decimals < 6 && Math.abs(inc - Math.round(inc)) > 1e-6f) {
            inc *= 10.0f;
            decimals++;
        }
        return decimals;
    }
}
