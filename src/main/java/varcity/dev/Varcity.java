package varcity.dev;

import varcity.dev.event.EventBus;
import varcity.dev.auth.SimpleLicenseGuard;
import varcity.dev.features.FeatureManager;
import varcity.dev.handlers.HandlerManager;
import varcity.dev.managers.FriendManager;
import varcity.dev.render.Shaders;
import varcity.dev.render.font.Fonts;
import varcity.dev.screens.ScreenManager;
import varcity.dev.screens.gui.LicenseKeyScreen;
import varcity.dev.managers.RotationManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import varcity.dev.screens.gui.ClickGui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;

public class Varcity implements ModInitializer {
	public static final String MOD_ID = "varcity";
	public static Varcity INSTANCE;
	public static EventBus EVENT_BUS = new EventBus();
	public static final FeatureManager featureManager = new FeatureManager();
	public static final ScreenManager screenManager = new ScreenManager();
	public static final HandlerManager handlerManager = new HandlerManager();
	public static final RotationManager rotationManager = new RotationManager();
	public static final FriendManager friendManager = new FriendManager();
	public static Fonts fonts;
	public static final MinecraftClient mc = MinecraftClient.getInstance();

	public Screen previousScreen = null;
	public ClickGui clickGui = null;

	
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static SimpleLicenseGuard LICENSE_GUARD;

	private boolean licenseValid = false;

	@Override
	public void onInitialize() {
		INSTANCE = this;
		LICENSE_GUARD = new SimpleLicenseGuard(LOGGER);
		
		// Initialize features first
		Shaders.init();
		fonts = new Fonts();
		featureManager.initialize();
		clickGui = new ClickGui();
		screenManager.initialize();
		handlerManager.initialize();

		LOGGER.info("varcity+ systems initialized");
		
		// Keep showing license screen until activated (handles Feather overriding it)
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (licenseValid) return;
			if (client.currentScreen instanceof LicenseKeyScreen) return; // Already showing
			if (client.player != null) return; // In-game, don't interrupt
			if (client.currentScreen == null) return;
			
			// Always show license screen - force it over Feather menu
			LOGGER.info("Forcing license screen over: " + client.currentScreen.getClass().getSimpleName());
			client.setScreen(new LicenseKeyScreen(LICENSE_GUARD, client.currentScreen));
		});
	}
	
	public boolean isLicenseValid() {
		return licenseValid;
	}
	
	public void onLicenseActivated() {
		licenseValid = true;
	}

	public static void onDestruct() {
		// Clear all features from the feature manager
		try {
			// Disable all features first
			for (varcity.dev.features.Feature feature : featureManager.getFeatures()) {
				if (feature.isEnabled()) {
					feature.setEnabled(false);
				}
			}
			
			// Clear all features from the feature manager
			featureManager.getFeatures().clear();
			
			// Unregister all events by clearing the event bus subscribers
			try {
				java.lang.reflect.Field subscribersField = EVENT_BUS.getClass().getDeclaredField("subscribers");
				subscribersField.setAccessible(true);
				ArrayList<?> subscribers = (ArrayList<?>) subscribersField.get(EVENT_BUS);
				subscribers.clear();
			} catch (Exception ignored) {}
		} catch (Exception ignored) {}
	}
}