package varcity.dev.screens.gui.components.settings;

import varcity.dev.features.settings.Setting;
import varcity.dev.features.settings.impl.ModeSetting;
import varcity.dev.screens.gui.components.ModuleButton;
import varcity.dev.utils.ColorUtils;
import varcity.dev.utils.RenderUtils;
import varcity.dev.utils.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

import java.awt.*;

public final class ModeBox extends RenderableSetting {
	public final ModeSetting setting;
	private Color currentAlpha;

	public ModeBox(ModuleButton parent, Setting setting, int offset) {
		super(parent, setting, offset);
		this.setting = (ModeSetting) setting;
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);

		int nameOffset = parentX() + 6;
		TextRenderer.drawDashboardString(setting.getName() + ": ", context, nameOffset, (parentY() + parentOffset() + offset) + 9, new Color(245, 245, 245, 255).getRGB());
		nameOffset += TextRenderer.getDashboardWidth(setting.getName() + ": ");

		int modeOffset = nameOffset;

		TextRenderer.drawDashboardString(setting.currentEnumName(), context, modeOffset, (parentY() + parentOffset() + offset) + 9, new Color(245, 245, 245, 255).getRGB());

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
				setting.setEnumByNumber(0);
		}
		super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public void mouseClicked(double mouseX, double mouseY, int button) {
		if (isHovered(mouseX, mouseY) && button == GLFW.GLFW_MOUSE_BUTTON_LEFT)
			setting.increaseEnum();

		super.mouseClicked(mouseX, mouseY, button);
	}
}
