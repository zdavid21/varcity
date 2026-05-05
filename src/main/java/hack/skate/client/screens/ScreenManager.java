package hack.skate.client.screens;

import hack.skate.client.screens.clickgui.ClickGuiScreen;
import hack.skate.client.utils.MinecraftAccess;

public class ScreenManager implements MinecraftAccess {
    private ClickGuiScreen clickGuiScreen;

    public void initialize() {
        // Delay GUI construction until first open; window is not ready during early init.
        clickGuiScreen = null;
    }

    public void displayClickGUI() {
        if (clickGuiScreen == null) {
            clickGuiScreen = new ClickGuiScreen();
        }
        mc.setScreen(clickGuiScreen);
    }

    public boolean isClickGUIOpen() {
        return clickGuiScreen != null && mc.currentScreen == clickGuiScreen;
    }

    public void closeAllScreens() {
        mc.setScreen(null);
    }
}
