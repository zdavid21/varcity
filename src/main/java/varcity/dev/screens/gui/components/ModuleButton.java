package varcity.dev.screens.gui.components;

import com.mojang.blaze3d.systems.RenderSystem;
import varcity.dev.features.Feature;
import varcity.dev.features.settings.Setting;
import varcity.dev.features.settings.impl.BoolSetting;
import varcity.dev.features.settings.impl.FloatSetting;
import varcity.dev.features.settings.impl.IntSetting;
import varcity.dev.features.settings.impl.KeybindSetting;
import varcity.dev.features.settings.impl.ModeSetting;
import varcity.dev.features.settings.impl.RangeSetting;
import varcity.dev.screens.gui.Window;
import varcity.dev.screens.gui.components.settings.*;
import varcity.dev.utils.*;
import varcity.dev.utils.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import static varcity.dev.Varcity.mc;

public final class ModuleButton {
	public List<RenderableSetting> settings = new ArrayList<>();
	public Window parent;
	public Feature module;
	public int offset;
	public boolean extended;
	public int settingOffset;
	public Color currentColor;
	public Color defaultColor = Color.WHITE;
	public Color currentAlpha;
	public AnimationUtils animation = new AnimationUtils(0);

	public ModuleButton(Window parent, Feature module, int offset) {
		this.parent = parent;
		this.module = module;
		this.offset = offset;
		this.extended = false;

		settingOffset = parent.getHeight();
		for (Setting setting : module.getSettings()) {
			if (setting instanceof BoolSetting) {
				settings.add(new CheckBox(this, setting, settingOffset));
			} else if (setting instanceof IntSetting || setting instanceof FloatSetting) {
				settings.add(new Slider(this, setting, settingOffset));
			} else if (setting instanceof KeybindSetting) {
				settings.add(new KeyBindBox(this, setting, settingOffset));
			} else if (setting instanceof ModeSetting) {
				settings.add(new ModeBox(this, setting, settingOffset));
			} else if (setting instanceof RangeSetting) {
				settings.add(new MinMaxSlider(this, setting, settingOffset));
			}

			settingOffset += parent.getHeight();
		}
	}

	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		if (parent.getY() + offset > MinecraftClient.getInstance().getWindow().getHeight())
			return;

		for (RenderableSetting renderableSetting : settings)
			renderableSetting.onUpdate();

		if (currentColor == null)
			currentColor = new Color(0, 0, 0, 0);
		else currentColor = new Color(0, 0, 0, currentColor.getAlpha());

		int toAlpha = 160;

		currentColor = ColorUtils.smoothAlphaTransition(0.05F, toAlpha, currentColor);

		Color accent = Utils.getMainColor(255, 0);

		// Module row background.
		if (parent.moduleButtons.get(parent.moduleButtons.size() - 1) != this) {
			RenderUtils.renderRoundedQuad(context.getMatrices(), currentColor,
				parent.getX(), parent.getY() + offset, parent.getX() + parent.getWidth(), 
				parent.getY() + parent.getHeight() + offset, 0, 0, 0, 0, 80);
		} else {
			RenderUtils.renderRoundedQuad(context.getMatrices(), currentColor, 
				parent.getX(), parent.getY() + offset, parent.getX() + parent.getWidth(), 
				parent.getY() + parent.getHeight() + offset, 0, 0, 12, 12, 80);
		}

		// Enabled indicator (clean, subtle accent).
		if (module.isEnabled()) {
			context.fill(
					parent.getX() + 10,
					parent.getY() + offset + 8,
					parent.getX() + 12,
					parent.getY() + offset + parent.getHeight() - 8,
					new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 240).getRGB()
			);
		}

		CharSequence nameChars = module.getName();
		if (nameChars == null || nameChars.length() == 0)
			nameChars = module.getClass().getSimpleName();

		int textX = parent.getX() + 18;

		// Module name - MUCH brighter for readability
		Color textColor = module.isEnabled() ? 
			new Color(255, 255, 255, 255) :
			new Color(205, 205, 215, 255);
		
		TextRenderer.drawDashboardString(nameChars, context, textX, parent.getY() + offset + 5, textColor.getRGB());

		renderHover(context, mouseX, mouseY, delta);
		renderSettings(context, mouseX, mouseY, delta);

		for(RenderableSetting renderableSetting : settings)
			if(extended) renderableSetting.renderDescription(context, mouseX, mouseY, delta);

		if (isHovered(mouseX, mouseY) && !parent.dragging) {
			CharSequence chars = module.getDescription();
			if (chars == null || chars.length() == 0)
				chars = "";

			int tw = TextRenderer.getDashboardWidth(chars);

			int tooltipX = parent.getX() + parent.getWidth() + 10;
			int tooltipY = parent.getY() + offset;

			// Sleek tooltip - rounder
			RenderUtils.renderRoundedQuad(
					context.getMatrices(),
					new Color(10, 10, 18, 250),
					tooltipX,
					tooltipY,
					tooltipX + tw + 20,
					tooltipY + 28,
					10,
					10
			);
			
			context.fill(tooltipX, tooltipY + 3, tooltipX + 3, tooltipY + 25,
				new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 255).getRGB());

			TextRenderer.drawDashboardString(chars, context, tooltipX + 10, tooltipY + 10, 
				new Color(210, 210, 220, 255).getRGB());
		}
	}

	private void renderHover(DrawContext context, int mouseX, int mouseY, float delta) {
		if (!parent.dragging) {
			boolean hovered = isHovered(mouseX, mouseY);
			boolean enabled = module.isEnabled();

			// Subtle hover wash; slightly stronger when enabled.
			Color hoverColor = enabled ?
					new Color(255, 255, 255, 18) :
					new Color(255, 255, 255, 12);

			int toHoverAlpha = hovered ? hoverColor.getAlpha() : 0;

			if (currentAlpha == null)
				currentAlpha = new Color(hoverColor.getRed(), hoverColor.getGreen(), hoverColor.getBlue(), toHoverAlpha);
			else currentAlpha = new Color(hoverColor.getRed(), hoverColor.getGreen(), hoverColor.getBlue(), currentAlpha.getAlpha());

			if (currentAlpha.getAlpha() != toHoverAlpha)
				currentAlpha = ColorUtils.smoothAlphaTransition(0.05F, toHoverAlpha, currentAlpha);

			RenderUtils.renderRoundedQuad(
					context.getMatrices(),
					currentAlpha,
					parent.getX(),
					parent.getY() + offset,
					parent.getX() + parent.getWidth(),
					parent.getY() + parent.getHeight() + offset,
					8,
					60
			);
		}
	}

	private void renderSettings(DrawContext context, int mouseX, int mouseY, float delta) {
		int scissorX = parent.getX();
		// Scissor uses framebuffer-space coordinates; the GUI is rendered in framebuffer-space too.
		int scissorY = (int) (mc.getWindow().getFramebufferHeight() - (parent.getY() + offset + animation.getValue()));
		int scissorWidth = parent.getWidth();
		int scissorHeight = (int) animation.getValue();

		RenderSystem.enableScissor(scissorX, scissorY, scissorWidth, scissorHeight);

		for (RenderableSetting renderableSetting : settings)
			if(animation.getValue() > parent.getHeight())
				renderableSetting.render(context, mouseX, mouseY, delta);

		for (RenderableSetting renderableSetting : settings) {
			if(animation.getValue() > parent.getHeight()) {
				if (renderableSetting instanceof Slider slider) {
					RenderUtils.renderCircle(context.getMatrices(), new Color(0, 0, 0, 170), (slider.parentX() + (Math.max(slider.lerpedOffsetX, 2.5))), slider.parentY() + slider.offset + slider.parentOffset() + 27.5, 6, 15);
					RenderUtils.renderCircle(context.getMatrices(), slider.currentColor1.brighter(), (slider.parentX() + (Math.max(slider.lerpedOffsetX, 2.5))) , slider.parentY() + slider.offset + slider.parentOffset() + 27.5, 5, 15);

				} else if (renderableSetting instanceof MinMaxSlider slider) {
					RenderUtils.renderCircle(context.getMatrices(), new Color(0, 0, 0, 170), (slider.parentX() + (Math.max(slider.lerpedOffsetMinX, 2.5))), slider.parentY() + slider.offset + slider.parentOffset() + 27.5, 6, 15);
					RenderUtils.renderCircle(context.getMatrices(), slider.currentColor1.brighter(), (slider.parentX() + (Math.max(slider.lerpedOffsetMinX, 2.5))), slider.parentY() + slider.offset + slider.parentOffset() + 27.5, 5, 15);

					RenderUtils.renderCircle(context.getMatrices(), new Color(0, 0, 0, 170), (slider.parentX() + (Math.max(slider.lerpedOffsetMaxX, 2.5))), slider.parentY() + slider.offset + slider.parentOffset() + 27.5, 6, 15);
					RenderUtils.renderCircle(context.getMatrices(), slider.currentColor1.brighter(), (slider.parentX() + (Math.max(slider.lerpedOffsetMaxX, 2.5))), slider.parentY() + slider.offset + slider.parentOffset() + 27.5, 5, 15);
				}
			}
		}

		RenderSystem.disableScissor();
	}

	public void onExtend() {
		for(ModuleButton moduleButton : parent.moduleButtons) {
			moduleButton.extended = false;
		}
	}

	public void keyPressed(int keyCode, int scanCode, int modifiers) {
		for (RenderableSetting setting : settings)
			setting.keyPressed(keyCode, scanCode, modifiers);
	}

	public void mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
		if (extended)
			for (RenderableSetting renderableSetting : settings)
				renderableSetting.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
	}

	public void mouseClicked(double mouseX, double mouseY, int button) {
		if (isHovered(mouseX, mouseY)) {
			if (button == 0)
				module.toggle();

			if (button == 1) {
				if (module.getSettings().isEmpty()) return;
				if (!extended)
					onExtend();

				extended = !extended;
			}
		}
		if (extended) {
			for (RenderableSetting renderableSetting : settings) {
				renderableSetting.mouseClicked(mouseX, mouseY, button);
			}
		}
	}

	public void onGuiClose() {
		this.currentAlpha = null;
		this.currentColor = null;

		for (RenderableSetting renderableSetting : settings)
			renderableSetting.onGuiClose();
	}

	public void mouseReleased(double mouseX, double mouseY, int button) {
		for (RenderableSetting renderableSetting : settings)
			renderableSetting.mouseReleased(mouseX, mouseY, button);
	}

	public boolean isHovered(double mouseX, double mouseY) {
		return mouseX > parent.getX()
				&& mouseX < parent.getX() + parent.getWidth()
				&& mouseY > parent.getY() + offset
				&& mouseY < parent.getY() + offset + parent.getHeight();
	}
}