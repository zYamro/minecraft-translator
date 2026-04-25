# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

MC Translator is a Fabric Minecraft mod (MC 1.21) that provides real-time chat translation using AI APIs. It supports three providers: OpenAI, Gemini, and SiliconFlow (OpenAI-compatible).

## Build & Run Commands

```bash
# Build the mod
./gradlew build

# Run the mod in a Minecraft client (development)
./gradlew runClient

# Run a dedicated server (development)
./gradlew runServer
```

The built mod jar is output to `build/libs/`.

## Architecture

**Entrypoints** (defined in `fabric.mod.json`):
- `main` → `McTranslator` (ModInitializer): loads config on startup
- `client` → `McTranslatorClient` (ClientModInitializer): registers keybinding (default: V key)
- `modmenu` → `ModMenuIntegration`: links Cloth Config screen to Mod Menu

**Core flow** — two Mixin classes intercept Minecraft chat:

1. **ChatHudMixin** (`mixin/ChatHudMixin.java`): Injects into `ChatHud.addMessage()` at RETURN. When `autoTranslateIncoming` is enabled, it sends incoming chat text to `AiTranslator`, then re-injects the translated message prefixed with `[Tr]` in gray italic. Uses a `ThreadLocal<Boolean>` guard (`IS_TRANSLATING`) to prevent infinite recursion.

2. **ChatScreenMixin** (`mixin/ChatScreenMixin.java`): Injects into `ChatScreen.keyPressed()` at HEAD (cancellable). When the translate keybinding (V) is pressed while the chat field has text, it sends the text to `AiTranslator` and replaces the chat field content with the translation. Visually grays out the field (0xAAAAAA) during translation.

**AiTranslator** (`util/AiTranslator.java`): Async HTTP translation client using `java.net.http.HttpClient`. Builds provider-specific request JSON (OpenAI chat-completions format vs Gemini generateContent format), parses responses accordingly, and runs the callback on the Minecraft main thread via `MinecraftClient.getInstance().execute()`. System prompt instructs the AI to translate as a Minecraft-specific translator with game terminology awareness.

**ModConfig** (`config/ModConfig.java`): Static config fields persisted to `mctranslator.json` in Fabric's config directory. Cloth Config GUI with provider selector that auto-swaps endpoint and model defaults when switching providers. Config fields: apiKey, apiEndpoint, modelName, targetLanguage, autoTranslateIncoming, provider enum.

## Key Technical Details

- **Mixin compatibility level**: `JAVA_17` (declared in `mctranslator.mixins.json`), but `build.gradle` sets `sourceCompatibility = VERSION_21` and `release = 21`
- **Yarn mappings**: `1.21+build.1:v2` — Minecraft class/method names use Yarn intermediary names in Mixin targets
- **Fabric Loom**: version `1.9-SNAPSHOT`, Gradle wrapper `8.10.2`
- **Dependencies**: Fabric API 0.100.4+1.21, Cloth Config 15.0.140, Mod Menu 11.0.1
- **Config file location**: `<fabric_config_dir>/mctranslator.json`
- **Translation prefix**: `[Tr]` — used in ChatHudMixin to mark translated messages and skip re-translation

## Development Notes

- Mixin `@Inject` targets use Yarn-mapped method names. When referencing Minecraft internals, consult Yarn mappings for MC 1.21.
- `AiTranslator` runs entirely async; all callbacks must execute on the main render thread (`MinecraftClient.execute()`).
- `ModConfig` uses static fields (not instance-based), so all config access is via `ModConfig.fieldName` directly.
- The `IS_TRANSLATING` ThreadLocal in ChatHudMixin is critical — any change that removes or bypasses this guard will cause infinite message recursion.