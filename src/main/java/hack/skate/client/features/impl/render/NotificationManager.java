package hack.skate.client.features.impl.render;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class NotificationManager {
    private static final long DURATION_MS = 2200L;
    private static final long FADE_IN_MS = 180L;
    private static final long FADE_OUT_MS = 260L;
    private static final List<Notification> ACTIVE = new ArrayList<>();

    private NotificationManager() {
    }

    public static void push(String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        ACTIVE.add(new Notification(message, now, now + DURATION_MS));
    }

    public static List<Notification> getActive() {
        long now = System.currentTimeMillis();
        Iterator<Notification> it = ACTIVE.iterator();
        while (it.hasNext()) {
            if (it.next().expiresAt < now) {
                it.remove();
            }
        }
        return ACTIVE;
    }

    public static final class Notification {
        public final String text;
        public final long createdAt;
        public final long expiresAt;

        public Notification(String text, long createdAt, long expiresAt) {
            this.text = text;
            this.createdAt = createdAt;
            this.expiresAt = expiresAt;
        }

        public float getVisibility(long now) {
            float in = clamp((now - createdAt) / (float) FADE_IN_MS);
            float out = clamp((expiresAt - now) / (float) FADE_OUT_MS);
            return Math.min(in, out);
        }

        private float clamp(float value) {
            if (value < 0.0F) {
                return 0.0F;
            }
            return Math.min(value, 1.0F);
        }
    }
}
