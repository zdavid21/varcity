package varcity.dev.features;

import varcity.dev.Varcity;
import varcity.dev.event.Subscriber;
import varcity.dev.features.settings.Setting;
import varcity.dev.features.settings.impl.KeybindSetting;
import varcity.dev.utils.Imports;
import varcity.dev.utils.Rotations.SilentRotation;
import lombok.Getter;
import lombok.Setter;

import java.lang.reflect.Field;
import java.util.ArrayList;

@Getter
public class Feature implements Subscriber, Imports {
    private final ArrayList<Setting> settings = new ArrayList<>();
    private boolean enabled;
    @Setter
    private int key;
    @Getter
    private final KeybindSetting keybind;
    private final FeatureInfo info = this.getClass().getAnnotation(FeatureInfo.class);

    public Feature() {
        this.key = info != null ? info.key() : -1;
        this.keybind = new KeybindSetting("Keybind", this.key);
        this.initSettings();
    }

    public void initSettings() {
        Class<?> cls = this.getClass();
        while (cls != null && cls != Object.class) {
            Field[] fields = cls.getDeclaredFields();
            for (Field field : fields) {
                field.setAccessible(true);
                try {
                    Object value = field.get(this);
                    if (value instanceof Setting) {
                        settings.add((Setting) value);
                    }
                } catch (IllegalAccessException e) {
                    e.printStackTrace();
                }
            }
            cls = cls.getSuperclass();
        }
    }

    public String getName() {
        return info == null ? this.getClass().getSimpleName() : info.name();
    }

    public String getDescription() {
        return info == null ? "" : info.description();
    }

    public Category getCategory() {
        return info == null ? Category.CLIENT : info.category();
    }

    public void onEnable() {
        Varcity.EVENT_BUS.register(this);
    }

    public void onDisable() {
        Varcity.EVENT_BUS.unregister(this);
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) return;
        
        // Check license before enabling (allow ClickGUI always)
        boolean isGui = this.getName().toLowerCase().contains("click") || this.getName().toLowerCase().contains("gui");
        if (enabled && !Varcity.INSTANCE.isLicenseValid() && !isGui) {
            Varcity.LOGGER.warn("Cannot enable " + getName() + " - license required!");
            return;
        }
        
        this.enabled = enabled;
        if (enabled) {
            if (this instanceof SilentRotation rotatable) {
                Varcity.rotationManager.addRotation(rotatable);
            }
            onEnable();
        } else {
            if (this instanceof SilentRotation rotatable) {
                Varcity.rotationManager.removeRotation(rotatable);
            }
            onDisable();
        }
    }

    public int getKey() {
        // Prefer keybind setting so GUI edits work.
        return keybind != null ? keybind.getKey() : key;
    }

    public boolean hasSettings() {
        return !settings.isEmpty();
    }

    public String getInfo() {
        return "";
    }

    protected void addSettings(Setting... settingsToAdd) {
        if (settingsToAdd == null || settingsToAdd.length == 0) return;
        for (Setting setting : settingsToAdd) {
            if (setting != null) {
                this.settings.add(setting);
            }
        }
    }
}
