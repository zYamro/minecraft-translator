package com.example.mctranslator;

import com.example.mctranslator.config.ModConfig;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class McTranslator implements ModInitializer {
    public static final String MOD_ID = "mctranslator";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("MC Translator initialized!");
        ModConfig.load();
    }
}

