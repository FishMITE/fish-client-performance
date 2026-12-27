package com.pixulse;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;

public final class FishClientPerformanceClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FishClientPerformance.LOGGER.info("Client initialized");
    }

    public static void onResourcesReady(Minecraft client) {
        // fish_client_performance.accesswidener makes this private field accessible to ordinary mod code.
        FishClientPerformance.LOGGER.info(I18n.getStringParams("fish_client_performance.resources.ready", client.defaultResourcePacks.size()));
    }
}
