package varcity.dev.screens.gui.components.settings;

import varcity.dev.features.settings.Setting;
import varcity.dev.features.settings.impl.FloatSetting;
import varcity.dev.features.settings.impl.IntSetting;
import varcity.dev.screens.gui.components.ModuleButton;
import varcity.dev.utils.*;
import varcity.dev.utils.ColorUtils;
import varcity.dev.utils.MathUtils;
import varcity.dev.utils.TextRenderer;
import varcity.dev.utils.Utils;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.awt.*;
import java.util.Locale;

public final class Slider extends RenderableSetting {
	public boolean dragging;
	public double offsetX;
	public double lerpedOffsetX = 0;

	private final Setting setting;

	public Color currentColor1;
	public Color currentColor2;
	private Color currentAlpha;

    public Slider(ModuleButton parent, Setting setting, int offset) {
		super(parent, setting, offset);
		this.setting = setting;
	}

	@Override
	public void onUpdate() {
        // Keep slider fill vivid so the percent bar is always visible.
        Color accent1 = Utils.getMainColor(255, parent.settings.indexOf(this));
        Color accent2 = Utils.getMainColor(255, parent.settings.indexOf(this) + 1);

		if (currentColor1 == null)
			currentColor1 = new Color(accent1.getRed(), accent1.getGreen(), accent1.getBlue(), 0);
		else currentColor1 = new Color(accent1.getRed(), accent1.getGreen(), accent1.getBlue(), currentColor1.getAlpha());

		if (currentColor2 == null)
			currentColor2 = new Color(accent2.getRed(), accent2.getGreen(), accent2.getBlue(), 0);
		else currentColor2 = new Color(accent2.getRed(), accent2.getGreen(), accent2.getBlue(), currentColor2.getAlpha());

		int toAlpha = 255;

		if (currentColor1.getAlpha() != toAlpha)
			currentColor1 = ColorUtils.smoothAlphaTransition(0.05F, toAlpha, currentColor1);

		if (currentColor2.getAlpha() != toAlpha)
			currentColor2 = ColorUtils.smoothAlphaTransition(0.05F, toAlpha, currentColor2);

		super.onUpdate();
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);

		double value = getValue();
		double min = getMin();
		double max = getMax();
		offsetX = (value - min) / (max - min) * parentWidth();
		lerpedOffsetX = MathUtils.goodLerp((float) (0.5 * delta), lerpedOffsetX, offsetX);
		
		// Track + fill (percent bar)
		int barLeft = parentX() + 6;
		int barRight = parentX() + parentWidth() - 6;
		int barTop = parentY() + offset + parentOffset() + 20;
		int barBottom = parentY() + offset + parentOffset() + parentHeight() - 6;
		int fillRight = (int) Math.round(barLeft + (lerpedOffsetX * ((barRight - barLeft) / (double) parentWidth())));

		// Dark track background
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
		// Colored fill
		context.fillGradient(barLeft, barTop, Math.max(barLeft, Math.min(fillRight, barRight)), barBottom, currentColor1.getRGB(), currentColor2.getRGB());

		TextRenderer.drawDashboardString(setting.getName() + ": " + getDisplayValue(), context, parentX() + 5, (parentY() + parentOffset() + offset) + 9, new Color(245, 245, 245, 255).getRGB());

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
	public void onGuiClose() {
		this.currentColor1 = null;
		this.currentColor2 = null;
		super.onGuiClose();
	}

	private void slide(double mouseX) {
		double a = mouseX - parentX();
		double b = MathHelper.clamp(a / parentWidth(), 0, 1);
		double min = getMin();
		double max = getMax();
		double target = b * (max - min) + min;
		if (setting instanceof FloatSetting fs) {
			fs.setValue((float) target);
		} else if (setting instanceof IntSetting is) {
			is.setValue((int) Math.round(target));
		}
	}

	@Override
	public void keyPressed(int keyCode, int scanCode, int modifiers) {
		if(mouseOver && parent.extended) {
			if(keyCode == GLFW.GLFW_KEY_BACKSPACE)
				{} // no reset behavior for this setting type
		}
		super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public void mouseClicked(double mouseX, double mouseY, int button) {
		if (isHovered(mouseX, mouseY) && button == 0) {
			dragging = true;
			slide(mouseX);
		}
		super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public void mouseReleased(double mouseX, double mouseY, int button) {
		if (dragging && button == 0)
			dragging = false;

		super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public void mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
		if (dragging)
			slide(mouseX);

		super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
	}

	private double getValue() {
		if (setting instanceof FloatSetting fs) return fs.getValue();
		if (setting instanceof IntSetting is) return is.getValue();
		return 0.0;
	}

	private double getMin() {
		if (setting instanceof FloatSetting fs) return fs.getMinValue();
		if (setting instanceof IntSetting is) return is.getMinValue();
		return 0.0;
	}

	private double getMax() {
		if (setting instanceof FloatSetting fs) return fs.getMaxValue();
		if (setting instanceof IntSetting is) return is.getMaxValue();
		return 1.0;
	}

	private String getDisplayValue() {
		if (setting instanceof FloatSetting fs) {
			float inc = fs.getIncrement();
			float value = fs.getValue();
			float rounded = inc > 0 ? Math.round(value / inc) * inc : value;
			int decimals = decimalsForIncrement(inc);
			return String.format(Locale.US, "%." + decimals + "f", rounded);
		}
		if (setting instanceof IntSetting is) return String.valueOf(is.getValue());
		return "";
	}

	private static int decimalsForIncrement(float increment) {
		if (increment <= 0) return 2;
		// Count decimals needed so values match the step (0.1 -> 1, 0.01 -> 2, 0.5 -> 1, 1 -> 0).
		float inc = increment;
		int decimals = 0;
		while (decimals < 6 && Math.abs(inc - Math.round(inc)) > 1e-6f) {
			inc *= 10.0f;
			decimals++;
		}
		return decimals;
	}
}
