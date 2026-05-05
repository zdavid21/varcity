package hack.skate.client.screens.clickgui.component.impl.settings;

import hack.skate.client.Skate;
import hack.skate.client.config.ColorConfig;
import hack.skate.client.features.settings.impl.KeybindSetting;
import hack.skate.client.screens.clickgui.component.Component;
import hack.skate.client.utils.MinecraftAccess;
import hack.skate.client.utils.RenderUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.awt.*;

public final class KeybindComponent extends Component implements MinecraftAccess {
    private final KeybindSetting setting;

    public KeybindComponent(KeybindSetting setting, float x, float y, float width, float height) {
        super(x, y, width, height);
        this.setting = setting;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        Color bgColor = isHovered(mouseX, mouseY) ? ColorConfig.BACKGROUND_HOVER : ColorConfig.BACKGROUND_DARK;
        RenderUtil.drawRect(context.getMatrices(), x, y, x + width, y + height, bgColor);
        RenderUtil.drawRect(context.getMatrices(), x, y + height - 1, x + width, y + height, ColorConfig.PANEL_BORDER);

        String display = setting.isListening()
                ? setting.getName() + ": Listening..."
                : setting.getName() + ": " + getKeyName(setting.getKey());
        int col = setting.isListening() ? ColorConfig.PRIMARY_ACCENT.getRGB() : ColorConfig.TEXT_WHITE.getRGB();
        Skate.fonts.getArial().renderWithShadow(context.getMatrices(), display, x + 6, y + height / 2 - 5, 8, col);
    }

    @Override
    public void mouseClicked(double mouseX, double mouseY, int button) {
        if (!isHovered((int) mouseX, (int) mouseY)) {
            return;
        }

        if (button == 0) {
            setting.setListening(!setting.isListening());
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    @Override
    public void keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!setting.isListening()) {
            return;
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            setting.setListening(false);
            return;
        }

        if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            setting.setKey(setting.getOriginalKey());
            setting.setListening(false);
            return;
        }

        setting.setKey(keyCode);
        setting.setListening(false);
        mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private String getKeyName(int keyCode) {
        if (keyCode == -1) {
            return "NONE";
        }

        String glfwName = GLFW.glfwGetKeyName(keyCode, 0);
        if (glfwName != null && !glfwName.isEmpty()) {
            return glfwName.toUpperCase();
        }

        return switch (keyCode) {
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "L_SHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "R_SHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "L_CTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "R_CTRL";
            case GLFW.GLFW_KEY_LEFT_ALT -> "L_ALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "R_ALT";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_ENTER -> "ENTER";
            case GLFW.GLFW_KEY_BACKSPACE -> "BACKSPACE";
            case GLFW.GLFW_KEY_ESCAPE -> "ESC";
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_UP -> "UP";
            case GLFW.GLFW_KEY_DOWN -> "DOWN";
            case GLFW.GLFW_KEY_LEFT -> "LEFT";
            case GLFW.GLFW_KEY_RIGHT -> "RIGHT";
            default -> "KEY_" + keyCode;
        };
    }
}
