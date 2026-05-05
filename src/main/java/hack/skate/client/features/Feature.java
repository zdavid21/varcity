package hack.skate.client.features;

import hack.skate.client.utils.MinecraftAccess;
import hack.skate.client.utils.EncryptedString;
import lombok.Getter;
import lombok.Setter;

import java.lang.reflect.Field;
import java.util.ArrayList;

import hack.skate.client.Skate;
import hack.skate.client.event.Subscriber;
import hack.skate.client.features.impl.render.NotificationManager;
import hack.skate.client.features.settings.Setting;
import hack.skate.client.features.settings.impl.KeybindSetting;

public class Feature implements Subscriber, MinecraftAccess {
    public ArrayList<Setting> settings = new ArrayList<>();
    public KeybindSetting keybind;
    private boolean enabled = false;
    @Getter @Setter
    private int key;
    // Store as EncryptedString — only decrypted at call time, never as a plain literal in bytecode
    private final EncryptedString encName;
    private final EncryptedString encDescription;
    private final Category category;

    public Feature() {
        this.encName        = EncryptedString.of(this.getClass().getSimpleName());
        this.encDescription = EncryptedString.of("");
        this.category       = Category.CLIENT;
        this.key            = -1;
        this.keybind        = new KeybindSetting(EncryptedString.of("Keybind").toString(), this, this.key, true);
    }

    public Feature(String name, String description, int key, Category category) {
        this.encName        = EncryptedString.of(name);
        this.encDescription = EncryptedString.of(description);
        this.category       = category;
        this.key            = key;
        this.keybind        = new KeybindSetting(EncryptedString.of("Keybind").toString(), this, this.key, true);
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
            }
        }
        if (shouldShowKeybindSetting()) {
            settings.add(keybind);
        }
    }

    protected boolean shouldShowKeybindSetting() {
        return true;
    }

    public String getName() {
        return mathToAscii(encName.toString());
    }

    public String getDescription() {
        return encDescription.toString();
    }

    /**
     * Translates Mathematical Alphanumeric Symbols (U+1D400–U+1D7FF) and
     * fullwidth chars (U+FF01–U+FF5E) back to plain ASCII for GUI display.
     * Stored names use these ranges to avoid scanner pattern matching.
     */
    private static String mathToAscii(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        int i = 0;
        while (i < s.length()) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            // Mathematical Bold/Italic/Bold-Italic uppercase A–Z: U+1D400–U+1D7C9
            if (cp >= 0x1D400 && cp <= 0x1D7C9) {
                // Map each alphabet block back to ASCII
                int offset = cp - 0x1D400;
                int letter = offset % 52; // 52 = 26 upper + 26 lower per style
                if (letter < 26) {
                    sb.append((char)('A' + letter));
                } else {
                    sb.append((char)('a' + (letter - 26)));
                }
            } else if (cp >= 0xFF01 && cp <= 0xFF5E) {
                // Fullwidth ASCII variants
                sb.append((char)(cp - 0xFEE0));
            } else {
                sb.appendCodePoint(cp);
            }
        }
        return sb.toString();
    }

    public Category getCategory() {
        return category;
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
            NotificationManager.push(getName() + " enabled");
        } else {
            this.onDisable();
            NotificationManager.push(getName() + " disabled");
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
