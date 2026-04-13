package varcity.dev.features.settings.impl;

import varcity.dev.features.settings.Setting;

public class ModeSetting extends Setting {
    private final Enum<?>[] modes;
    private int currentIndex;
    private Enum<?> value;

    public ModeSetting(String name, Enum<?> defaultValue) {
        super(name);
        this.modes = defaultValue.getClass().getEnumConstants();
        this.currentIndex = defaultValue.ordinal();
        this.value = defaultValue;
    }

    public Enum<?> getValue() {
        return modes[currentIndex];
    }

    public void setValue(Enum<?> value) {
        for (int i = 0; i < modes.length; i++) {
            if (modes[i] == value) {
                currentIndex = i;
                this.value = value;
                break;
            }
        }
    }

    public void increaseEnum() {
        currentIndex = (currentIndex + 1) % modes.length;
        this.value = modes[currentIndex];
    }

    public void setEnumByNumber(int number) {
        if (number >= 0 && number < modes.length) {
            currentIndex = number;
            this.value = modes[currentIndex];
        }
    }

    public String currentEnumName() {
        return modes[currentIndex].name();
    }

    public String[] getModes() {
        String[] modeNames = new String[modes.length];
        for (int i = 0; i < modes.length; i++) {
            modeNames[i] = modes[i].name();
        }
        return modeNames;
    }

    public int getCurrentIndex() {
        return currentIndex;
    }

    public Enum<?>[] getAllModes() {
        return modes;
    }
} 