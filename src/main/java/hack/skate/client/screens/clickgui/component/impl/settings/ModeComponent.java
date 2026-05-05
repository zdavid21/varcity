package hack.skate.client.screens.clickgui.component.impl.settings;

import hack.skate.client.screens.clickgui.component.Component;
import hack.skate.client.utils.MinecraftAccess;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;

import java.awt.*;

import hack.skate.client.Skate;
import hack.skate.client.config.ColorConfig;
import hack.skate.client.features.settings.impl.ModeSetting;
import hack.skate.client.utils.RenderUtil;

public class ModeComponent extends Component implements MinecraftAccess {
    private final ModeSetting setting;
    
    public ModeComponent(ModeSetting setting, float x, float y, float width, float height) {
        super(x, y, width, height);
        this.setting = setting;
    }
    
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        Color bgColor = isHovered(mouseX, mouseY) ? ColorConfig.BACKGROUND_HOVER : ColorConfig.BACKGROUND_DARK;
        RenderUtil.drawRect(context.getMatrices(), x, y, x + width, y + height, bgColor);
        RenderUtil.drawRect(context.getMatrices(), x, y + height - 1, x + width, y + height, ColorConfig.PANEL_BORDER);

        String prefix = setting.getName() + ": ";
        float fs = 8;
        float tx = x + 6;
        float ty = y + height / 2 - 5;
        Skate.fonts.getArial().renderWithShadow(context.getMatrices(), prefix, tx, ty, fs, ColorConfig.TEXT_MUTED.getRGB());
        float pw = Skate.fonts.getArial().getWidth(prefix, fs);
        Skate.fonts.getArial().renderWithShadow(context.getMatrices(), setting.getValue(), tx + pw, ty, fs, ColorConfig.PRIMARY_ACCENT.getRGB());
    }
    
    @Override
    public void mouseClicked(double mouseX, double mouseY, int button) {
        if (isHovered((int) mouseX, (int) mouseY) && button == 0) {
            setting.cycle();
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }
} 