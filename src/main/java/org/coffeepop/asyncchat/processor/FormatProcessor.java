package org.coffeepop.asyncchat.processor;

import org.coffeepop.asyncchat.chat.ChatContext;
import org.coffeepop.asyncchat.chat.ChatProcessor;
import org.coffeepop.asyncchat.config.AsyncChatConfig;

public final class FormatProcessor implements ChatProcessor {
    private final AsyncChatConfig config;

    public FormatProcessor(AsyncChatConfig config) {
        this.config = config;
    }

    @Override
    public ChatContext process(ChatContext context) {
        String formatted = config.format
                .replace("%player%", context.senderName())
                .replace("%message%", context.processedMessage());
        formatted = translateColorCodes(formatted);
        return context.withProcessedMessage(formatted);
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