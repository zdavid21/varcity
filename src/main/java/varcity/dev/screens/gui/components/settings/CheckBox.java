package varcity.dev.screens.gui.components.settings;

import varcity.dev.features.settings.Setting;
import varcity.dev.features.settings.impl.BoolSetting;
import varcity.dev.screens.gui.components.ModuleButton;
import varcity.dev.utils.ColorUtils;
import varcity.dev.utils.RenderUtils;
import varcity.dev.utils.TextRenderer;
import varcity.dev.utils.Utils;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

import java.awt.*;

public final class CheckBox extends RenderableSetting {
	private final BoolSetting setting;
	private Color currentAlpha;

	public CheckBox(ModuleButton parent, Setting setting, int offset) {
		super(parent, setting, offset);
		this.setting = (BoolSetting) setting;
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);

		int nameOffset = parentX() + 31;
		CharSequence chars = setting.getName();

		TextRenderer.drawDashboardString(chars, context, nameOffset, (parentY() + parentOffset() + offset) + 9, new Color(245, 245, 245, 255).getRGB());

		context.fillGradient((parentX() + 5), (parentY() + parentOffset() + offset) + 5, (parentX() + 25), (parentY() + parentOffset() + offset + parentHeight()) - 5, Utils.getMainColor(255, parent.settings.indexOf(this)).getRGB(), Utils.getMainColor(255, parent.settings.indexOf(this) + 1).getRGB());
		RenderUtils.renderRoundedQuad(
				context.getMatrices(),
				Color.darkGray,
				(parentX() + 7),
				(parentY() + parentOffset() + offset) + 7,
				(parentX() + 23),
				(parentY() + parentOffset() + offset + parentHeight()) - 7,
				4,
				40
		);
		boolean enabled = Boolean.TRUE.equals(setting.getValue());
		context.fillGradient((parentX() + 9), (parentY() + parentOffset() + offset) + 9, (parentX() + 21), (parentY() + parentOffset() + offset + parentHeight()) - 9,
				enabled ? Utils.getMainColor(255, parent.settings.indexOf(this)).getRGB() : Color.darkGray.getRGB(),
				enabled ? Utils.getMainColor(255, parent.settings.indexOf(this) + 1).getRGB() : Color.darkGray.getRGB());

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
	public void keyPressed(int keyCode, int scanCode, int modifiers) {
		if(mouseOver && parent.extended) {
			if(keyCode == GLFW.GLFW_KEY_BACKSPACE)
				{} // no reset behavior for this setting type
		}

		super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public void mouseClicked(double mouseX, double mouseY, int button) {
		if (isHovered(mouseX, mouseY) && button == GLFW.GLFW_MOUSE_BUTTON_LEFT)
			setting.setValue(!Boolean.TRUE.equals(setting.getValue()));

		super.mouseClicked(mouseX, mouseY, button);
	}
}
