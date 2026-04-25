package com.example.mctranslator.mixin;

import com.example.mctranslator.McTranslatorClient;
import com.example.mctranslator.config.ModConfig;
import com.example.mctranslator.util.AiTranslator;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {

    @Shadow protected TextFieldWidget chatField;

    @Inject(method = "keyPressed(III)Z", at = @At("HEAD"), cancellable = true)
    public void onKeyPressed(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (McTranslatorClient.translateKeyBinding.matchesKey(keyCode, scanCode)) {
            String currentText = this.chatField.getText();
            if (currentText.isEmpty()) {
                return;
            }

            this.chatField.setEditableColor(0xAAAAAA);

            AiTranslator.translate(currentText, ModConfig.targetLanguage, (translatedText) -> {
                this.chatField.setText(translatedText);
                this.chatField.setEditableColor(0xFFFFFF);
            });

            cir.setReturnValue(true);
        }
    }
}