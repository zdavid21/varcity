package varcity.dev.features.impl.render;


import varcity.dev.Varcity;
import varcity.dev.features.Category;
import varcity.dev.features.Feature;
import varcity.dev.features.FeatureInfo;
import varcity.dev.features.settings.impl.BoolSetting;
import varcity.dev.features.settings.impl.FloatSetting;
import varcity.dev.features.settings.impl.IntSetting;
import varcity.dev.features.settings.impl.ModeSetting;
import varcity.dev.event.Subscribe;
import varcity.dev.event.impl.EventRender3D;
import varcity.dev.utils.ColorUtils;
import varcity.dev.utils.RenderUtils;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;

@FeatureInfo(name = "PlayerESP", description = "Highlights multiple players", category = Category.RENDER)
public class TargetESP extends Feature {

	public enum EspMode {
		Rhombus, Ghosts
	}

	public enum ColorMode {
		Static, Rainbow, Health
	}

	public final ModeSetting mode = new ModeSetting("Mode", EspMode.Rhombus);
	public final ModeSetting colorMode = new ModeSetting("Color", ColorMode.Rainbow);
	public final BoolSetting ignoreFriends = new BoolSetting("Ignore Friends", true);
	public final FloatSetting range = new FloatSetting("Range", 18.0f, 4.0f, 64.0f, 1.0f);
	public final IntSetting red = new IntSetting("Red", 255, 0, 255);
	public final IntSetting green = new IntSetting("Green", 255, 0, 255);
	public final IntSetting blue = new IntSetting("Blue", 255, 0, 255);
	public final IntSetting alpha = new IntSetting("Alpha", 200, 0, 255);
	public final FloatSetting lineWidth = new FloatSetting("Line Width", 2.0f, 0.5f, 4.0f, 0.1f);

	private long lastTime = System.currentTimeMillis();
	private int fadeAlpha = 0; // 0..255

	public TargetESP() {
		addSettings(mode, colorMode, ignoreFriends, range, red, green, blue, alpha, lineWidth);
	}

	@Subscribe
	public void onRender3D(EventRender3D e) {
		MatrixStack ms = e.getMatrices();
		EspMode modeValue = (EspMode) mode.getValue();
		float r = range.getValue();

		if (mc.player == null || mc.world == null) return;

		// Simple time-based fade for a smoother look when entities pop in/out.
		long now = System.currentTimeMillis();
		long dt = Math.max(0, now - lastTime);
		lastTime = now;
		fadeAlpha = MathHelper.clamp(fadeAlpha + (int) (dt / 4L), 0, 255);

		for (PlayerEntity p : mc.world.getPlayers()) {
			if (p == null || p == mc.player) continue;
			if (p.isSpectator() || !p.isAlive()) continue;
			if (mc.player.squaredDistanceTo(p) > (double) (r * r)) continue;
			if (ignoreFriends.getValue() && Varcity.friendManager.isFriend(p)) continue;

			int a = MathHelper.clamp(Math.min(alpha.getValue(), fadeAlpha), 0, 255);
			int color = resolveColor(p, a);

			if (modeValue == EspMode.Ghosts) {
				renderGhosts(ms, p, color, a);
			} else {
				renderRhombus(ms, p, color);
			}
		}
	}

	private int resolveColor(PlayerEntity p, int a) {
		ColorMode cm = (ColorMode) colorMode.getValue();
		if (cm == ColorMode.Health) {
			float hp = p.getHealth() + p.getAbsorptionAmount();
			float max = p.getMaxHealth() + Math.max(0.0f, p.getAbsorptionAmount());
			int base = ColorUtils.getHealthColor(hp, Math.max(1.0f, max));
			return ColorUtils.setAlpha(base, a);
		}
		if (cm == ColorMode.Rainbow) {
			int base = ColorUtils.rainbow(p.getId() * 217);
			return ColorUtils.setAlpha(base, a);
		}
		return ColorUtils.getColor(red.getValue(), green.getValue(), blue.getValue(), a);
	}

	private void renderGhosts(MatrixStack ms, LivingEntity target, int baseColor, int alphaIn) {
		int maxAlpha = MathHelper.clamp(alphaIn, 0, 220);
		int layers = 12;
		float lw = lineWidth.getValue();
		for (int i = 0; i < layers; i++) {
			int alpha = MathHelper.clamp(maxAlpha - i * (maxAlpha / layers), 12, maxAlpha);
			int color = ColorUtils.setAlpha(baseColor, alpha);
			RenderUtils.drawBox(ms, target, color, Math.max(0.5f, lw - (i * 0.08f)));
		}
	}

	private void renderRhombus(MatrixStack ms, LivingEntity target, int color) {
		RenderUtils.drawBox(ms, target, color, lineWidth.getValue());
	}
}

