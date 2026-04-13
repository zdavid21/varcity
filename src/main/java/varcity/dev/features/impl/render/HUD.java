package varcity.dev.features.impl.render;

import varcity.dev.Varcity;
import varcity.dev.event.Subscribe;
import varcity.dev.event.impl.EventRender2D;
import varcity.dev.features.Category;
import varcity.dev.features.Feature;
import varcity.dev.features.FeatureInfo;
import varcity.dev.features.settings.impl.BoolSetting;
import varcity.dev.features.settings.impl.IntSetting;
import varcity.dev.utils.Utils;
import varcity.dev.utils.RenderUtil;
import varcity.dev.utils.TextRenderer;

import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;

@FeatureInfo(name = "HUD", description = "Stuffs on ur screen", category = Category.RENDER)
public class HUD extends Feature {
    private final BoolSetting watermark = new BoolSetting("Watermark", true);
    private final IntSetting watermarkX = new IntSetting("Watermark X", 5, 0, 500, o -> watermark.getValue());
    private final IntSetting watermarkY = new IntSetting("Watermark Y", 5, 0, 500, o -> watermark.getValue());
    private final BoolSetting arrayList = new BoolSetting("ArrayList", true);
    private final IntSetting arrayListOffset = new IntSetting("List Offset", 5, 0, 500, o -> arrayList.getValue());

    public HUD() {
        addSettings(watermark, watermarkX, watermarkY, arrayList, arrayListOffset);
    }

    @Subscribe
    public void onRender2D(EventRender2D event) {
        if (mc.getDebugHud().shouldShowDebugHud()) return;

        renderWatermark(event);
        renderArrayList(event);
    }

    private void renderWatermark(EventRender2D event) {
        if (!watermark.getValue()) return;

        Color accent = Utils.getMainColor(255, 0);
        int x = watermarkX.getValue();
        int y = watermarkY.getValue();

        // Compact glassy pill background to match ClickGUI vibe.
        String title = "Varcity+";
        int tw = TextRenderer.getDashboardWidth(title);
        RenderUtil.drawRoundedRect(
                event.getMatrixStack(),
                x - 6,
                y - 4,
                x + tw + 10,
                y + mc.textRenderer.fontHeight + 6,
                8,
                24,
                new Color(14, 14, 22, 190)
        );
        RenderUtil.drawRoundedRect(
                event.getMatrixStack(),
                x - 6,
                y - 4,
                x - 3,
                y + mc.textRenderer.fontHeight + 6,
                8,
                24,
                new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 220)
        );

        TextRenderer.drawDashboardString(title, event.getContext(), x, y, Color.white.getRGB());
    }

    private void renderArrayList(EventRender2D event) {
        if (!arrayList.getValue()) return;

        int y = arrayListOffset.getValue();
        ArrayList<Feature> enabledFeatures = getEnabledFeatures();

        if (enabledFeatures.isEmpty()) return;

        for (Feature feature : enabledFeatures) {
            renderFeature(event, feature, y);
            y += mc.textRenderer.fontHeight + 4;
        }
    }

    private ArrayList<Feature> getEnabledFeatures() {
        ArrayList<Feature> featuresSorted = new ArrayList<>(Varcity.featureManager.getFeatures());
        featuresSorted.sort(Comparator.comparingDouble((Feature feature) ->
            Varcity.fonts.getArial().getWidth(feature.getName()) +
            Varcity.fonts.getArial().getWidth(feature.getInfo())
        ).reversed());

        ArrayList<Feature> enabledFeatures = new ArrayList<>();
        for (Feature feature : featuresSorted) {
            if (feature.isEnabled()) {
                enabledFeatures.add(feature);
            }
        }
        return enabledFeatures;
    }

    private void renderFeature(EventRender2D event, Feature feature, int y) {
        String featureName = feature.getName();
        int nameW = TextRenderer.getDashboardWidth(featureName);
        int infoW = feature.getInfo().isEmpty() ? 0 : TextRenderer.getDashboardWidth(feature.getInfo());
        float textX = event.getScaledWidth() - nameW - arrayListOffset.getValue() - 2 - (infoW == 0 ? 0 : infoW + 2);
        float bgStartX = textX - 3;

        renderBackground(event, bgStartX, y);
        renderFeatureName(event, featureName, textX, y);
        renderFeatureInfo(event, feature, y);
    }

    private void renderBackground(EventRender2D event, float bgStartX, int y) {
        Color accent = Utils.getMainColor(255, 0);
        RenderUtil.drawRoundedRect(
                event.getMatrixStack(),
                bgStartX,
                y - 3,
                event.getScaledWidth() - arrayListOffset.getValue() + 1,
                y + mc.textRenderer.fontHeight + 4,
                7,
                24,
                new Color(14, 14, 22, 175)
        );
        // Accent strip
        RenderUtil.drawRoundedRect(
                event.getMatrixStack(),
                event.getScaledWidth() - arrayListOffset.getValue() - 2,
                y - 3,
                event.getScaledWidth() - arrayListOffset.getValue() + 1,
                y + mc.textRenderer.fontHeight + 4,
                7,
                24,
                new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 230)
        );
    }

    private void renderFeatureName(EventRender2D event, String featureName, float textX, int y) {
        Color accent = Utils.getMainColor(255, 0);
        TextRenderer.drawDashboardString(featureName, event.getContext(), (int) textX, y, new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 255).getRGB());
    }

    private void renderFeatureInfo(EventRender2D event, Feature feature, int y) {
        if (feature.getInfo().isEmpty()) return;

        int infoW = TextRenderer.getDashboardWidth(feature.getInfo());
        TextRenderer.drawDashboardString(
                feature.getInfo(),
                event.getContext(),
                event.getScaledWidth() - arrayListOffset.getValue() - 2 - infoW,
                y,
                new Color(190, 190, 200, 255).getRGB()
        );
    }
}
