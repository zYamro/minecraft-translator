package com.example.mctranslator.mixin;

import com.example.mctranslator.config.ModConfig;
import com.example.mctranslator.util.AiTranslator;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.jetbrains.annotations.Nullable;

@Mixin(ChatHud.class)
public class ChatHudMixin {

    @Unique
    private static final ThreadLocal<Boolean> IS_TRANSLATING = ThreadLocal.withInitial(() -> false);

    @Inject(method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V", at = @At("RETURN"))
    private void onAddMessage(Text message, @Nullable MessageSignatureData signature, @Nullable MessageIndicator indicator, CallbackInfo ci) {
        if (!ModConfig.autoTranslateIncoming) {
            return;
        }

        // Avoid infinite recursion if we are the ones adding the message
        if (IS_TRANSLATING.get()) {
            return;
        }

        String content = message.getString();
        
        // Basic check to avoid translating empty or already translated messages (just in case)
        if (content.isEmpty() || content.startsWith("[Tr]")) {
            return;
        }

        AiTranslator.translate(content, "Chinese", (translatedText) -> {
            Text translatedMessage = Text.literal("[Tr] " + translatedText).formatted(Formatting.GRAY, Formatting.ITALIC);
            
            IS_TRANSLATING.set(true);
            try {
                // We need to cast 'this' to ChatHud to call addMessage again
                ((ChatHud) (Object) this).addMessage(translatedMessage, signature, indicator);
            } finally {
                IS_TRANSLATING.set(false);
            }
        });
    }
}

