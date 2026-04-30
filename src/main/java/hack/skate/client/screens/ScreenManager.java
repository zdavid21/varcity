package hack.skate.client.screens;

import hack.skate.client.screens.clickgui.ClickGuiScreen;
import hack.skate.client.utils.MinecraftAccess;

public class ScreenManager implements MinecraftAccess {
    private ClickGuiScreen clickGuiScreen;
    
    public void initialize() {
        clickGuiScreen = new ClickGuiScreen();
    }
    
    public void displayClickGUI() {
        mc.setScreen(clickGuiScreen);
    }
    
    public boolean isClickGUIOpen() {
        return mc.currentScreen == clickGuiScreen;
    }
    
    public void closeAllScreens() {
        mc.setScreen(null);
    }
}
