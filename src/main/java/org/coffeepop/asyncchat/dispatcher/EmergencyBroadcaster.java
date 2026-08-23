package org.coffeepop.asyncchat.dispatcher;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.coffeepop.asyncchat.chat.ChatContext;
import org.coffeepop.asyncchat.config.AsyncChatConfig;
import org.coffeepop.asyncchat.network.PlayerEntry;
import org.coffeepop.asyncchat.network.PlayerRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Sends simplified chat directly over Netty connections, without waiting for the main thread.
 *
 * <p>Emergency chat always logs to the console because it bypasses the vanilla
 * {@code PlayerList.broadcastChatMessage} path, which is normally responsible for chat logging.
 */
public final class EmergencyBroadcaster {
    private static final Logger LOGGER = LoggerFactory.getLogger("AsyncChat/Emergency");

    private final PlayerRegistry playerRegistry;
    private final AsyncChatConfig config;

    public EmergencyBroadcaster(PlayerRegistry playerRegistry, AsyncChatConfig config) {
        this.playerRegistry = playerRegistry;
        this.config = config;
    }

    public void broadcast(ChatContext context) {
        if (context.cancelled()) {
            return;
        }

        String message = stripSenderPrefix(context.processedMessage(), context.senderName());
        String formatted = config.format
                .replace("%player%", context.senderName())
                .replace("%message%", message);
        formatted = translateColorCodes(formatted);

        // Vanilla chat logging is bypassed in emergency mode, so always record the message.
        LOGGER.info("[AsyncChat] {}", formatted);

        // Create a fresh packet per connection: multiple Netty event loops may encode the same
        // packet concurrently, so sharing one packet instance is not worth the risk.
        for (PlayerEntry entry : playerRegistry.snapshot()) {
            try {
                if (entry.connection().isConnected()) {
                    ClientboundSystemChatPacket packet = new ClientboundSystemChatPacket(Component.literal(formatted), false);
                    entry.connection().send(packet);
                }
            } catch (Throwable t) {
                LOGGER.debug("AsyncChat failed to send emergency chat to {}: {}", entry.playerName(), String.valueOf(t));
            }
        }
    }

    /**
     * Defensively removes a sender prefix that an earlier pipeline stage may have already
     * inserted. This prevents emergency mode from showing {@code <Player> <Player> message}
     * if a message somehow already contains the formatted player prefix.
     */
    private static String stripSenderPrefix(String message, String senderName) {
        String trimmed = message.trim();
        String senderTag = "<" + senderName + ">";
        if (trimmed.startsWith(senderTag)) {
            String remainder = trimmed.substring(senderTag.length()).trim();
            if (!remainder.isEmpty()) {
                return remainder;
            }
        }
        return message;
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