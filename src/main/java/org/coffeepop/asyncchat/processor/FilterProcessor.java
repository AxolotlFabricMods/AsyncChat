package org.coffeepop.asyncchat.processor;

import org.coffeepop.asyncchat.chat.ChatContext;
import org.coffeepop.asyncchat.chat.ChatProcessor;
import org.coffeepop.asyncchat.config.AsyncChatConfig;

import java.util.Locale;

public final class FilterProcessor implements ChatProcessor {
    private final AsyncChatConfig config;

    public FilterProcessor(AsyncChatConfig config) {
        this.config = config;
    }

    @Override
    public ChatContext process(ChatContext context) {
        String lower = context.processedMessage().toLowerCase(Locale.ROOT);
        for (String word : config.filters) {
            if (word == null || word.isEmpty()) continue;
            if (lower.contains(word.toLowerCase(Locale.ROOT))) {
                return context.withCancelled(true);
            }
        }
        return context;
    }
}