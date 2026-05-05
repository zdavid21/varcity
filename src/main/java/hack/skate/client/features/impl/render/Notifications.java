package hack.skate.client.features.impl.render;

import hack.skate.client.Skate;
import hack.skate.client.config.ColorConfig;
import hack.skate.client.event.Subscribe;
import hack.skate.client.event.impl.EventRender2D;
import hack.skate.client.features.Category;
import hack.skate.client.features.Feature;
import hack.skate.client.utils.RenderUtil;

import java.awt.Color;
import java.util.List;

public final class Notifications extends Feature {
    public Notifications() {
        super("Notifications", "Shows toggle and friend notifications.", -1, Category.RENDER);
    }

    @Subscribe
    public void onRender2D(EventRender2D event) {
        if (mc.getDebugHud().shouldShowDebugHud()) {
            return;
        }

        List<NotificationManager.Notification> active = NotificationManager.getActive();
        if (active.isEmpty()) {
            return;
        }

        int screenWidth = mc.getWindow().getScaledWidth();
        float y = 6.0F;
        long now = System.currentTimeMillis();

        for (int i = active.size() - 1; i >= 0; i--) {
            NotificationManager.Notification notification = active.get(i);
            float visibility = easeOutCubic(notification.getVisibility(now));
            if (visibility <= 0.01F) {
                continue;
            }

            String text = notification.text;
            float textWidth = Skate.fonts.getArial().getWidth(text, 8);
            float width = textWidth + 10.0F;
            float rightPadding = 6.0F;
            float x = screenWidth - width - rightPadding + (1.0F - visibility) * (width + 10.0F);
            int alpha = (int) (255 * visibility);

            RenderUtil.drawRect(event.getMatrixStack(), x, y, x + width, y + 12.0F, withAlpha(ColorConfig.BACKGROUND_DARK, alpha));
            RenderUtil.drawOutlineRect(event.getMatrixStack(), x, y, x + width, y + 12.0F, withAlpha(ColorConfig.PRIMARY_ACCENT_TRANSPARENT, alpha));
            Skate.fonts.getArial().renderWithShadow(event.getMatrixStack(), text, x + 5.0F, y + 2.0F, 8, (alpha << 24) | 0xFFFFFF);
            y += 14.0F;
        }
    }

    private static float easeOutCubic(float t) {
        float p = 1.0F - t;
        return 1.0F - (p * p * p);
    }

    private static Color withAlpha(Color color, int alpha) {
        int clamped = Math.max(0, Math.min(255, alpha));
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), clamped);
    }
}
