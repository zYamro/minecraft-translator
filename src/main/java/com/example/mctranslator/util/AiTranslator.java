package com.example.mctranslator.util;

import com.example.mctranslator.McTranslator;
import com.example.mctranslator.config.ModConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class AiTranslator {
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);

    private static final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private static final Consumer<String> NOOP_CALLBACK = s -> {};

    public static void translate(String text, String targetLanguage, Consumer<String> callback) {
        Consumer<String> effectiveCallback = callback == null ? NOOP_CALLBACK : callback;

        String trimmedKey = ModConfig.apiKey == null ? "" : ModConfig.apiKey.trim();
        if (trimmedKey.isEmpty()) {
            MinecraftClient.getInstance().execute(() -> effectiveCallback.accept(text));
            return;
        }

        try {
            HttpRequest request;
            if (ModConfig.provider == ModConfig.Provider.GEMINI) {
                request = buildGeminiRequest(text, targetLanguage);
            } else {
                request = buildOpenAIRequest(text, targetLanguage);
            }

            CompletableFuture<HttpResponse<String>> future = client.sendAsync(request, HttpResponse.BodyHandlers.ofString());

            future.thenAccept(response -> {
                if (response.statusCode() == 200) {
                    try {
                        String translatedText = parseResponse(response.body());
                        MinecraftClient.getInstance().execute(() -> effectiveCallback.accept(translatedText));
                    } catch (Exception e) {
                        McTranslator.LOGGER.error("Failed to parse translation response", e);
                        MinecraftClient.getInstance().execute(() -> effectiveCallback.accept(text));
                    }
                } else {
                    McTranslator.LOGGER.error("Translation API error: " + response.statusCode() + " " + response.body());
                    MinecraftClient.getInstance().execute(() -> effectiveCallback.accept(text));
                }
            }).exceptionally(e -> {
                McTranslator.LOGGER.error("Translation request failed", e);
                MinecraftClient.getInstance().execute(() -> effectiveCallback.accept(text));
                return null;
            });
        } catch (Exception e) {
            McTranslator.LOGGER.error("Failed to build translation request", e);
            MinecraftClient.getInstance().execute(() -> effectiveCallback.accept(text));
        }
    }

    private static HttpRequest buildOpenAIRequest(String text, String targetLanguage) {
        JsonObject json = new JsonObject();
        json.addProperty("model", ModConfig.modelName);

        JsonArray messages = new JsonArray();

        JsonObject systemMessage = new JsonObject();
        systemMessage.addProperty("role", "system");
        systemMessage.addProperty("content", getSystemPrompt(targetLanguage));
        messages.add(systemMessage);

        JsonObject userMessage = new JsonObject();
        userMessage.addProperty("role", "user");
        userMessage.addProperty("content", text);
        messages.add(userMessage);

        json.add("messages", messages);

        return HttpRequest.newBuilder()
                .uri(URI.create(ModConfig.apiEndpoint))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + ModConfig.apiKey.trim())
                .POST(HttpRequest.BodyPublishers.ofString(json.toString()))
                .build();
    }

    private static HttpRequest buildGeminiRequest(String text, String targetLanguage) {
        JsonObject json = new JsonObject();

        JsonArray contents = new JsonArray();
        JsonObject contentPart = new JsonObject();
        JsonArray parts = new JsonArray();
        JsonObject textPart = new JsonObject();

        String fullPrompt = getSystemPrompt(targetLanguage) + "\n\nUser Message: " + text;

        textPart.addProperty("text", fullPrompt);
        parts.add(textPart);
        contentPart.add("parts", parts);
        contents.add(contentPart);

        json.add("contents", contents);

        String endpoint = ModConfig.apiEndpoint;
        if (!endpoint.contains("key=")) {
            if (endpoint.contains("?")) {
                endpoint += "&key=" + ModConfig.apiKey.trim();
            } else {
                endpoint += "?key=" + ModConfig.apiKey.trim();
            }
        }

        return HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.toString()))
                .build();
    }

    private static String parseResponse(String responseBody) {
        JsonObject responseJson = JsonParser.parseString(responseBody).getAsJsonObject();

        if (ModConfig.provider == ModConfig.Provider.GEMINI) {
            try {
                return responseJson.getAsJsonArray("candidates")
                        .get(0).getAsJsonObject()
                        .getAsJsonObject("content")
                        .getAsJsonArray("parts")
                        .get(0).getAsJsonObject()
                        .get("text").getAsString().trim();
            } catch (Exception e) {
                McTranslator.LOGGER.error("Error parsing Gemini response: " + responseBody);
                throw e;
            }
        } else {
            try {
                return responseJson.getAsJsonArray("choices")
                        .get(0).getAsJsonObject()
                        .getAsJsonObject("message")
                        .get("content").getAsString().trim();
            } catch (Exception e) {
                McTranslator.LOGGER.error("Error parsing OpenAI response: " + responseBody);
                throw e;
            }
        }
    }

    private static String getSystemPrompt(String targetLanguage) {
        return "You are a professional Minecraft game translator. Translate the following chat message to " + targetLanguage +
               ". Strictly adhere to the following rules:\n" +
               "1. Accurately translate game terminology (e.g., 'bedwars' -> '起床战争', 'gapple' -> '金苹果').\n" +
               "2. Recognize and translate common gaming slang and abbreviations appropriately:\n" +
               "   - 'ez' -> 'easy' (can be translated as '太简单了' or '菜' depending on context)\n" +
               "   - 'lol', 'lmao' -> laughing (e.g., '哈哈', '笑死')\n" +
               "   - 'thx', 'ty', 'tysm' -> thanks (e.g., '谢谢')\n" +
               "   - 'gg' -> 'good game' (usually kept as 'gg' or '打得好')\n" +
               "   - 'np' -> 'no problem' (e.g., '没问题', '没事')\n" +
               "3. Only return the translated text. Do NOT include explanations, notes, or original text unless necessary for context.";
    }
}
