package com.example.mctranslator;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class McTranslatorClient implements ClientModInitializer {
    
    public static KeyBinding translateKeyBinding;

    @Override
    public void onInitializeClient() {
        translateKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.mctranslator.translate", 
                InputUtil.Type.KEYSYM, 
                GLFW.GLFW_KEY_V, // Changed default to V to avoid conflict with typing 't'
                "category.mctranslator.general" 
        ));
    }
}

