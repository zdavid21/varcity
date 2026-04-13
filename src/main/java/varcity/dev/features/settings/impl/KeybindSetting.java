package varcity.dev.features.settings.impl;

import varcity.dev.features.settings.Setting;
import lombok.Getter;
import lombok.Setter;

public class KeybindSetting extends Setting {
    @Getter
    @Setter
    private int key;

    public KeybindSetting(String name, int key) {
        super(name);
        this.key = key;
    }
}

