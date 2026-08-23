package org.coffeepop.asyncchat.dispatcher;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.coffeepop.asyncchat.config.AsyncChatConfig;
import org.coffeepop.asyncchat.network.PlayerEntry;
import org.coffeepop.asyncchat.network.PlayerRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Sends simplified chat directly over Netty connections, without waiting for the main thread.
 */
public final class EmergencyBroadcaster {
    private static final Logger LOGGER = LoggerFactory.getLogger("AsyncChat/Emergency");

    private final PlayerRegistry playerRegistry;
    private final AsyncChatConfig config;

    public EmergencyBroadcaster(PlayerRegistry playerRegistry, AsyncChatConfig config) {
        this.playerRegistry = playerRegistry;
        this.config = config;
    }

    public void broadcast(org.coffeepop.asyncchat.chat.ChatContext context) {
        if (context.cancelled()) {
            return;
        }

        String formatted = config.format
                .replace("%player%", context.senderName())
                .replace("%message%", context.processedMessage());
        formatted = translateColorCodes(formatted);
        ClientboundSystemChatPacket packet = new ClientboundSystemChatPacket(Component.literal(formatted), false);

        for (PlayerEntry entry : playerRegistry.snapshot()) {
            try {
                entry.connection().send(packet);
            } catch (Throwable t) {
                LOGGER.debug("AsyncChat failed to send emergency chat to {}: {}", entry.playerName(), String.valueOf(t));
            }
        }
    }

    private static String translateColorCodes(String input) {
        StringBuilder out = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '&' && i + 1 < input.length()) {
                char next = input.charAt(i + 1);
                if ("0123456789AaBbCcDdEeFfKkLlMmNnOoRr".indexOf(next) >= 0) {
                    out.append('§').append(next);
                    i++;
                    continue;
                }
            }
            out.append(c);
        }
        return out.toString();
    }
}