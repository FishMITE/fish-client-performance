package com.pixulse;

import net.fabricmc.api.DedicatedServerModInitializer;

public final class FishClientPerformanceServer implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        FishClientPerformance.LOGGER.info("Dedicated server initialized");
    }
}
