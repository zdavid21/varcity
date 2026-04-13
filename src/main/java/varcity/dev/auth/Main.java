package varcity.dev.auth;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Main implements PreLaunchEntrypoint {
    private static final Logger LOGGER = LoggerFactory.getLogger("VarcityLicenseGuard");

    @Override
    public void onPreLaunch() {
        // License check moved to in-game screen to avoid blocking startup
        // The LicenseKeyScreen in Varcity.java handles validation
        LOGGER.info("License check deferred to in-game screen");
    }
}