package hack.skate.client.screens.clickgui;

import hack.skate.client.config.ColorConfig;
import hack.skate.client.features.Category;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

import hack.skate.client.Skate;
import hack.skate.client.screens.clickgui.component.Panel;
import hack.skate.client.utils.RenderUtil;

public class ClickGuiScreen extends Screen {
    private final List<Panel> panels = new ArrayList<>();
    private static final float PANEL_WIDTH = 112.0F;
    private static final float PANEL_HEADER_HEIGHT = 20.0F;
    private static final float PANEL_GAP = 10.0F;

    public ClickGuiScreen() {
        super(Text.literal(""));

        float totalWidth = (Category.values().length * PANEL_WIDTH) + ((Category.values().length - 1) * PANEL_GAP);
        float startX = Math.max(8.0F, (MinecraftClient.getInstance().getWindow().getScaledWidth() - totalWidth) / 2.0F);
        float panelX = startX;
        for (Category category : Category.values()) {
            Panel panel = new Panel(category, panelX, 18.0F, PANEL_WIDTH, PANEL_HEADER_HEIGHT, Skate.featureManager.getFeatures());
            panels.add(panel);
            panelX += PANEL_WIDTH + PANEL_GAP;
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        int sw = MinecraftClient.getInstance().getWindow().getScaledWidth();
        int sh = MinecraftClient.getInstance().getWindow().getScaledHeight();
        RenderUtil.drawRect(context.getMatrices(), 0, 0, sw, sh, ColorConfig.OVERLAY_SCRIM);

        for (Panel panel : panels) {
            panel.render(context, mouseX, mouseY, delta);
        }
    }
    
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Panel panel : panels) {
            panel.mouseClicked(mouseX, mouseY, button);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
    
    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        for (Panel panel : panels) {
            panel.mouseReleased(mouseX, mouseY, button);
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }
    
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        for (Panel panel : panels) {
            panel.keyPressed(keyCode, scanCode, modifiers);
        }
        
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    
    @Override
    public boolean shouldPause() {
        return false;
    }
}
