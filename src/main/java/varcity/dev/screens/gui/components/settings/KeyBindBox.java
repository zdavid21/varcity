package varcity.dev.screens.gui.components.settings;

import varcity.dev.features.settings.Setting;
import varcity.dev.features.settings.impl.KeybindSetting;
import varcity.dev.screens.gui.components.ModuleButton;
import varcity.dev.utils.ColorUtils;
import varcity.dev.utils.RenderUtils;
import varcity.dev.utils.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

import java.awt.*;

public final class KeyBindBox extends RenderableSetting {
    private final KeybindSetting setting;
    private Color currentAlpha;
    private boolean listening = false;

    public KeyBindBox(ModuleButton parent, Setting setting, int offset) {
        super(parent, setting, offset);
        this.setting = (KeybindSetting) setting;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        String keyName = listening ? "..." : formatKeyName(setting.getKey());
        TextRenderer.drawDashboardString(
                setting.getName() + ": " + keyName,
                context,
                parentX() + 6,
                (parentY() + parentOffset() + offset) + 9,
                new Color(245, 245, 245, 255).getRGB()
        );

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
        if (isHovered(mouseX, mouseY) && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && parent.extended && !parent.parent.dragging) {
            listening = !listening;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!parent.extended) return;

        if (mouseOver && keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            setting.setKey(-1);
            listening = false;
            return;
        }

        if (listening) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                listening = false;
                return;
            }
            setting.setKey(keyCode);
            listening = false;
        }

        super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onGuiClose() {
        listening = false;
        super.onGuiClose();
    }

    private static String formatKeyName(int key) {
        if (key <= 0) return "NONE";
        String name = GLFW.glfwGetKeyName(key, 0);
        if (name != null && !name.isBlank()) return name.toUpperCase();
        // Fallback for non-printable keys.
        return "KEY_" + key;
    }
}

