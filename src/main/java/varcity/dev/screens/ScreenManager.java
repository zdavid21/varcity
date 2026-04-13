package varcity.dev.screens;

import varcity.dev.Varcity;
import varcity.dev.screens.gui.ClickGui;
import varcity.dev.utils.Imports;

public class ScreenManager implements Imports {
    private ClickGui clickGuiScreen;
    
    public void initialize() {
        clickGuiScreen = Varcity.INSTANCE != null ? Varcity.INSTANCE.clickGui : new ClickGui();
    }
    
    public void displayClickGUI() {
        if (Varcity.INSTANCE != null) {
            Varcity.INSTANCE.previousScreen = mc.currentScreen;
        }
        mc.setScreen(clickGuiScreen);
    }
    
    public boolean isClickGUIOpen() {
        return mc.currentScreen == clickGuiScreen;
    }
    
    public void closeAllScreens() {
        mc.setScreen(null);
    }
}
