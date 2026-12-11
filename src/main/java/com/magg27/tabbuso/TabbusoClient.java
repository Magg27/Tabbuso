package com.magg27.tabbuso;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TabbusoClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("Tabbuso");

    @Override
    public void onInitializeClient() {
        try {
            var backend = NativeEngine.backend();
            LOGGER.info("Tabbuso native backend: {}, ABI: {}", backend.name(), backend.abiVersion());
        } catch (RuntimeException | LinkageError error) {
            LOGGER.error("Tabbuso native engine unavailable; vanilla rendering unchanged", error);
        }
    }
}
