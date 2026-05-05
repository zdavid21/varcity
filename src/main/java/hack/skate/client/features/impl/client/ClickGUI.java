package hack.skate.client.features.impl.client;

import hack.skate.client.Skate;
import hack.skate.client.features.Category;
import org.lwjgl.glfw.GLFW;

import hack.skate.client.features.Feature;
import hack.skate.client.utils.EncryptedString;

public class ClickGUI extends Feature {
    public ClickGUI() {
        super(EncryptedString.of("ClickGUI").toString(), EncryptedString.of("Crazy gui").toString(), GLFW.GLFW_KEY_RIGHT_SHIFT, Category.CLIENT);
    }

    @Override
    public void onEnable() {
        Skate.screenManager.displayClickGUI();
        this.setEnabled(false);
    }

    @Override
    public boolean isEnabled() {
        return Skate.screenManager.isClickGUIOpen();
    }
}
