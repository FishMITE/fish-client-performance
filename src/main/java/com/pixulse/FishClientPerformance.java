package com.pixulse;

import net.fabricmc.api.ModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class FishClientPerformance implements ModInitializer {
    public static final String MOD_ID = "fish_client_performance";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Fish Client Performance initialized");
    }
}
