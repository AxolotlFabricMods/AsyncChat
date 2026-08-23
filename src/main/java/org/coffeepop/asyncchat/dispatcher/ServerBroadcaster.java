package org.coffeepop.asyncchat.dispatcher;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.coffeepop.asyncchat.chat.ChatContext;

/**
 * Broadcasts normal-path chat results back on the Minecraft main thread.
 */
public final class ServerBroadcaster {
    private final ChatBroadcastGuard guard;

    public ServerBroadcaster(ChatBroadcastGuard guard) {
        this.guard = guard;
    }

    public void broadcast(ChatContext context, MinecraftServer server) {
        if (context.cancelled()) {
            return;
        }

        server.execute(() -> {
            ServerPlayer sender = server.getPlayerList().getPlayer(context.senderId());
            if (sender == null) {
                return;
            }

            PlayerChatMessage message = context.originalMessage();
            if (message == null) {
                server.getPlayerList().broadcastSystemMessage(Component.literal(context.processedMessage()), false);
                return;
            }

            final PlayerChatMessage finalMessage;
            if (!context.processedMessage().equals(context.rawMessage())) {
                finalMessage = message.withUnsignedContent(Component.literal(context.processedMessage()));
            } else {
                finalMessage = message;
            }

            guard.runWithGuard(() -> {
                if (context.boundChatType() != null) {
                    server.getPlayerList().broadcastChatMessage(finalMessage, sender, context.boundChatType());
                } else {
                    server.getPlayerList().broadcastSystemMessage(Component.literal(context.processedMessage()), false);
                }
            });
        });
    }
}