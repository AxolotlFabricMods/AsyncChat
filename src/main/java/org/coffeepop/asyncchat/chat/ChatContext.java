package org.coffeepop.asyncchat.chat;

import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;

import java.util.UUID;

/**
 * Immutable value object that flows through the chat pipeline.
 *
 * <p>The {@code originalMessage} and {@code boundChatType} are only used by the normal routing
 * path, where the final broadcast happens back on the Minecraft server thread. Emergency routing
 * uses only senderId/senderName/rawMessage.
 */
public record ChatContext(
        UUID senderId,
        String senderName,
        String rawMessage,
        String processedMessage,
        PlayerChatMessage originalMessage,
        ChatType.Bound boundChatType,
        long timestamp,
        boolean cancelled
) {
    public static ChatContext normal(
            UUID senderId,
            String senderName,
            String rawMessage,
            PlayerChatMessage originalMessage,
            ChatType.Bound boundChatType
    ) {
        return new ChatContext(senderId, senderName, rawMessage, rawMessage, originalMessage, boundChatType, System.currentTimeMillis(), false);
    }

    public static ChatContext emergency(UUID senderId, String senderName, String rawMessage) {
        return new ChatContext(senderId, senderName, rawMessage, rawMessage, null, null, System.currentTimeMillis(), false);
    }

    public ChatContext withProcessedMessage(String message) {
        return new ChatContext(senderId, senderName, rawMessage, message, originalMessage, boundChatType, timestamp, cancelled);
    }

    public ChatContext withCancelled(boolean cancelled) {
        return new ChatContext(senderId, senderName, rawMessage, processedMessage, originalMessage, boundChatType, timestamp, cancelled);
    }
}