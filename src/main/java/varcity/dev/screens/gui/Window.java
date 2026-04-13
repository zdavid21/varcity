package varcity.dev.screens.gui;

import varcity.dev.Varcity;
import varcity.dev.features.Category;
import varcity.dev.features.Feature;
import varcity.dev.screens.gui.components.ModuleButton;
import varcity.dev.utils.*;
import varcity.dev.utils.*;
import net.minecraft.client.gui.DrawContext;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public final class Window {
	public List<ModuleButton> moduleButtons = new ArrayList<>();
	public int x;
	public int y;
	// Keep sub-pixel precision for smoother dragging.
	private double xAnim;
	private double yAnim;
	private final int width, height;
	public Color currentColor;
	private final Category category;
	public boolean dragging, extended;
	private int dragX, dragY;
	private int prevX, prevY;
	public ClickGui parent;

	public Window(int x, int y, int width, int height, Category category, ClickGui parent) {
		this.x = x;
		this.y = y;
		this.xAnim = x;
		this.yAnim = y;
		this.width = width;
		this.dragging = false;
		this.extended = true;
		this.height = height;
		this.category = category;
		this.parent = parent;

		this.prevX = x;
		this.prevY = y;

		int offset = height;
		List<Feature> sortedFeatures = new ArrayList<>();
		for (Feature feature : Varcity.featureManager.getFeatures()) {
			if (feature.getCategory() == category) sortedFeatures.add(feature);
		}

		for (Feature feature : sortedFeatures) {
			moduleButtons.add(new ModuleButton(this, feature, offset));
			offset += height;
		}
	}

	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		if (!extended) return;
		
		int toAlpha = 160;

		if (currentColor == null)
			currentColor = new Color(0, 0, 0, 0);
		else currentColor = new Color(0, 0, 0, currentColor.getAlpha());

		if (currentColor.getAlpha() != toAlpha)
			currentColor = ColorUtils.smoothAlphaTransition(0.05F, toAlpha, currentColor);

		Color accent = Utils.getMainColor(255, 0);

		// Modern floating panel.
		int panelX = prevX;
		int panelY = prevY;
		int panelWidth = width;
		int panelHeight = height;
		
		// Calculate total height including all modules
		int totalHeight = height;
		for (ModuleButton btn : moduleButtons) {
			if (btn.extended) {
				totalHeight += (int) btn.animation.getValue();
			} else {
				totalHeight += height;
			}
		}
		
		// Soft shadow.
		RenderUtils.renderRoundedQuad(
				context.getMatrices(),
				new Color(0, 0, 0, 95),
				panelX + 3, panelY + 6,
				panelX + panelWidth + 3, panelY + totalHeight + 6,
				14, 80
		);

		// Main panel background - fully rounded, covers everything.
		RenderUtils.renderRoundedQuad(context.getMatrices(),
			new Color(16, 16, 26, Math.min(240, Math.max(0, currentColor.getAlpha() + 80))),
			panelX, panelY, panelX + panelWidth, panelY + totalHeight, 14, 80);

		// Header strip.
		RenderUtils.renderRoundedQuad(
				context.getMatrices(),
				new Color(20, 20, 32, 210),
				panelX, panelY, panelX + panelWidth, panelY + height,
				14, 14, 0, 0,
				90
		);

		// Category title.
		TextRenderer.drawDashboardString(
				category.name,
				context,
				panelX + 18,
				panelY + 8,
				new Color(245, 245, 250, 255).getRGB()
		);

		updateButtons(delta);

		if (extended) {
			for (ModuleButton moduleButton : moduleButtons)
				moduleButton.render(context, mouseX, mouseY, delta);
		}
	}

	public void keyPressed(int keyCode, int scanCode, int modifiers) {
		for (ModuleButton moduleButton : moduleButtons)
			moduleButton.keyPressed(keyCode, scanCode, modifiers);
	}

	public void onGuiClose() {
		currentColor = null;

		for (ModuleButton moduleButton : moduleButtons)
			moduleButton.onGuiClose();

		dragging = false;
		xAnim = x;
		yAnim = y;
	}


	public boolean isDraggingAlready() {
		for (Window window : ClickGui.frames)
			if(window.dragging)
				return true;

		return false;
	}

	public void mouseClicked(double mouseX, double mouseY, int button) {
		if (!extended) return;
		
		if (isHovered(mouseX, mouseY)) {
			switch (button) {
				case 0: {
					if(!parent.isDraggingAlready()) {
						dragging = true;
						dragX = (int) (mouseX - x);
						dragY = (int) (mouseY - y);
					}
					break;
				}
			}
		}
		if (extended) {
			for (ModuleButton moduleButton : moduleButtons)
				moduleButton.mouseClicked(mouseX, mouseY, button);
		}
	}

	public void mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
		if (extended) {
			for (ModuleButton moduleButton : moduleButtons) {
				moduleButton.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
			}
		}
	}

	public void updateButtons(float delta) {
		int offset = height;

		for(ModuleButton moduleButton : moduleButtons) {
			moduleButton.animation.animate(0.5 * delta, moduleButton.extended ? height * (moduleButton.settings.size() + 1) : height);

			double supHeight = moduleButton.animation.getValue();
			moduleButton.offset = offset;

			offset += (int) supHeight;
		}
	}

	public void mouseReleased(double mouseX, double mouseY, int button) {
		if (button == 0 && dragging)
			dragging = false;

		for (ModuleButton moduleButton : moduleButtons)
			moduleButton.mouseReleased(mouseX, mouseY, button);
	}

	public void mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		prevX = x;
		prevY = y;

		double dy = verticalAmount * 20;
		this.prevY = (int) Math.round(prevY + dy);
		this.setY((int) Math.round(y + dy));
	}

	public int getX() {
		return prevX;
	}

	public int getY() {
		return prevY;
	}

	public void setY(int y) {
		this.y = y;
		this.yAnim = y;
		this.prevY = y;
	}

	public void setX(int x) {
		this.x = x;
		this.xAnim = x;
		this.prevX = x;
	}

	public int getWidth() {
		return width;
	}

	public int getHeight() {
		return height;
	}

	public boolean isHovered(double mouseX, double mouseY) {
		return ((mouseX > x && mouseX < x + width) && (mouseY > y && mouseY < y + height));
	}

	public boolean isPrevHovered(double mouseX, double mouseY) {
		return ((mouseX > prevX && mouseX < prevX + width) && (mouseY > prevY && mouseY < prevY + height));
	}

	public void updatePosition(double mouseX, double mouseY, float delta) {
		prevX = x;
		prevY = y;

		if (dragging) {
			double targetX = mouseX - dragX;
			double targetY = mouseY - dragY;

			xAnim = MathUtils.goodLerp((float) (0.3 * delta), xAnim, targetX);
			yAnim = MathUtils.goodLerp((float) (0.3 * delta), yAnim, targetY);

			x = (int) Math.round(xAnim);
			y = (int) Math.round(yAnim);
		}
	}
}
