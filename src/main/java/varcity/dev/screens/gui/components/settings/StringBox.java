package varcity.dev.screens.gui.components.settings;

import varcity.dev.features.settings.Setting;
import varcity.dev.screens.gui.components.ModuleButton;
import varcity.dev.utils.ColorUtils;
import varcity.dev.utils.RenderUtils;
import varcity.dev.utils.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import java.awt.*;

public final class StringBox extends RenderableSetting {
    private final Setting setting;
    private Color currentAlpha;

    public StringBox(ModuleButton parent, Setting setting, int offset) {
        super(parent, setting, offset);
        this.setting = setting;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        TextRenderer.drawDashboardString(setting.getName(), context, parentX() + 9 ,(parentY() + parentOffset() + offset) + 9, new Color(245, 245, 245, 255).getRGB());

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
        // String editing isn't supported by the current `features.settings` model.
        super.mouseClicked(mouseX, mouseY, button);
    }

}
