package varcity.dev.screens.gui.components.settings;

import varcity.dev.features.settings.Setting;
import varcity.dev.screens.gui.components.ModuleButton;
import varcity.dev.utils.ColorUtils;
import varcity.dev.utils.RenderUtils;
import varcity.dev.utils.TextRenderer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.awt.*;

public abstract class RenderableSetting {
	public MinecraftClient mc = MinecraftClient.getInstance();
	public ModuleButton parent;
	public Setting setting;
	public int offset;
	public Color currentColor;
	public boolean mouseOver;
	int x;
	int y;
	int width;
	int height;

	public RenderableSetting(ModuleButton parent, Setting setting, int offset) {
		this.parent = parent;
		this.setting = setting;
		this.offset = offset;

		this.x = parentX();
		this.y = parentY() + parentOffset() + offset;
		this.width = parentX() + parentWidth();
		this.height = parentY() + parentOffset() + offset + parentHeight();
	}

	public int parentX() {
		return parent.parent.getX();
	}

	public int parentY() {
		return parent.parent.getY();
	}

	public int parentWidth() {
		return parent.parent.getWidth();
	}

	public int parentHeight() {
		return parent.parent.getHeight();
	}

	public int parentOffset() {
		return parent.offset;
	}

	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		updateMouseOver(mouseX, mouseY);
		this.x = parentX();
		this.y = parentY() + parentOffset() + offset;
		this.width = parentX() + parentWidth();
		this.height = parentY() + parentOffset() + offset + parentHeight();

		RenderUtils.renderRoundedQuad(
				context.getMatrices(),
				currentColor,
				x,
				y,
				width,
				height,
				8,
				60
		);
	}

	private void updateMouseOver(double mouseX, double mouseY) {
		this.mouseOver = isHovered(mouseX, mouseY);
	}

	public void renderDescription(DrawContext context, int mouseX, int mouseY, float delta) {
		// Feature settings don't provide a description in this codebase.
		if (false) {
			CharSequence chars = "";

			int tw = TextRenderer.getDashboardWidth(chars);

			// Tooltip near cursor, clamped to screen.
			int padX = 10;
			int padY = 8;
			int boxW = tw + (padX * 2);
			int boxH = 24;

			int fbW = mc.getWindow().getFramebufferWidth();
			int fbH = mc.getWindow().getFramebufferHeight();

			int x1 = mouseX + 12;
			int y1 = mouseY + 12;
			int x2 = x1 + boxW;
			int y2 = y1 + boxH;

			if (x2 > fbW - 8) {
				x2 = fbW - 8;
				x1 = x2 - boxW;
			}
			if (y2 > fbH - 8) {
				y2 = fbH - 8;
				y1 = y2 - boxH;
			}

			RenderUtils.renderRoundedQuad(
					context.getMatrices(),
					new Color(10, 10, 18, 245),
					x1,
					y1,
					x2,
					y2,
					10,
					90
			);

			TextRenderer.drawDashboardString(chars, context, x1 + padX, y1 + 9, new Color(220, 220, 230, 255).getRGB());
		}
	}

	public void onGuiClose() {
		this.currentColor = null;
	}

	public void keyPressed(int keyCode, int scanCode, int modifiers) {
	}

	public boolean isHovered(double mouseX, double mouseY) {
		return mouseX > parentX()
				&& mouseX < parentX() + parentWidth()
				&& mouseY > offset + parentOffset() + parentY()
				&& mouseY < offset + parentOffset() + parentY() + parentHeight();
	}

	public void onUpdate() {
		if (currentColor == null)
			currentColor = new Color(0, 0, 0, 0);
		else currentColor = new Color(0, 0, 0, currentColor.getAlpha());

		int toAlpha = 120;

		if (currentColor.getAlpha() != toAlpha)
			currentColor = ColorUtils.smoothAlphaTransition(0.05F, toAlpha, currentColor);
	}

	public void mouseClicked(double mouseX, double mouseY, int button) {
	}

	public void mouseReleased(double mouseX, double mouseY, int button) {
	}

	public void mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
	}
}