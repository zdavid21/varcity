package hack.skate.client.screens.clickgui.component;

import hack.skate.client.features.Category;
import hack.skate.client.utils.MinecraftAccess;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;

import java.util.ArrayList;
import java.util.List;

import hack.skate.client.Skate;
import hack.skate.client.config.ColorConfig;
import hack.skate.client.features.Feature;
import hack.skate.client.screens.clickgui.component.impl.ModuleButton;
import hack.skate.client.utils.RenderUtil;

public class Panel extends Component implements MinecraftAccess {
    private static final float MODULE_ROW_HEIGHT = 18.0F;

    private final Category category;
    private final List<ModuleButton> moduleButtons = new ArrayList<>();
    private boolean dragging;
    private float dragX, dragY;
    private boolean expanded = true;

    public Panel(Category category, float x, float y, float width, float height, List<Feature> features) {
        super(x, y, width, height);
        this.category = category;

        float moduleY = y + height;
        int row = 0;
        for (Feature feature : features) {
            if (feature.getCategory() == category) {
                ModuleButton moduleButton = new ModuleButton(feature, x, moduleY, width, MODULE_ROW_HEIGHT, row++, this::updatePositions);
                moduleButtons.add(moduleButton);
                moduleY += MODULE_ROW_HEIGHT;
            }
        }
    }

    private void updatePositions() {
        float moduleY = y + height;
        for (ModuleButton button : moduleButtons) {
            button.updatePosition(x, moduleY);
            moduleY += button.getHeight();
            if (button.isExpanded()) {
                moduleY += button.getSettingsHeight();
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (dragging) {
            x = mouseX - dragX;
            y = mouseY - dragY;
            x = Math.max(2, Math.min(x, mc.getWindow().getScaledWidth() - width - 2));
            y = Math.max(2, Math.min(y, mc.getWindow().getScaledHeight() - height - 2));
        }

        updatePositions();

        float totalHeight = expanded ? getExpandedHeight() : height;

        if (expanded && totalHeight > height) {
            RenderUtil.drawRect(context.getMatrices(), x, y + height, x + width, y + totalHeight, ColorConfig.PANEL_CONTENT);
        }

        RenderUtil.drawGradientRectVertical(context.getMatrices(), x, y, x + width, y + height, ColorConfig.PANEL_HEADER_TOP, ColorConfig.PANEL_HEADER_BOTTOM);
        RenderUtil.drawRect(context.getMatrices(), x, y, x + 3, y + height, ColorConfig.PRIMARY_ACCENT_SEMI_TRANSPARENT);
        RenderUtil.drawRect(context.getMatrices(), x, y + height - 1, x + width, y + height, ColorConfig.PRIMARY_ACCENT_DIM);

        Skate.fonts.getArial().renderWithShadow(context.getMatrices(), category.name, x + 8, y + height / 2 - 5, 9, ColorConfig.TEXT_WHITE.getRGB());

        String indicator = expanded ? "-" : "+";
        Skate.fonts.getArial().renderWithShadow(context.getMatrices(), indicator, x + width - 12, y + height / 2 - 5, 9, ColorConfig.TEXT_MUTED.getRGB());

        if (expanded) {
            for (ModuleButton button : moduleButtons) {
                button.render(context, mouseX, mouseY, delta);
            }
        }

        RenderUtil.drawOutlineRect(context.getMatrices(), x, y, x + width, y + totalHeight, ColorConfig.PANEL_BORDER);
        RenderUtil.drawOutlineRect(context.getMatrices(), x + 0.5f, y + 0.5f, x + width - 0.5f, y + totalHeight - 0.5f, ColorConfig.PANEL_BORDER_GLOW);
    }

    @Override
    public void mouseClicked(double mouseX, double mouseY, int button) {
        if (isHovered((int) mouseX, (int) mouseY)) {
            if (button == 0) {
                dragging = true;
                dragX = (float) mouseX - x;
                dragY = (float) mouseY - y;
            } else if (button == 1) {
                expanded = !expanded;
                mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            }
        }

        if (expanded) {
            for (ModuleButton moduleButton : moduleButtons) {
                moduleButton.mouseClicked(mouseX, mouseY, button);
            }
        }
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            dragging = false;
        }

        if (expanded) {
            for (ModuleButton moduleButton : moduleButtons) {
                moduleButton.mouseReleased(mouseX, mouseY, button);
            }
        }
    }

    @Override
    public void keyPressed(int keyCode, int scanCode, int modifiers) {
        if (expanded) {
            for (ModuleButton moduleButton : moduleButtons) {
                moduleButton.keyPressed(keyCode, scanCode, modifiers);
            }
        }
    }

    public float getExpandedHeight() {
        if (!expanded) return height;

        float totalHeight = height;
        for (ModuleButton button : moduleButtons) {
            totalHeight += button.getHeight();
            if (button.isExpanded()) {
                totalHeight += button.getSettingsHeight();
            }
        }

        return totalHeight;
    }
}
