package hack.skate.client.features.settings.impl;

import hack.skate.client.features.Feature;
import hack.skate.client.features.settings.Setting;

public final class KeybindSetting extends Setting {
    private int keyCode;
    private boolean listening;
    private final boolean moduleKey;
    private final int originalKey;
    private final Feature feature;

    public KeybindSetting(String name, Feature feature, int key, boolean moduleKey) {
        super(name);
        this.feature = feature;
        this.keyCode = key;
        this.originalKey = key;
        this.moduleKey = moduleKey;
    }

    public boolean isModuleKey() {
        return moduleKey;
    }

    public boolean isListening() {
        return listening;
    }

    public int getOriginalKey() {
        return originalKey;
    }

    public void setListening(boolean listening) {
        this.listening = listening;
    }

    public int getKey() {
        return keyCode;
    }

    public void setKey(int key) {
        this.keyCode = key;
        if (moduleKey && feature != null) {
            feature.setKey(key);
        }
    }

    public void toggleListening() {
        this.listening = !listening;
    }
}
