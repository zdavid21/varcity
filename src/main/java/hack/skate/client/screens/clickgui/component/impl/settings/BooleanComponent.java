package hack.skate.client.screens.clickgui.component.impl.settings;

import hack.skate.client.screens.clickgui.component.Component;
import hack.skate.client.utils.MinecraftAccess;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;

import java.awt.*;

import hack.skate.client.Skate;
import hack.skate.client.config.ColorConfig;
import hack.skate.client.features.settings.impl.BoolSetting;
import hack.skate.client.utils.RenderUtil;

public class BooleanComponent extends Component implements MinecraftAccess {
    private final BoolSetting setting;
    
    public BooleanComponent(BoolSetting setting, float x, float y, float width, float height) {
        super(x, y, width, height);
        this.setting = setting;
    }
    
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        Color bgColor = isHovered(mouseX, mouseY) ? ColorConfig.BACKGROUND_HOVER : ColorConfig.BACKGROUND_DARK;
        RenderUtil.drawRect(context.getMatrices(), x, y, x + width, y + height, bgColor);
        RenderUtil.drawRect(context.getMatrices(), x, y + height - 1, x + width, y + height, ColorConfig.PANEL_BORDER);

        float tw = 24;
        float th = 11;
        float tx = x + width - tw - 6;
        float ty = y + (height - th) / 2;
        boolean on = setting.getValue();
        RenderUtil.drawRect(context.getMatrices(), tx, ty, tx + tw, ty + th, on ? ColorConfig.PRIMARY_ACCENT_DIM : ColorConfig.TOGGLE_OFF);
        RenderUtil.drawOutlineRect(context.getMatrices(), tx, ty, tx + tw, ty + th, ColorConfig.PANEL_BORDER);

        float knob = 7;
        float kx = on ? tx + tw - knob - 2 : tx + 2;
        float ky = ty + 2;
        RenderUtil.drawRect(context.getMatrices(), kx, ky, kx + knob, ty + th - 2, ColorConfig.TEXT_WHITE);

        Skate.fonts.getArial().renderWithShadow(context.getMatrices(), setting.getName(), x + 6, y + height / 2 - 5, 8, ColorConfig.TEXT_WHITE.getRGB());
    }
    
    @Override
    public void mouseClicked(double mouseX, double mouseY, int button) {
        if (isHovered((int) mouseX, (int) mouseY) && button == 0) {
            setting.setValue(!setting.getValue());
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }
} 