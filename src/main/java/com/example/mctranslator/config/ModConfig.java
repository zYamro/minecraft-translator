package com.example.mctranslator.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class ModConfig {
    // Provider defaults: each provider has its own endpoint and model
    private static final String OPENAI_ENDPOINT = "https://api.openai.com/v1/chat/completions";
    private static final String OPENAI_MODEL = "gpt-3.5-turbo";
    private static final String GEMINI_ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent";
    private static final String GEMINI_MODEL = "gemini-1.5-flash";
    private static final String SILICONFLOW_ENDPOINT = "https://api.siliconflow.cn/v1/chat/completions";
    private static final String SILICONFLOW_MODEL = "Qwen/Qwen2.5-7B-Instruct";

    public static String apiKey = "";
    public static String apiEndpoint = OPENAI_ENDPOINT;
    public static String targetLanguage = "Chinese";
    public static boolean autoTranslateIncoming = true;
    public static String modelName = OPENAI_MODEL;
    public static Provider provider = Provider.OPENAI;

    private static final File CONFIG_FILE = new File(FabricLoader.getInstance().getConfigDir().toFile(), "mctranslator.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public enum Provider {
        OPENAI,
        GEMINI,
        SILICONFLOW
    }

    public static void load() {
        if (CONFIG_FILE.exists()) {
            try (InputStreamReader reader = new InputStreamReader(Files.newInputStream(CONFIG_FILE.toPath()), StandardCharsets.UTF_8)) {
                ConfigData data = GSON.fromJson(reader, ConfigData.class);
                apiKey = data.apiKey;
                apiEndpoint = data.apiEndpoint;
                targetLanguage = data.targetLanguage;
                autoTranslateIncoming = data.autoTranslateIncoming;
                modelName = data.modelName;
                provider = data.provider != null ? data.provider : Provider.OPENAI;
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static void save() {
        ConfigData data = new ConfigData();
        data.apiKey = apiKey;
        data.apiEndpoint = apiEndpoint;
        data.targetLanguage = targetLanguage;
        data.autoTranslateIncoming = autoTranslateIncoming;
        data.modelName = modelName;
        data.provider = provider;

        try (OutputStreamWriter writer = new OutputStreamWriter(Files.newOutputStream(CONFIG_FILE.toPath()), StandardCharsets.UTF_8)) {
            GSON.toJson(data, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static class ConfigData {
        String apiKey = "";
        String apiEndpoint = OPENAI_ENDPOINT;
        String targetLanguage = "Chinese";
        boolean autoTranslateIncoming = true;
        String modelName = OPENAI_MODEL;
        Provider provider = Provider.OPENAI;
    }

    private static String getDefaultEndpoint(Provider p) {
        switch (p) {
            case GEMINI: return GEMINI_ENDPOINT;
            case SILICONFLOW: return SILICONFLOW_ENDPOINT;
            default: return OPENAI_ENDPOINT;
        }
    }

    private static String getDefaultModel(Provider p) {
        switch (p) {
            case GEMINI: return GEMINI_MODEL;
            case SILICONFLOW: return SILICONFLOW_MODEL;
            default: return OPENAI_MODEL;
        }
    }

    public static Screen createConfigScreen(Screen parent) {
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Text.of("MC Translator Config"));

        builder.setSavingRunnable(ModConfig::save);

        ConfigEntryBuilder entryBuilder = builder.entryBuilder();
        ConfigCategory general = builder.getOrCreateCategory(Text.of("General"));

        general.addEntry(entryBuilder.startEnumSelector(Text.of("Provider"), Provider.class, provider)
                .setDefaultValue(Provider.OPENAI)
                .setTooltip(Text.of("Select AI Provider"))
                .setSaveConsumer(newValue -> {
                    provider = newValue;
                    // Reset endpoint and model to provider defaults
                    apiEndpoint = getDefaultEndpoint(provider);
                    modelName = getDefaultModel(provider);
                })
                .build());

        general.addEntry(entryBuilder.startStrField(Text.of("API Key"), apiKey)
                .setDefaultValue("")
                .setTooltip(Text.of("Your API Key"))
                .setSaveConsumer(newValue -> apiKey = newValue)
                .build());

        general.addEntry(entryBuilder.startStrField(Text.of("API Endpoint"), apiEndpoint)
                .setDefaultValue(OPENAI_ENDPOINT)
                .setTooltip(Text.of("API Endpoint URL"))
                .setSaveConsumer(newValue -> apiEndpoint = newValue)
                .build());

        general.addEntry(entryBuilder.startStrField(Text.of("Model Name"), modelName)
                .setDefaultValue(OPENAI_MODEL)
                .setTooltip(Text.of("Model to use (e.g. gpt-3.5-turbo, gpt-4, gemini-1.5-flash)"))
                .setSaveConsumer(newValue -> modelName = newValue)
                .build());

        general.addEntry(entryBuilder.startStrField(Text.of("Target Language"), targetLanguage)
                .setDefaultValue("Chinese")
                .setTooltip(Text.of("Language to translate outgoing messages to"))
                .setSaveConsumer(newValue -> targetLanguage = newValue)
                .build());

        general.addEntry(entryBuilder.startBooleanToggle(Text.of("Auto-translate Incoming"), autoTranslateIncoming)
                .setDefaultValue(true)
                .setTooltip(Text.of("Automatically translate incoming chat messages"))
                .setSaveConsumer(newValue -> autoTranslateIncoming = newValue)
                .build());

        return builder.build();
    }
}