package varcity.dev.screens.gui;

import varcity.dev.Varcity;
import varcity.dev.features.Category;
import varcity.dev.utils.RenderUtils;
import varcity.dev.utils.TextRenderer;
import varcity.dev.utils.Utils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Varcity+ ClickGUI - Horizontal top bar design
 * - Horizontal category bar at top
 * - Drop-down panels below categories
 * - Clean, readable text
 * - No black corners
 */
public final class ClickGui extends Screen {

	public static List<Window> frames;
	public static Color color;
	// Floating, centered header bar.
	private final int topBarHeight = 48;
	private final int topBarMarginTop = 18;
	private final int topBarSideMargin = 20;
	private final int categoryButtonHeight = 28;
	private final int categoryButtonGap = 12;
	private final int categoryButtonPadX = 16;

	private int lastFbWidth = -1;
	private int lastFbHeight = -1;

	public ClickGui() {
		super(Text.empty());

		frames = new ArrayList<>();
		for (final Category category : Category.values()) {
			final Window frame = new Window(0, 0, 320, 32, category, this);
			frame.extended = false; // Start with all panels closed
			frames.add(frame);
		}
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	public boolean isDraggingAlready() {
		for (Window frame : frames) {
			if (frame.dragging) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		final MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.currentScreen != this) return;

		// Some resource packs keep post-processing blur active on custom screens.
		// Force-disable it while ClickGUI is open so the UI stays crisp.
		disableExternalPostBlur(mc);

		// Use the existing theme color.
		color = Utils.getMainColor(255, 0);

		// Draw fullscreen background in normal scaled coordinates first.
		// This avoids oversized/offset dark regions on some GUI scales.
		context.fillGradient(
				0, 0,
				mc.getWindow().getScaledWidth(),
				mc.getWindow().getScaledHeight(),
				new Color(8, 8, 14, 105).getRGB(),
				new Color(12, 8, 18, 130).getRGB()
		);

		// Switch to framebuffer-space projection for panel rendering.
		RenderUtils.unscaledProjection();

		// Convert scaled mouse coords -> framebuffer coords (use double scale factor, no truncation).
		final double scale = mc.getWindow().getScaleFactor();
		mouseX = (int) Math.round(mouseX * scale);
		mouseY = (int) Math.round(mouseY * scale);

		final int fbW0 = mc.getWindow().getFramebufferWidth();
		final int fbH0 = mc.getWindow().getFramebufferHeight();

		// Keep layout centered across resizes / scale changes.
		final int fbW = fbW0;
		final int fbH = fbH0;
		if (fbW != lastFbWidth || fbH != lastFbHeight) {
			lastFbWidth = fbW;
			lastFbHeight = fbH;
			layoutFrames(fbW, fbH);
		} else {
			// Still re-anchor non-dragging frames to keep things centered.
			layoutFrames(fbW, fbH);
		}

		// Render top bar
		renderTopBar(context, mouseX, mouseY, delta);

		super.render(context, mouseX, mouseY, delta);

		for (final Window frame : frames) {
			frame.render(context, mouseX, mouseY, delta);
			frame.updatePosition(mouseX, mouseY, delta);
		}

		RenderUtils.scaledProjection();
	}

	private void layoutFrames(int fbW, int fbH) {
		int barWidth = Math.min(680, fbW - (topBarSideMargin * 2));
		barWidth = Math.max(420, barWidth);
		int barX = (fbW - barWidth) / 2;
		int barY = topBarMarginTop;

		int[] buttonWidths = computeCategoryButtonWidths(barWidth);
		int totalButtonsWidth = totalWidth(buttonWidths, categoryButtonGap);
		int buttonsStartX = barX + (barWidth / 2) - (totalButtonsWidth / 2);
		int buttonsY = barY + (topBarHeight / 2) - (categoryButtonHeight / 2);

		int panelY = barY + topBarHeight + 14;

		int index = 0;
		for (Category category : Category.values()) {
			Window frame = frames.get(index);

			int buttonX = buttonsStartX + prefixWidth(buttonWidths, index, categoryButtonGap);
			int panelX = buttonX + (buttonWidths[index] / 2) - (frame.getWidth() / 2);

			// Clamp so it never renders off-screen.
			panelX = Math.max(12, Math.min(panelX, fbW - frame.getWidth() - 12));

			if (!frame.dragging) {
				frame.setX(panelX);
				frame.setY(panelY);
			}
			index++;
		}
	}

	private void renderTopBar(DrawContext context, int mouseX, int mouseY, float delta) {
		Color accent = Utils.getMainColor(255, 0);

		final MinecraftClient mc = MinecraftClient.getInstance();
		final int fbW = mc.getWindow().getFramebufferWidth();
		int barWidth = Math.min(680, fbW - (topBarSideMargin * 2));
		barWidth = Math.max(420, barWidth);
		int barX = (fbW - barWidth) / 2;
		int barY = topBarMarginTop;

		// Drop shadow (simple layered quads).
		RenderUtils.renderRoundedQuad(context.getMatrices(),
				new Color(0, 0, 0, 90),
				barX + 2, barY + 4, barX + barWidth + 2, barY + topBarHeight + 4,
				14, 90);

		// Header background.
		RenderUtils.renderRoundedQuad(context.getMatrices(),
				new Color(14, 14, 22, 235),
				barX, barY, barX + barWidth, barY + topBarHeight,
				14, 90);

		// Subtle bottom accent.
		context.fillGradient(
				barX + 10, barY + topBarHeight - 2,
				barX + barWidth - 10, barY + topBarHeight,
				new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 140).getRGB(),
				new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 40).getRGB()
		);

		// Title.
		CharSequence title = "Varcity+";
		TextRenderer.drawDashboardString(
				title,
				context,
				barX + 16,
				barY + 12,
				new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 255).getRGB()
		);

		// Category buttons - centered in the header.
		int[] buttonWidths = computeCategoryButtonWidths(barWidth);
		int totalButtonsWidth = totalWidth(buttonWidths, categoryButtonGap);
		int buttonX = barX + (barWidth / 2) - (totalButtonsWidth / 2);
		int buttonY = barY + (topBarHeight / 2) - (categoryButtonHeight / 2);
		int index = 0;
		
		for (Category category : Category.values()) {
			int bw = buttonWidths[index];
			boolean hovered = mouseX > buttonX && mouseX < buttonX + bw &&
					mouseY > buttonY && mouseY < buttonY + categoryButtonHeight;
			boolean selected = frames.get(index).extended;
			
			// Modern button colors.
			Color btnColor;
			if (selected) {
				btnColor = new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 185);
			} else if (hovered) {
				btnColor = new Color(32, 32, 44, 220);
			} else {
				btnColor = new Color(24, 24, 34, 190);
			}

			// Button shadow.
			if (hovered || selected) {
				RenderUtils.renderRoundedQuad(context.getMatrices(),
						new Color(0, 0, 0, 70),
						buttonX + 1, buttonY + 3,
						buttonX + bw + 1, buttonY + categoryButtonHeight + 3,
						10, 90);
			}

			RenderUtils.renderRoundedQuad(
					context.getMatrices(),
					btnColor,
					buttonX, buttonY,
					buttonX + bw, buttonY + categoryButtonHeight,
					10, 120
			);
			
			// Category name - centered
			CharSequence catName = category.name;
			int textWidth = TextRenderer.getDashboardWidth(catName);
			int textX = buttonX + (bw / 2) - (textWidth / 2);
			
			Color textColor = selected ? 
				new Color(255, 255, 255, 255) :
				new Color(195, 195, 205, 255);
			
			TextRenderer.drawDashboardString(catName, context, textX, buttonY + 8, textColor.getRGB());
			
			buttonX += bw + categoryButtonGap;
			index++;
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		mouseX *= (int) MinecraftClient.getInstance().getWindow().getScaleFactor();
		mouseY *= (int) MinecraftClient.getInstance().getWindow().getScaleFactor();

		// Check top bar clicks
		final MinecraftClient mc = MinecraftClient.getInstance();
		final int fbW = mc.getWindow().getFramebufferWidth();
		int barWidth = Math.min(680, fbW - (topBarSideMargin * 2));
		barWidth = Math.max(420, barWidth);
		int barX = (fbW - barWidth) / 2;
		int barY = topBarMarginTop;

		boolean inHeader = mouseX >= barX && mouseX <= (barX + barWidth)
				&& mouseY >= barY && mouseY <= (barY + topBarHeight);

		if (inHeader) {
			int[] buttonWidths = computeCategoryButtonWidths(barWidth);
			int totalButtonsWidth = totalWidth(buttonWidths, categoryButtonGap);
			int buttonX = barX + (barWidth / 2) - (totalButtonsWidth / 2);
			int buttonY = barY + (topBarHeight / 2) - (categoryButtonHeight / 2);
			int index = 0;
			
			for (Window frame : frames) {
				int bw = buttonWidths[index];
				if (mouseX > buttonX && mouseX < buttonX + bw &&
					mouseY > buttonY && mouseY < buttonY + categoryButtonHeight) {
					// Toggle this category
					for (Window f : frames) {
						if (f != frame) f.extended = false;
					}
					frame.extended = !frame.extended;
					return true;
				}
				buttonX += bw + categoryButtonGap;
				index++;
			}
		}

		for (final Window frame : frames) {
			frame.mouseClicked(mouseX, mouseY, button);
		}
		return false;
	}

	private int[] computeCategoryButtonWidths(int barWidth) {
		Category[] cats = Category.values();
		int n = cats.length;
		int[] widths = new int[n];

		int sumDesired = 0;
		for (int i = 0; i < n; i++) {
			int tw = TextRenderer.getDashboardWidth(cats[i].name);
			int desired = Math.max(58, tw + (categoryButtonPadX * 2));
			widths[i] = desired;
			sumDesired += desired;
		}

		int maxUsable = Math.max(0, barWidth - 36); // keep some breathing room inside the rounded bar
		int totalGaps = categoryButtonGap * (n - 1);
		if (sumDesired + totalGaps <= maxUsable) return widths;

		double scale = (maxUsable - totalGaps) / (double) sumDesired;
		scale = Math.max(0.60, Math.min(1.0, scale));

		for (int i = 0; i < n; i++) {
			widths[i] = Math.max(42, (int) Math.floor(widths[i] * scale));
		}
		return widths;
	}

	private static int totalWidth(int[] widths, int gap) {
		if (widths.length == 0) return 0;
		int sum = 0;
		for (int w : widths) sum += w;
		return sum + gap * (widths.length - 1);
	}

	private static int prefixWidth(int[] widths, int idx, int gap) {
		int sum = 0;
		for (int i = 0; i < idx; i++) sum += widths[i] + gap;
		return sum;
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		mouseX *= (int) MinecraftClient.getInstance().getWindow().getScaleFactor();
		mouseY *= (int) MinecraftClient.getInstance().getWindow().getScaleFactor();

		for (final Window frame : frames) {
			frame.mouseReleased(mouseX, mouseY, button);
		}
		return false;
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
		mouseX *= (int) MinecraftClient.getInstance().getWindow().getScaleFactor();
		mouseY *= (int) MinecraftClient.getInstance().getWindow().getScaleFactor();

		for (final Window frame : frames) {
			frame.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		// Scroll disabled - panels stay in fixed position
		return false;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		for (final Window frame : frames) {
			frame.keyPressed(keyCode, scanCode, modifiers);
		}

		if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
			close();
			return true;
		}

		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public void close() {
		onGuiClose();
	}

	public void onGuiClose() {
		MinecraftClient.getInstance().setScreenAndRender(Varcity.INSTANCE.previousScreen);
		for (Window frame : frames) {
			frame.onGuiClose();
		}
	}

	private static void disableExternalPostBlur(MinecraftClient mc) {
		if (mc == null || mc.gameRenderer == null) return;
		try {
			mc.gameRenderer.getClass().getMethod("disablePostProcessor").invoke(mc.gameRenderer);
		} catch (Throwable ignored) {
			// Method name can differ across mappings; safe no-op fallback.
		}
	}
}