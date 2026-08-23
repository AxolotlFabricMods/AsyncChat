package org.coffeepop.asyncchat.processor;

import org.coffeepop.asyncchat.chat.ChatContext;
import org.coffeepop.asyncchat.chat.ChatProcessor;

/**
 * Translates legacy {@code &} color codes in the message body.
 *
 * <p>This deliberately does <b>not</b> insert the player name into the normal signed-chat path:
 * vanilla chat type decorations already add the sender name, so composing the full
 * {@code <player> message} here would duplicate it. The {@code format} option in
 * {@link org.coffeepop.asyncchat.config.AsyncChatConfig} is applied by the emergency/system
 * broadcaster instead.
 */
public final class FormatProcessor implements ChatProcessor {

    @Override
    public ChatContext process(ChatContext context) {
        return context.withProcessedMessage(translateColorCodes(context.processedMessage()));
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