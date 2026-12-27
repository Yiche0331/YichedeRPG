package com.yichede.yichederrpg.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

@Mixin(ChatComponent.class)
public abstract class ChatComponentTimestampMixin {
    private static final DateTimeFormatter YICHEDERRPG$CHAT_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private Component yichederrpg$prependMessageTimestamp(Component message) {
        String timestamp = LocalTime.now().format(YICHEDERRPG$CHAT_TIME_FORMAT);
        return Component.literal("[" + timestamp + "] ")
                .append(message.copy());
    }
}
