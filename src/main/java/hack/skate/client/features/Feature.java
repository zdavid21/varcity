package hack.skate.client.features;

import hack.skate.client.utils.MinecraftAccess;
import lombok.Getter;
import lombok.Setter;

import java.lang.reflect.Field;
import java.util.ArrayList;

import hack.skate.client.Skate;
import hack.skate.client.event.Subscriber;
import hack.skate.client.features.settings.Setting;
import hack.skate.client.features.settings.impl.KeybindSetting;

public class Feature implements Subscriber, MinecraftAccess {
    public ArrayList<Setting> settings = new ArrayList<>();
    public KeybindSetting keybind;
    private boolean enabled = false;
    @Getter @Setter
    private int key;

    private final FeatureInfo info;

    public Feature() {
        FeatureInfo info = this.getClass().getAnnotation(FeatureInfo.class);
        this.key = info != null ? info.key() : -1;
        this.info = this.getClass().getAnnotation(FeatureInfo.class);
        this.keybind = new KeybindSetting("Keybind", this, this.key, true);
    }

    public void initSettings() {
        settings.clear();
        Field[] fields = this.getClass().getDeclaredFields();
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
        settings.add(keybind);
    }

    public String getName() {
        return info != null ? info.name() : this.getClass().getSimpleName();
    }

    public String getDescription() {
        return info != null ? info.description() : "";
    }

    public Category getCategory() {
        return info != null ? info.category() : Category.CLIENT;
    }

    public void onEnable() {
        Skate.EVENT_BUS.register(this);
    }

    public void onDisable() {
        Skate.EVENT_BUS.unregister(this);
    }

    public void toggle() {
        setEnabled(!this.enabled);
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) return;
        this.enabled = enabled;
        if (this.enabled) {
            this.onEnable();
        } else {
            this.onDisable();
        }
    }

    public Boolean hasSettings() {
        return !settings.isEmpty();
    }

    public String getInfo() {
        return "";
    }

    public boolean isEnabled() {
        return enabled;
    }
}
